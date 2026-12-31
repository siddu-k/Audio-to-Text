package com.animide.audiototext.asr

import org.json.JSONArray
import org.json.JSONObject

fun interface TinyAsrProgressListener {
    fun onProgress(progress: Float)
}

data class TimedWord(
    val text: String,
    val startSec: Float,
    val endSec: Float,
    val join: Boolean = false,
)

data class AsrTranscriptionResult(
    val languageCode: String,
    val text: String,
    val words: List<TimedWord>,
)

data class LanguageDetectionResult(
    val languageCode: String,
    val confidence: Float,
)

object TinyAsrNative {
    @Volatile
    private var loaded = false

    init {
        try {
            System.loadLibrary("tinyasr_jni")
            loaded = true
        } catch (_: UnsatisfiedLinkError) {
            loaded = false
        }
    }

    fun isAvailable(): Boolean = loaded

    external fun nativeVersion(): Int
    external fun nativeCancel()
    external fun nativeDetectLanguage(
        lidPath: String,
        vadPath: String,
        samples: FloatArray,
        candidatesCsv: String,
    ): String

    external fun nativeTranscribeFile(
        asrPath: String,
        vadPath: String,
        paraPath: String,
        langCode: String,
        samples: FloatArray,
        threads: Int,
        listener: TinyAsrProgressListener?,
    ): String

    fun transcribe(
        asrPath: String,
        vadPath: String,
        paraPath: String = "",
        langCode: String,
        samples: FloatArray,
        threads: Int = 2,
        onProgress: (Float) -> Unit = {},
    ): Result<AsrTranscriptionResult> {
        if (!loaded) {
            return Result.failure(IllegalStateException("TinyASR native library not loaded on this ABI"))
        }
        val raw = nativeTranscribeFile(
            asrPath = asrPath,
            vadPath = vadPath,
            paraPath = paraPath,
            langCode = langCode,
            samples = samples,
            threads = threads,
            listener = TinyAsrProgressListener { onProgress(it) },
        )
        return runCatching {
            val obj = JSONObject(raw)
            if (!obj.optBoolean("ok", false)) {
                val err = obj.optString("error", "Unknown TinyASR error")
                throw IllegalStateException(err)
            }
            val words = parseWordsArray(obj.optJSONArray("words"))
            AsrTranscriptionResult(
                languageCode = obj.optString("lang", langCode),
                text = obj.optString("text", ""),
                words = words,
            )
        }
    }

    fun detectLanguage(
        lidPath: String,
        vadPath: String,
        samples: FloatArray,
        candidates: List<String>,
    ): Result<LanguageDetectionResult> {
        if (!loaded) {
            return Result.failure(IllegalStateException("TinyASR native library not loaded"))
        }
        val raw = nativeDetectLanguage(
            lidPath = lidPath,
            vadPath = vadPath,
            samples = samples,
            candidatesCsv = candidates.joinToString(","),
        )
        return runCatching {
            val obj = JSONObject(raw)
            if (!obj.optBoolean("ok", false)) {
                throw IllegalStateException(obj.optString("error", "Language detection failed"))
            }
            LanguageDetectionResult(
                languageCode = obj.optString("lang", ""),
                confidence = obj.optDouble("prob", 0.0).toFloat(),
            )
        }
    }

    fun serializeWords(words: List<TimedWord>): String {
        val arr = JSONArray()
        for (w in words) {
            arr.put(
                JSONObject().apply {
                    put("t", w.text)
                    put("s", w.startSec.toDouble())
                    put("e", w.endSec.toDouble())
                    put("j", w.join)
                }
            )
        }
        return arr.toString()
    }

    fun deserializeWords(json: String): List<TimedWord> {
        if (json.isBlank()) return emptyList()
        return runCatching { parseWordsArray(JSONArray(json)) }.getOrDefault(emptyList())
    }

    private fun parseWordsArray(arr: JSONArray?): List<TimedWord> {
        if (arr == null) return emptyList()
        val list = ArrayList<TimedWord>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            list.add(
                TimedWord(
                    text = item.optString("t", ""),
                    startSec = item.optDouble("s", 0.0).toFloat(),
                    endSec = item.optDouble("e", 0.0).toFloat(),
                    join = item.optBoolean("j", false),
                )
            )
        }
        return list
    }
}
