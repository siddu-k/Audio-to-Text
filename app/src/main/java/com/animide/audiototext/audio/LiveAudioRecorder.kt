package com.animide.audiototext.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

enum class RecordingPhase {
    IDLE,
    RECORDING,
    PAUSED,
}

data class LiveRecorderState(
    val phase: RecordingPhase = RecordingPhase.IDLE,
    val elapsedMs: Long = 0L,
    val currentLevel: Float = 0f,
    val waveformBars: List<Float> = List(42) { 0.10f },
    val error: String? = null,
)

class LiveAudioRecorder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null

    @Volatile
    private var isPaused = false
    private val pcmStream = ByteArrayOutputStream(64 * 1024)
    private val lock = Any()

    private val _state = MutableStateFlow(LiveRecorderState())
    val state: StateFlow<LiveRecorderState> = _state.asStateFlow()

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        stopInternal()
        synchronized(lock) { pcmStream.reset() }

        val sampleRate = AudioDecoderEngine.TARGET_SAMPLE_RATE
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(3200)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
        } catch (t: Throwable) {
            _state.value = _state.value.copy(error = t.message ?: "Unable to initialize microphone")
            return false
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            _state.value = _state.value.copy(error = "Microphone initialization failed")
            return false
        }

        audioRecord = recorder
        isPaused = false
        recorder.startRecording()

        _state.value = LiveRecorderState(
            phase = RecordingPhase.RECORDING,
            elapsedMs = 0L,
            currentLevel = 0f,
            waveformBars = List(42) { 0.10f },
            error = null,
        )

        recordJob = scope.launch {
            val shortBuf = ShortArray(640) // ~40ms updates (~25 FPS) for snappy live animation
            val byteBuf = ByteArray(shortBuf.size * 2)
            val bars = ArrayDeque<Float>(42).apply { repeat(42) { addLast(0.10f) } }
            var totalSamples = 0L
            var smoothedLevel = 0f

            while (isActive) {
                val read = recorder.read(shortBuf, 0, shortBuf.size)
                if (read > 0 && !isPaused) {
                    val bb = ByteBuffer.wrap(byteBuf, 0, read * 2).order(ByteOrder.LITTLE_ENDIAN)
                    var sumSq = 0.0
                    var peak = 0.0
                    for (i in 0 until read) {
                        val s = shortBuf[i]
                        bb.putShort(s)
                        val norm = s / 32768.0
                        val mag = abs(norm)
                        if (mag > peak) peak = mag
                        sumSq += norm * norm
                    }
                    synchronized(lock) {
                        pcmStream.write(byteBuf, 0, read * 2)
                    }
                    totalSamples += read

                    // Perceptual dB-scaled voice sensitivity (-52 dB floor -> -8 dB full scale)
                    val rms = sqrt(sumSq / read).coerceAtLeast(1e-6)
                    val db = 20.0 * log10(rms)
                    val dbNorm = ((db + 52.0) / 44.0).toFloat().coerceIn(0f, 1f)
                    val peakBoost = (peak.toFloat() * 2.8f).pow(0.65f).coerceIn(0f, 1f)
                    val instantLevel = (dbNorm * 0.72f + peakBoost * 0.28f).coerceIn(0f, 1f)

                    // Fast attack, smooth decay so speech syllables pop clearly
                    smoothedLevel = if (instantLevel > smoothedLevel) {
                        smoothedLevel * 0.25f + instantLevel * 0.75f
                    } else {
                        smoothedLevel * 0.65f + instantLevel * 0.35f
                    }

                    val visualBar = (0.10f + smoothedLevel * 0.90f).coerceIn(0.10f, 1.0f)

                    if (bars.size >= 42) bars.removeFirst()
                    bars.addLast(visualBar)

                    _state.value = _state.value.copy(
                        phase = RecordingPhase.RECORDING,
                        elapsedMs = (totalSamples * 1000L) / sampleRate,
                        currentLevel = smoothedLevel,
                        waveformBars = bars.toList(),
                    )
                }
            }
        }
        return true
    }

    fun pause() {
        if (_state.value.phase == RecordingPhase.RECORDING) {
            isPaused = true
            _state.value = _state.value.copy(phase = RecordingPhase.PAUSED, currentLevel = 0f)
        }
    }

    fun resume() {
        if (_state.value.phase == RecordingPhase.PAUSED) {
            isPaused = false
            _state.value = _state.value.copy(phase = RecordingPhase.RECORDING)
        }
    }

    /**
     * Stops recording and returns the saved 16 kHz mono WAV file + float PCM samples.
     */
    fun stopAndSave(destWavFile: File): Pair<File, FloatArray>? {
        stopInternal()
        val rawBytes = synchronized(lock) { pcmStream.toByteArray() }
        if (rawBytes.size < 3200) {
            _state.value = LiveRecorderState()
            return null
        }
        val numSamples = rawBytes.size / 2
        val bb = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN)
        val floats = FloatArray(numSamples) { bb.short.toFloat() / 32768f }
        destWavFile.parentFile?.mkdirs()
        AudioDecoderEngine.writeWav16kMono(floats, destWavFile)
        _state.value = LiveRecorderState()
        return destWavFile to floats
    }

    fun cancel() {
        stopInternal()
        synchronized(lock) { pcmStream.reset() }
        _state.value = LiveRecorderState()
    }

    private fun stopInternal() {
        recordJob?.cancel()
        recordJob = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
    }
}
