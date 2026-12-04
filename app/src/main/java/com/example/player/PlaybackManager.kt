package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.MusicaEntity
import com.example.data.remote.ResolvedStream
import com.example.data.repository.MaemiRepository
import com.example.service.MusicService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackUiState(
    val currentTrack: MusicaEntity? = null,
    val queue: List<MusicaEntity> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val errorMessage: String? = null
)

class PlaybackManager(
    private val context: Context,
    private val repository: MaemiRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var playJob: Job? = null
    private var pendingPlayRequest: Pair<MusicaEntity, List<MusicaEntity>>? = null
    private var retriedTrackId: String? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                retriedTrackId = null
                startProgressLoop()
            } else {
                stopProgressLoop()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val c = controller ?: return
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = c.duration.takeIf { d -> d > 0L } ?: it.currentTrack?.duracaoMs ?: 0L
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val c = controller ?: return
            val index = c.currentMediaItemIndex
            val queue = _state.value.queue
            val matched = queue.getOrNull(index)
                ?: queue.firstOrNull { it.id == mediaItem?.mediaId }
            _state.update {
                it.copy(
                    currentIndex = index,
                    currentTrack = matched ?: it.currentTrack,
                    positionMs = 0L,
                    durationMs = c.duration.takeIf { d -> d > 0L } ?: matched?.duracaoMs ?: 0L,
                    errorMessage = null
                )
            }
            if (matched != null) {
                scope.launch { repository.registrarReproducao(matched) }
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val activeTrack = _state.value.currentTrack
            val videoId = activeTrack?.videoId
            if (activeTrack != null && !videoId.isNullOrBlank() && retriedTrackId != activeTrack.id) {
                retriedTrackId = activeTrack.id
                repository.invalidarCacheStream(videoId)
                startResolvedPlayback(activeTrack, _state.value.queue)
                return
            }
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Não foi possível reproduzir esta faixa (${error.errorCodeName})."
                )
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, MusicService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val mc = runCatching { future.get() }.getOrNull()
                if (mc == null) {
                    controllerFuture = null
                    return@addListener
                }
                controller = mc
                mc.addListener(playerListener)
                _state.update {
                    it.copy(
                        isPlaying = mc.isPlaying,
                        shuffleEnabled = mc.shuffleModeEnabled,
                        repeatMode = mc.repeatMode,
                        positionMs = mc.currentPosition.coerceAtLeast(0L),
                        durationMs = mc.duration.takeIf { d -> d > 0L } ?: it.durationMs
                    )
                }
                if (mc.isPlaying) startProgressLoop()

                val pending = pendingPlayRequest
                if (pending != null) {
                    pendingPlayRequest = null
                    startResolvedPlayback(pending.first, pending.second)
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playTrack(track: MusicaEntity, queue: List<MusicaEntity> = listOf(track)) {
        val activeQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue

        val mc = controller
        if (mc != null && _state.value.currentTrack?.id == track.id && mc.mediaItemCount > 0 && _state.value.errorMessage == null) {
            if (mc.playbackState == Player.STATE_ENDED) {
                mc.seekTo(0L)
                mc.play()
            } else {
                togglePlayPause()
            }
            return
        }

        retriedTrackId = null
        startResolvedPlayback(track, activeQueue)
    }

    private fun startResolvedPlayback(track: MusicaEntity, activeQueue: List<MusicaEntity>) {
        val startIndex = activeQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

        _state.update {
            it.copy(
                currentTrack = track,
                queue = activeQueue,
                currentIndex = startIndex,
                isBuffering = true,
                positionMs = 0L,
                durationMs = track.duracaoMs,
                errorMessage = null
            )
        }

        val mc = controller
        if (mc == null) {
            pendingPlayRequest = track to activeQueue
            connect()
            return
        }

        playJob?.cancel()
        playJob = scope.launch {
            val resolvedResult = repository.resolverStreamReproducao(track)
            val resolved = resolvedResult.getOrElse { err ->
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = err.message ?: "Não foi possível carregar o áudio."
                    )
                }
                return@launch
            }

            val mediaItems = activeQueue.mapIndexed { idx, item ->
                if (idx == startIndex) {
                    item.toMediaItem(resolved)
                } else {
                    item.toMediaItem(null)
                }
            }

            mc.setMediaItems(mediaItems, startIndex, 0L)
            mc.prepare()
            mc.play()
            repository.registrarReproducao(track)
        }
    }

    fun togglePlayPause() {
        val mc = controller
        if (mc == null) {
            _state.value.currentTrack?.let { startResolvedPlayback(it, _state.value.queue) }
            return
        }
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_IDLE || mc.mediaItemCount == 0) {
                _state.value.currentTrack?.let { startResolvedPlayback(it, _state.value.queue) }
                return
            }
            mc.play()
        }
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
        } else if (mc.mediaItemCount > 0) {
            mc.seekTo(0, 0L)
        }
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3_000L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
        } else {
            mc.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        mc.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun syncFavoriteState(trackId: String, isFavorite: Boolean) {
        _state.update { state ->
            val updatedCurrent = if (state.currentTrack?.id == trackId) {
                state.currentTrack.copy(isFavorita = isFavorite)
            } else state.currentTrack
            val updatedQueue = state.queue.map {
                if (it.id == trackId) it.copy(isFavorita = isFavorite) else it
            }
            state.copy(currentTrack = updatedCurrent, queue = updatedQueue)
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.takeIf { d -> d > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(250)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        playJob?.cancel()
        stopProgressLoop()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }

    private fun MusicaEntity.toMediaItem(resolved: ResolvedStream?): MediaItem {
        val playbackUri = when {
            resolved != null -> Uri.parse(resolved.url)
            !caminhoDownload.isNullOrBlank() && File(caminhoDownload).exists() ->
                Uri.fromFile(File(caminhoDownload))
            !videoId.isNullOrBlank() ->
                Uri.parse("yt://$videoId")
            else ->
                Uri.parse(uri)
        }

        val metadata = MediaMetadata.Builder()
            .setTitle(titulo)
            .setArtist(artista)
            .setAlbumTitle(album)
            .apply {
                capaUri?.takeIf { it.isNotBlank() }?.let {
                    setArtworkUri(Uri.parse(it))
                }
            }
            .build()

        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(playbackUri)
            .apply {
                if (resolved != null && resolved.isHls) {
                    setMimeType(MimeTypes.APPLICATION_M3U8)
                }
            }
            .setMediaMetadata(metadata)
            .build()
    }
}
