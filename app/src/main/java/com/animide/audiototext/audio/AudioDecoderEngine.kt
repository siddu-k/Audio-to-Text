package com.animide.audiototext.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.sqrt

data class MediaFileInfo(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val mimeType: String,
)

data class DecodedAudioResult(
    val pcm16kMono: FloatArray,
    val waveformBars: List<Float>,
    val durationMs: Long,
    val savedWavFile: File,
)

object AudioDecoderEngine {
    const val TARGET_SAMPLE_RATE = 16_000

    suspend fun inspectMedia(context: Context, uri: Uri): MediaFileInfo = withContext(Dispatchers.IO) {
        var displayName = "audio_file"
        var sizeBytes = 0L

        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0 && !c.isNull(nameIdx)) displayName = c.getString(nameIdx)
                if (sizeIdx >= 0 && !c.isNull(sizeIdx)) sizeBytes = c.getLong(sizeIdx)
            }
        }

        val mime = context.contentResolver.getType(uri) ?: ""
        var durationMs = 0L
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Throwable) {
            // Fallback to MediaExtractor below
        } finally {
            runCatching { retriever.release() }
        }

        if (durationMs <= 0L) {
            val ex = MediaExtractor()
            try {
                ex.setDataSource(context, uri, null)
                for (i in 0 until ex.trackCount) {
                    val fmt = ex.getTrackFormat(i)
                    val trackMime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                    if (trackMime.startsWith("audio/")) {
                        if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                            durationMs = fmt.getLong(MediaFormat.KEY_DURATION) / 1000L
                            break
                        }
                    }
                }
            } catch (_: Throwable) {
                // ignore
            } finally {
                runCatching { ex.release() }
            }
        }

        MediaFileInfo(
            uri = uri,
            displayName = displayName,
            sizeBytes = sizeBytes,
            durationMs = durationMs,
            mimeType = mime,
        )
    }

    /**
     * Decodes audio (from an audio OR video URI) into 16 kHz mono FloatArray + real waveform bars
     * and writes a 16 kHz 16-bit WAV file for local playback & archiving.
     * Supports optional [startMs] and [endMs] trimming (used by Import Video).
     */
    suspend fun decodeToPcm16kAndWav(
        context: Context,
        uri: Uri,
        outputWavFile: File,
        startMs: Long = 0L,
        endMs: Long = -1L,
        waveformBarCount: Int = 46,
        onProgress: (Float) -> Unit = {},
    ): DecodedAudioResult = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)

            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || inputFormat == null) {
                throw IllegalStateException("No audio track found in the selected file.")
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME)!!
            var sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channelCount = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val totalDurationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                inputFormat.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }

            val startUs = (startMs.coerceAtLeast(0L)) * 1000L
            val endUs = if (endMs > 0L) endMs * 1000L else Long.MAX_VALUE
            val spanUs = ((if (endUs < Long.MAX_VALUE) endUs else totalDurationUs) - startUs).coerceAtLeast(1L)

            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val monoRawPcm = ByteArrayOutputStream(128 * 1024)

            while (!outputDone) {
                coroutineContext.ensureActive()

                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(10_000)
                    if (inIndex >= 0) {
                        val inBuf = codec.getInputBuffer(inIndex)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        val sampleTime = extractor.sampleTime
                        if (sampleSize < 0 || (endUs < Long.MAX_VALUE && sampleTime > endUs)) {
                            codec.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIndex, 0, sampleSize, sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }

                    outIndex >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0) {
                            val pts = bufferInfo.presentationTimeUs
                            if (pts >= startUs && pts <= endUs) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                val chunk = ByteArray(bufferInfo.size)
                                outBuf.get(chunk)
                                // Downmix interleaved 16-bit PCM to mono 16-bit LE
                                appendMono16Bit(chunk, channelCount, monoRawPcm)
                            }
                            if (totalDurationUs > 0L) {
                                val frac = ((pts - startUs).toFloat() / spanUs.toFloat()).coerceIn(0f, 1f)
                                onProgress(frac)
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            val rawBytes = monoRawPcm.toByteArray()
            val sampleCount = rawBytes.size / 2
            if (sampleCount == 0) {
                throw IllegalStateException("Decoded audio is empty or unsupported.")
            }

            val bb = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN)
            val monoFloat = FloatArray(sampleCount) {
                bb.short.toFloat() / 32768f
            }

            val resampled = resampleLinear(monoFloat, sampleRate, TARGET_SAMPLE_RATE)
            val bars = computeWaveformBars(resampled, waveformBarCount)
            outputWavFile.parentFile?.mkdirs()
            writeWav16kMono(resampled, outputWavFile)
            val actualDurationMs = (resampled.size * 1000L) / TARGET_SAMPLE_RATE

            onProgress(1f)
            DecodedAudioResult(
                pcm16kMono = resampled,
                waveformBars = bars,
                durationMs = actualDurationMs,
                savedWavFile = outputWavFile,
            )
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    /**
     * Extracts real waveform bars quickly from an audio URI without saving a permanent WAV.
     */
    suspend fun extractWaveformBars(
        context: Context,
        uri: Uri,
        barCount: Int = 46,
    ): List<Float> = withContext(Dispatchers.IO) {
        val tempWav = File(context.cacheDir, "wf_tmp_${System.currentTimeMillis()}.wav")
        try {
            val decoded = decodeToPcm16kAndWav(context, uri, tempWav, waveformBarCount = barCount)
            decoded.waveformBars
        } finally {
            tempWav.delete()
        }
    }

    /**
     * Computes normalized RMS bars (0.1f..1.0f) from real audio PCM samples.
     */
    fun computeWaveformBars(pcm: FloatArray, barCount: Int = 46): List<Float> {
        if (pcm.isEmpty() || barCount <= 0) return List(barCount.coerceAtLeast(1)) { 0.1f }
        val step = (pcm.size.toFloat() / barCount).coerceAtLeast(1f)
        val raw = FloatArray(barCount)
        var maxRms = 0.0001f
        for (i in 0 until barCount) {
            val start = (i * step).toInt().coerceIn(0, pcm.size - 1)
            val end = ((i + 1) * step).toInt().coerceIn(start + 1, pcm.size)
            var sumSq = 0.0
            val stride = ((end - start) / 256).coerceAtLeast(1)
            var n = 0
            var idx = start
            while (idx < end) {
                val s = pcm[idx].toDouble()
                sumSq += s * s
                n++
                idx += stride
            }
            val rms = sqrt(sumSq / n.coerceAtLeast(1)).toFloat()
            raw[i] = rms
            if (rms > maxRms) maxRms = rms
        }
        return raw.map { ((it / maxRms).coerceIn(0f, 1f) * 0.88f + 0.12f) }
    }

    fun writeWav16kMono(pcm: FloatArray, outFile: File) {
        val dataSize = pcm.size * 2
        val totalDataLen = dataSize + 36
        FileOutputStream(outFile).use { fos ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray())
            header.putInt(totalDataLen)
            header.put("WAVE".toByteArray())
            header.put("fmt ".toByteArray())
            header.putInt(16) // PCM chunk size
            header.putShort(1) // PCM format
            header.putShort(1) // mono
            header.putInt(TARGET_SAMPLE_RATE)
            header.putInt(TARGET_SAMPLE_RATE * 2)
            header.putShort(2) // block align
            header.putShort(16) // bits per sample
            header.put("data".toByteArray())
            header.putInt(dataSize)
            fos.write(header.array())

            val chunkBuf = ByteArray(8192)
            var offset = 0
            while (offset < pcm.size) {
                val count = minOf(4096, pcm.size - offset)
                val bb = ByteBuffer.wrap(chunkBuf, 0, count * 2).order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until count) {
                    val v = (pcm[offset + i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    bb.putShort(v)
                }
                fos.write(chunkBuf, 0, count * 2)
                offset += count
            }
        }
    }

    fun readWav16kMono(wavFile: File): FloatArray {
        val bytes = wavFile.readBytes()
        if (bytes.size <= 44) return FloatArray(0)
        // Find "data" chunk cleanly
        var dataOffset = 44
        var idx = 12
        while (idx + 8 <= bytes.size) {
            val id = String(bytes, idx, 4)
            val size = ByteBuffer.wrap(bytes, idx + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (id == "data") {
                dataOffset = idx + 8
                break
            }
            idx += 8 + size.coerceAtLeast(0)
        }
        val numSamples = (bytes.size - dataOffset) / 2
        if (numSamples <= 0) return FloatArray(0)
        val bb = ByteBuffer.wrap(bytes, dataOffset, numSamples * 2).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(numSamples) { bb.short.toFloat() / 32768f }
    }

    /**
     * Copies an extracted WAV file into the user's public Music/Audio to Text directory via MediaStore.
     */
    suspend fun saveAudioToPublicMusic(context: Context, sourceWav: File, baseTitle: String): Uri? =
        withContext(Dispatchers.IO) {
            val safeName = baseTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "extracted_audio" }
            val fileName = if (safeName.endsWith(".wav", true)) safeName else "${safeName}.wav"
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Audio to Text")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            resolver.openOutputStream(uri)?.use { out ->
                sourceWav.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }

    private fun appendMono16Bit(interleaved: ByteArray, channels: Int, out: ByteArrayOutputStream) {
        val ch = channels.coerceAtLeast(1)
        if (ch == 1) {
            out.write(interleaved)
            return
        }
        val frames = interleaved.size / (2 * ch)
        val inBuf = ByteBuffer.wrap(interleaved).order(ByteOrder.LITTLE_ENDIAN)
        val monoBytes = ByteArray(frames * 2)
        val outBuf = ByteBuffer.wrap(monoBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (f in 0 until frames) {
            var sum = 0
            for (c in 0 until ch) {
                sum += inBuf.short.toInt()
            }
            outBuf.putShort((sum / ch).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
        }
        out.write(monoBytes)
    }

    private fun resampleLinear(input: FloatArray, srcRate: Int, dstRate: Int): FloatArray {
        if (srcRate == dstRate || input.isEmpty()) return input
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = (input.size / ratio).toInt().coerceAtLeast(1)
        val output = FloatArray(outLen)
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx0 = pos.toInt().coerceIn(0, input.lastIndex)
            val idx1 = (idx0 + 1).coerceAtMost(input.lastIndex)
            val frac = (pos - idx0).toFloat()
            output[i] = input[idx0] * (1f - frac) + input[idx1] * frac
        }
        return output
    }
}
