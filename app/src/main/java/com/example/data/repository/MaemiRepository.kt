package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.MaemiDatabase
import com.example.data.local.MusicaEntity
import com.example.data.local.PlaylistComMusicas
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistMusicaCrossRef
import com.example.data.media.LocalAudioScanner
import com.example.data.preferences.MaemiSettings
import com.example.data.preferences.SettingsDataStore
import com.example.data.remote.YouTubeMusicClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File

class MaemiRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = MaemiDatabase.getInstance(appContext)
    private val musicaDao = db.musicaDao()
    private val playlistDao = db.playlistDao()
    private val localScanner = LocalAudioScanner(appContext)
    private val youtubeClient = YouTubeMusicClient(appContext)
    private val settingsDataStore = SettingsDataStore(appContext)

    val bibliotecaFlow: Flow<List<MusicaEntity>> = musicaDao.observarBiblioteca()
    val favoritasFlow: Flow<List<MusicaEntity>> = musicaDao.observarFavoritas()
    val recentesFlow: Flow<List<MusicaEntity>> = musicaDao.observarRecentes()
    val locaisFlow: Flow<List<MusicaEntity>> = musicaDao.observarLocais()
    val baixadasFlow: Flow<List<MusicaEntity>> = musicaDao.observarBaixadas()
    val playlistsFlow: Flow<List<PlaylistComMusicas>> = playlistDao.observarPlaylistsComMusicas()
    val settingsFlow: Flow<MaemiSettings> = settingsDataStore.settingsFlow

    suspend fun limparPlaylistsPadraoVazias() {
        playlistDao.removerPlaylistsPadraoVazias()
    }

    suspend fun escanearMusicasLocais(): List<MusicaEntity> {
        val encontradas = localScanner.scanDeviceAudio()
        if (encontradas.isNotEmpty()) {
            musicaDao.inserirSeNaoExistir(encontradas)
        }
        return encontradas
    }

    suspend fun importarArquivoAudio(uri: Uri): MusicaEntity? {
        val musica = localScanner.importSingleAudioUri(uri) ?: return null
        musicaDao.inserirOuAtualizar(musica)
        return musica
    }

    suspend fun instalarLocalNaBiblioteca(musica: MusicaEntity, instalar: Boolean = true) {
        musicaDao.inserirSeNaoExistir(listOf(musica.copy(naBiblioteca = instalar)))
        musicaDao.definirNaBiblioteca(musica.id, instalar)
    }

    suspend fun instalarTodasLocais(musicas: List<MusicaEntity>) {
        if (musicas.isEmpty()) return
        musicaDao.inserirSeNaoExistir(musicas.map { it.copy(naBiblioteca = true) })
        musicas.forEach { musicaDao.definirNaBiblioteca(it.id, true) }
    }

    suspend fun buscarOnline(query: String): Result<List<MusicaEntity>> {
        settingsDataStore.setLastQuery(query)
        return youtubeClient.searchTracks(query)
    }

    suspend fun resolverStreamReproducao(musica: MusicaEntity): Result<com.example.data.remote.ResolvedStream> {
        val localDownload = musica.caminhoDownload
        if (!localDownload.isNullOrBlank() && File(localDownload).exists()) {
            return Result.success(
                com.example.data.remote.ResolvedStream(
                    url = Uri.fromFile(File(localDownload)).toString(),
                    mimeType = "audio/mp4",
                    userAgent = "Maemi-P/1.0",
                    expiresAtMs = Long.MAX_VALUE
                )
            )
        }

        val videoId = musica.videoId
        if (!videoId.isNullOrBlank()) {
            val highQuality = settingsDataStore.settingsFlow.first().highAudioQuality
            return youtubeClient.resolveAudioStream(videoId, highQuality)
        }

        return Result.success(
            com.example.data.remote.ResolvedStream(
                url = musica.uri,
                mimeType = "audio/*",
                userAgent = "Maemi-P/1.0",
                expiresAtMs = Long.MAX_VALUE
            )
        )
    }

    fun invalidarCacheStream(videoId: String) {
        youtubeClient.invalidateStreamCache(videoId)
    }

    suspend fun registrarReproducao(musica: MusicaEntity) {
        val existing = musicaDao.buscarPorId(musica.id)
        val now = System.currentTimeMillis()
        if (existing == null) {
            musicaDao.inserirOuAtualizar(musica.copy(ultimoAcessoEm = now))
        } else {
            musicaDao.atualizarUltimoAcesso(musica.id, now)
        }
    }

    suspend fun alternarFavorita(musica: MusicaEntity): Boolean {
        val existing = musicaDao.buscarPorId(musica.id)
        val novoEstado = !(existing?.isFavorita ?: musica.isFavorita)
        if (existing == null) {
            musicaDao.inserirOuAtualizar(
                musica.copy(
                    isFavorita = novoEstado,
                    naBiblioteca = if (novoEstado) true else musica.naBiblioteca
                )
            )
        } else {
            musicaDao.definirFavorita(musica.id, novoEstado)
        }
        return novoEstado
    }

    suspend fun baixarMusica(
        musica: MusicaEntity,
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        val existing = musicaDao.buscarPorId(musica.id)
        if (existing == null) {
            musicaDao.inserirOuAtualizar(musica.copy(naBiblioteca = true))
        }
        val result = youtubeClient.downloadTrack(musica, onProgress)
        result.onSuccess { path ->
            musicaDao.marcarComoBaixada(musica.id, path)
        }
        return result
    }

    suspend fun criarPlaylist(nome: String, descricao: String = ""): Long {
        return playlistDao.criarPlaylist(
            PlaylistEntity(nome = nome.trim(), descricao = descricao.trim())
        )
    }

    suspend fun excluirPlaylist(playlistId: Long) {
        playlistDao.excluirPlaylist(playlistId)
    }

    suspend fun adicionarMusicaNaPlaylist(playlistId: Long, musica: MusicaEntity) {
        val existing = musicaDao.buscarPorId(musica.id)
        if (existing == null) {
            musicaDao.inserirOuAtualizar(musica.copy(naBiblioteca = true))
        } else if (!existing.naBiblioteca) {
            musicaDao.definirNaBiblioteca(musica.id, true)
        }
        playlistDao.adicionarMusicaNaPlaylist(
            PlaylistMusicaCrossRef(playlistId = playlistId, musicaId = musica.id)
        )
        playlistDao.atualizarCapaSeNula(playlistId, musica.capaUri)
    }

    suspend fun removerMusicaDaPlaylist(playlistId: Long, musicaId: String) {
        playlistDao.removerMusicaDaPlaylist(playlistId, musicaId)
    }

    suspend fun setHighAudioQuality(enabled: Boolean) {
        settingsDataStore.setHighAudioQuality(enabled)
        youtubeClient.clearStreamCache()
    }

    suspend fun setAutoScanLocal(enabled: Boolean) {
        settingsDataStore.setAutoScanLocal(enabled)
    }

    fun limparCache() {
        youtubeClient.clearStreamCache()
        appContext.cacheDir.deleteRecursively()
    }

    fun calcularTamanhoDownloadsMb(): Float {
        val dir = File(appContext.filesDir, "downloads")
        if (!dir.exists()) return 0f
        val bytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return bytes / (1024f * 1024f)
    }
}
