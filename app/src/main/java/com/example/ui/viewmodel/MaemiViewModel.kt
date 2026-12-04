package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MusicaEntity
import com.example.data.local.PlaylistComMusicas
import com.example.data.preferences.MaemiSettings
import com.example.data.repository.MaemiRepository
import com.example.player.PlaybackManager
import com.example.player.PlaybackUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val results: List<MusicaEntity> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class MaemiViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MaemiRepository(application)
    private val playbackManager = PlaybackManager(application, repository)

    val playbackState: StateFlow<PlaybackUiState> = playbackManager.state

    val biblioteca: StateFlow<List<MusicaEntity>> = repository.bibliotecaFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoritas: StateFlow<List<MusicaEntity>> = repository.favoritasFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentes: StateFlow<List<MusicaEntity>> = repository.recentesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val locais: StateFlow<List<MusicaEntity>> = repository.locaisFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val baixadas: StateFlow<List<MusicaEntity>> = repository.baixadasFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistComMusicas>> = repository.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<MaemiSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MaemiSettings())

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _downloadingIds = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadingIds: StateFlow<Map<String, Float>> = _downloadingIds.asStateFlow()

    private val _isScanningLocal = MutableStateFlow(false)
    val isScanningLocal: StateFlow<Boolean> = _isScanningLocal.asStateFlow()

    private val _selectedHomeCategory = MutableStateFlow("Relax")
    val selectedHomeCategory: StateFlow<String> = _selectedHomeCategory.asStateFlow()

    private val _homeDiscoveryTracks = MutableStateFlow<List<MusicaEntity>>(emptyList())
    val homeDiscoveryTracks: StateFlow<List<MusicaEntity>> = _homeDiscoveryTracks.asStateFlow()

    private val _isLoadingDiscovery = MutableStateFlow(false)
    val isLoadingDiscovery: StateFlow<Boolean> = _isLoadingDiscovery.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        playbackManager.connect()
        viewModelScope.launch {
            repository.limparPlaylistsPadraoVazias()
        }
        selectHomeCategory("Relax")
    }

    fun selectHomeCategory(category: String) {
        _selectedHomeCategory.value = category
        val query = when (category) {
            "Podcasts" -> "podcast musica brasil"
            "Relax" -> "lo-fi chill beats relax"
            "Romance" -> "romantic acoustic love songs"
            "Triste" -> "sad indie acoustic songs"
            "Festa" -> "electronic dance party mix"
            else -> category
        }
        viewModelScope.launch {
            _isLoadingDiscovery.value = true
            repository.buscarOnline(query).onSuccess { tracks ->
                val favIds = favoritas.value.map { it.id }.toSet()
                val dlMap = baixadas.value.associateBy { it.id }
                _homeDiscoveryTracks.value = tracks.take(8).map { item ->
                    item.copy(
                        isFavorita = item.id in favIds,
                        caminhoDownload = dlMap[item.id]?.caminhoDownload
                    )
                }
            }
            _isLoadingDiscovery.value = false
        }
    }

    fun playCommunityStation(title: String, query: String) {
        viewModelScope.launch {
            _toastMessage.value = "Carregando \"$title\"..."
            repository.buscarOnline(query).onSuccess { tracks ->
                if (tracks.isNotEmpty()) {
                    playTrack(tracks.first(), tracks)
                } else {
                    _toastMessage.value = "Nenhuma faixa encontrada para \"$title\""
                }
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Erro ao carregar playlist"
            }
        }
    }

    fun playTrack(track: MusicaEntity, queue: List<MusicaEntity> = listOf(track)) {
        playbackManager.playTrack(track, queue)
    }

    fun togglePlayPause() = playbackManager.togglePlayPause()

    fun skipNext() = playbackManager.skipNext()

    fun skipPrevious() = playbackManager.skipPrevious()

    fun seekTo(positionMs: Long) = playbackManager.seekTo(positionMs)

    fun toggleShuffle() = playbackManager.toggleShuffle()

    fun cycleRepeatMode() = playbackManager.cycleRepeatMode()

    fun clearPlaybackError() = playbackManager.clearError()

    fun updateSearchQuery(query: String) {
        _searchState.update { it.copy(query = query) }
    }

    fun searchOnline(queryOverride: String? = null) {
        val query = (queryOverride ?: _searchState.value.query).trim()
        if (query.isBlank()) return
        _searchState.update { it.copy(query = query, isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val result = repository.buscarOnline(query)
            result.onSuccess { tracks ->
                val favIds = favoritas.value.map { it.id }.toSet()
                val dlMap = baixadas.value.associateBy { it.id }
                val merged = tracks.map { item ->
                    val dl = dlMap[item.id]
                    item.copy(
                        isFavorita = item.id in favIds,
                        caminhoDownload = dl?.caminhoDownload
                    )
                }
                _searchState.update {
                    it.copy(
                        results = merged,
                        isLoading = false,
                        errorMessage = if (merged.isEmpty()) "Nenhuma música encontrada para \"$query\"." else null
                    )
                }
            }.onFailure { err ->
                _searchState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Erro ao buscar músicas."
                    )
                }
            }
        }
    }

    fun toggleFavorite(track: MusicaEntity) {
        viewModelScope.launch {
            val novoEstado = repository.alternarFavorita(track)
            playbackManager.syncFavoriteState(track.id, novoEstado)
            _searchState.update { state ->
                state.copy(
                    results = state.results.map {
                        if (it.id == track.id) it.copy(isFavorita = novoEstado) else it
                    }
                )
            }
            _homeDiscoveryTracks.update { list ->
                list.map { if (it.id == track.id) it.copy(isFavorita = novoEstado) else it }
            }
            _toastMessage.value = if (novoEstado) {
                "Adicionada às curtidas ❤️"
            } else {
                "Removida das curtidas"
            }
        }
    }

    fun downloadTrack(track: MusicaEntity) {
        if (_downloadingIds.value.containsKey(track.id)) return
        _downloadingIds.update { it + (track.id to 0.05f) }

        viewModelScope.launch {
            val result = repository.baixarMusica(track) { progress ->
                _downloadingIds.update { it + (track.id to progress) }
            }
            _downloadingIds.update { it - track.id }
            result.onSuccess { path ->
                _searchState.update { state ->
                    state.copy(
                        results = state.results.map {
                            if (it.id == track.id) it.copy(caminhoDownload = path) else it
                        }
                    )
                }
                _toastMessage.value = "\"${track.titulo}\" salva para ouvir offline"
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Falha ao baixar faixa"
            }
        }
    }

    fun scanLocalAudio() {
        if (_isScanningLocal.value) return
        _isScanningLocal.value = true
        viewModelScope.launch {
            val found = repository.escanearMusicasLocais()
            _isScanningLocal.value = false
            _toastMessage.value = if (found.isEmpty()) {
                "Nenhum arquivo .mp3 ou .m4a encontrado no dispositivo."
            } else {
                "${found.size} faixas locais encontradas"
            }
        }
    }

    fun importLocalAudioUri(uri: Uri) {
        viewModelScope.launch {
            val imported = repository.importarArquivoAudio(uri)
            if (imported != null) {
                _toastMessage.value = "\"${imported.titulo}\" adicionada à biblioteca"
            } else {
                _toastMessage.value = "Não foi possível importar o arquivo selecionado"
            }
        }
    }

    fun installLocalTrack(track: MusicaEntity, install: Boolean = true) {
        viewModelScope.launch {
            repository.instalarLocalNaBiblioteca(track, install)
            _toastMessage.value = if (install) {
                "\"${track.titulo}\" instalada na biblioteca"
            } else {
                "\"${track.titulo}\" removida da biblioteca"
            }
        }
    }

    fun installAllLocalTracks(tracks: List<MusicaEntity>) {
        viewModelScope.launch {
            repository.instalarTodasLocais(tracks)
            _toastMessage.value = "${tracks.size} músicas instaladas na biblioteca"
        }
    }

    fun createPlaylist(name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.criarPlaylist(name, description)
            _toastMessage.value = "Playlist \"$name\" criada"
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.excluirPlaylist(playlistId)
            _toastMessage.value = "Playlist removida"
        }
    }

    fun addTrackToPlaylist(playlistId: Long, playlistName: String, track: MusicaEntity) {
        viewModelScope.launch {
            repository.adicionarMusicaNaPlaylist(playlistId, track)
            _toastMessage.value = "Adicionada em \"$playlistName\""
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            repository.removerMusicaDaPlaylist(playlistId, trackId)
            _toastMessage.value = "Faixa removida da playlist"
        }
    }

    fun setHighAudioQuality(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHighAudioQuality(enabled)
        }
    }

    fun setAutoScanLocal(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoScanLocal(enabled)
        }
    }

    fun clearCache() {
        repository.limparCache()
        _toastMessage.value = "Cache de streaming e capas limpo"
    }

    fun getDownloadsSizeMb(): Float = repository.calcularTamanhoDownloadsMb()

    fun consumeToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        playbackManager.release()
        super.onCleared()
    }
}
