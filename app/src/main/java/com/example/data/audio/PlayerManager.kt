package com.example.data.audio

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val queueIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatEnabled: Boolean = false,
    val errorMessage: String? = null,
    val retryCount: Int = 0
)

class PlayerManager(
    context: Context,
    private val scope: CoroutineScope,
    private val onRequestStreamRefresh: suspend (Song) -> String?,
    private val onSongEnded: () -> Unit,
    private val onTrackStarted: (Song) -> Unit
) {
    private val appContext = context.applicationContext
    private var exoPlayerInstance: ExoPlayer? = null

    private fun getOrCreatePlayer(): ExoPlayer {
        exoPlayerInstance?.let { return it }
        val player = ExoPlayer.Builder(appContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .build()
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val dur = player.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: 0L
                _state.update {
                    it.copy(
                        isBuffering = buffering,
                        durationMs = if (dur > 0L) dur else (it.currentSong?.durationSec ?: 0) * 1000L
                    )
                }
                if (playbackState == Player.STATE_ENDED) {
                    if (_state.value.repeatEnabled) {
                        player.seekTo(0)
                        player.play()
                    } else {
                        onSongEnded()
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w("PlayerManager", "Playback error: ${error.errorCodeName} - ${error.message}")
                val song = _state.value.currentSong ?: return
                val retries = _state.value.retryCount
                if (retries < 2) {
                    _state.update { it.copy(retryCount = retries + 1, isBuffering = true, errorMessage = null) }
                    refreshJob?.cancel()
                    refreshJob = scope.launch {
                        val freshUrl = onRequestStreamRefresh(song)
                        if (!freshUrl.isNullOrBlank()) {
                            playDirectUrl(song.copy(streamUrl = freshUrl), freshUrl, notifyStart = false)
                        } else {
                            _state.update {
                                it.copy(
                                    isBuffering = false,
                                    isPlaying = false,
                                    errorMessage = "Audio stream unavailable. Try another track or open YouTube."
                                )
                            }
                        }
                    }
                } else {
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = "Stream expired or blocked on this network."
                        )
                    }
                }
            }
        })
        exoPlayerInstance = player
        return player
    }

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var refreshJob: Job? = null

    init {
        tickerJob = scope.launch {
            while (isActive) {
                val player = exoPlayerInstance
                if (player != null && player.isPlaying) {
                    val dur = player.duration.takeIf { it > 0 && it != C.TIME_UNSET }
                        ?: ((_state.value.currentSong?.durationSec ?: 0) * 1000L)
                    _state.update {
                        it.copy(
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = dur
                        )
                    }
                }
                delay(400L)
            }
        }
    }

    fun playSong(song: Song, queue: List<Song>, preferHighQuality: Boolean) {
        val index = queue.indexOfFirst { it.id == song.id }.takeIf { it >= 0 } ?: 0
        val effectiveQueue = if (queue.isEmpty()) listOf(song) else queue
        _state.update {
            it.copy(
                currentSong = song,
                queue = effectiveQueue,
                queueIndex = index,
                isBuffering = true,
                positionMs = 0L,
                durationMs = song.durationSec * 1000L,
                errorMessage = null,
                retryCount = 0
            )
        }

        // Play offline local file first if present
        val local = song.localPath
        if (!local.isNullOrBlank() && File(local).exists()) {
            playDirectUrl(song, Uri.fromFile(File(local)).toString(), notifyStart = true)
            return
        }

        val immediateUrl = if (preferHighQuality) {
            song.highQualityUrl.ifBlank { song.streamUrl }
        } else {
            song.streamUrl.ifBlank { song.highQualityUrl }
        }

        if (immediateUrl.isNotBlank()) {
            playDirectUrl(song, immediateUrl, notifyStart = true)
        } else {
            refreshJob?.cancel()
            refreshJob = scope.launch {
                val resolved = onRequestStreamRefresh(song)
                if (!resolved.isNullOrBlank()) {
                    playDirectUrl(song.copy(streamUrl = resolved), resolved, notifyStart = true)
                } else {
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = "Audio stream unavailable. Tap Open on YouTube or try a JioSaavn track."
                        )
                    }
                }
            }
        }
    }

    private fun playDirectUrl(song: Song, url: String, notifyStart: Boolean) {
        runCatching {
            val player = getOrCreatePlayer()
            val mediaItem = MediaItem.fromUri(url)
            player.setMediaItem(mediaItem)
            player.prepare()
            player.playWhenReady = true
            _state.update { it.copy(currentSong = song, errorMessage = null) }
            if (notifyStart) onTrackStarted(song)
        }.onFailure { e ->
            Log.e("PlayerManager", "Failed to load media URL", e)
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Playback failed: ${e.localizedMessage ?: "Unknown error"}"
                )
            }
        }
    }

    fun togglePlayPause() {
        if (_state.value.currentSong == null) return
        val player = getOrCreatePlayer()
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        exoPlayerInstance?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun toggleRepeat() {
        _state.update { it.copy(repeatEnabled = !it.repeatEnabled) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun nextSong(preferHighQuality: Boolean): Song? {
        val st = _state.value
        if (st.queue.isEmpty()) return null
        val nextIndex = if (st.shuffleEnabled && st.queue.size > 1) {
            val candidates = st.queue.indices.filter { it != st.queueIndex }
            candidates.random()
        } else {
            (st.queueIndex + 1) % st.queue.size
        }
        val next = st.queue[nextIndex]
        playSong(next, st.queue, preferHighQuality)
        return next
    }

    fun previousSong(preferHighQuality: Boolean): Song? {
        val st = _state.value
        if (st.queue.isEmpty()) return null
        if ((exoPlayerInstance?.currentPosition ?: 0L) > 3500L) {
            seekTo(0L)
            return st.currentSong
        }
        val prevIndex = if (st.queueIndex - 1 < 0) st.queue.lastIndex else st.queueIndex - 1
        val prev = st.queue[prevIndex]
        playSong(prev, st.queue, preferHighQuality)
        return prev
    }

    fun release() {
        tickerJob?.cancel()
        refreshJob?.cancel()
        exoPlayerInstance?.release()
        exoPlayerInstance = null
    }
}
