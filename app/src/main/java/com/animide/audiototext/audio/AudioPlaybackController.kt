package com.animide.audiototext.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackState(
    val activeSourceId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isMuted: Boolean = false,
)

class AudioPlaybackController(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun togglePlayFile(filePath: String) {
        if (filePath.isBlank()) return
        if (_state.value.activeSourceId == filePath && mediaPlayer != null) {
            toggleCurrent()
            return
        }
        startNew(filePath) { mp -> mp.setDataSource(filePath) }
    }

    fun togglePlayUri(uri: Uri) {
        val key = uri.toString()
        if (_state.value.activeSourceId == key && mediaPlayer != null) {
            toggleCurrent()
            return
        }
        startNew(key) { mp -> mp.setDataSource(context, uri) }
    }

    private fun toggleCurrent() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) {
            mp.pause()
            _state.value = _state.value.copy(isPlaying = false, positionMs = mp.currentPosition.toLong())
        } else {
            mp.start()
            _state.value = _state.value.copy(isPlaying = true)
            startTicker()
        }
    }

    private fun startNew(sourceId: String, configure: (MediaPlayer) -> Unit) {
        stop()
        val muted = _state.value.isMuted
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setOnCompletionListener {
                _state.value = _state.value.copy(isPlaying = false, positionMs = 0L)
                tickerJob?.cancel()
            }
            setOnErrorListener { _, _, _ ->
                stop()
                true
            }
        }
        runCatching {
            configure(mp)
            mp.prepare()
            val vol = if (muted) 0f else 1f
            mp.setVolume(vol, vol)
            mp.start()
            mediaPlayer = mp
            _state.value = PlaybackState(
                activeSourceId = sourceId,
                isPlaying = true,
                positionMs = 0L,
                durationMs = mp.duration.toLong().coerceAtLeast(0L),
                isMuted = muted,
            )
            startTicker()
        }.onFailure {
            runCatching { mp.release() }
            stop()
        }
    }

    fun seekFileTo(filePath: String, positionMs: Long) {
        if (filePath.isBlank()) return
        if (_state.value.activeSourceId == filePath && mediaPlayer != null) {
            seekTo(positionMs)
            return
        }
        prepareOnly(filePath, positionMs) { mp -> mp.setDataSource(filePath) }
    }

    fun seekUriTo(uri: Uri, positionMs: Long) {
        val key = uri.toString()
        if (_state.value.activeSourceId == key && mediaPlayer != null) {
            seekTo(positionMs)
            return
        }
        prepareOnly(key, positionMs) { mp -> mp.setDataSource(context, uri) }
    }

    private fun prepareOnly(sourceId: String, initialSeekMs: Long, configure: (MediaPlayer) -> Unit) {
        stop()
        val muted = _state.value.isMuted
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setOnCompletionListener {
                _state.value = _state.value.copy(isPlaying = false, positionMs = 0L)
                tickerJob?.cancel()
            }
            setOnErrorListener { _, _, _ ->
                stop()
                true
            }
        }
        runCatching {
            configure(mp)
            mp.prepare()
            val vol = if (muted) 0f else 1f
            mp.setVolume(vol, vol)
            val dur = mp.duration.toLong().coerceAtLeast(0L)
            val clamped = initialSeekMs.coerceIn(0L, dur)
            if (clamped > 0L) mp.seekTo(clamped.toInt())
            mediaPlayer = mp
            _state.value = PlaybackState(
                activeSourceId = sourceId,
                isPlaying = false,
                positionMs = clamped,
                durationMs = dur,
                isMuted = muted,
            )
        }.onFailure {
            runCatching { mp.release() }
            stop()
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0L, mp.duration.toLong().coerceAtLeast(0L))
        runCatching {
            mp.seekTo(clamped.toInt())
            _state.value = _state.value.copy(positionMs = clamped)
        }
    }

    fun seekToSeconds(seconds: Float, sourceFilePath: String) {
        val targetMs = (seconds * 1000f).toLong().coerceAtLeast(0L)
        if (_state.value.activeSourceId != sourceFilePath || mediaPlayer == null) {
            togglePlayFile(sourceFilePath)
        }
        seekTo(targetMs)
    }

    fun toggleMute() {
        val newMuted = !_state.value.isMuted
        val vol = if (newMuted) 0f else 1f
        runCatching { mediaPlayer?.setVolume(vol, vol) }
        _state.value = _state.value.copy(isMuted = newMuted)
    }

    fun stop() {
        tickerJob?.cancel()
        tickerJob = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _state.value = _state.value.copy(activeSourceId = null, isPlaying = false, positionMs = 0L, durationMs = 0L)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                _state.value = _state.value.copy(isPlaying = playing, positionMs = pos)
                if (!playing) break
                delay(65L)
            }
        }
    }
}
