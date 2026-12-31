package com.animide.audiototext.asr

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream

data class ModelDownloadState(
    val installedLangCodes: Set<String> = emptySet(),
    val cachedPackIds: Set<String> = emptySet(),
    val downloadingProgressByLang: Map<String, Float> = emptyMap(), // langCode -> 0f..1f
    val downloadErrorsByLang: Map<String, String> = emptyMap(),     // langCode -> error
    val hasVad: Boolean = false,
    val hasLid: Boolean = false,
    val totalStorageBytes: Long = 0L,
)

class ModelDownloadManager(context: Context) {
    private val modelsDir = File(context.filesDir, "tinyasr_models").apply { mkdirs() }
    private val prefs = context.getSharedPreferences("tinyasr_installed_langs", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Active network jobs keyed by packId so we never double-download the same file
    private val activePackJobs = ConcurrentHashMap<String, Job>()
    // Which specific language code(s) the user tapped for each currently downloading packId
    private val requestedLangsForPack = ConcurrentHashMap<String, MutableSet<String>>()

    private val _state = MutableStateFlow(ModelDownloadState())
    val state: StateFlow<ModelDownloadState> = _state.asStateFlow()

    init {
        refreshInstalled()
    }

    fun refreshInstalled() {
        val packsOnDisk = TinyAsrCatalog.packs
            .filter { File(modelsDir, it.localFileName).let { f -> f.exists() && f.length() > 100_000 } }
            .map { it.packId }
            .toSet()
        val vadOk = vadFile().let { it.exists() && it.length() > 50_000 }
        val lidOk = lidFile().let { it.exists() && it.length() > 100_000 }
        val total = modelsDir.listFiles()?.filter { !it.name.endsWith(".tmp") }?.sumOf { it.length() } ?: 0L

        val savedCodes = prefs.getStringSet(KEY_ENABLED_LANGS, null)
        val validInstalledLangs = if (savedCodes == null && packsOnDisk.isNotEmpty() && vadOk) {
            // Migrate any pre-existing pack on disk by enabling only its primary language
            val migrated = packsOnDisk.mapNotNull { pid ->
                TinyAsrCatalog.packById[pid]?.includedCodes?.firstOrNull()
            }.toSet()
            saveEnabledLangs(migrated)
            migrated
        } else {
            val raw = savedCodes ?: emptySet()
            // Keep only languages whose underlying pack + VAD actually exist on disk
            val filtered = raw.filter { code ->
                val pack = TinyAsrCatalog.packForLanguage(code)
                pack != null && pack.packId in packsOnDisk && vadOk
            }.toSet()
            if (filtered != raw) saveEnabledLangs(filtered)
            filtered
        }

        _state.update {
            it.copy(
                installedLangCodes = validInstalledLangs,
                cachedPackIds = packsOnDisk,
                hasVad = vadOk,
                hasLid = lidOk,
                totalStorageBytes = total,
            )
        }
    }

    private fun saveEnabledLangs(codes: Set<String>) {
        prefs.edit().putStringSet(KEY_ENABLED_LANGS, codes.toSet()).apply()
    }

    fun vadFile(): File = File(modelsDir, TinyAsrCatalog.SILERO_VAD_FILE)
    fun lidFile(): File = File(modelsDir, TinyAsrCatalog.TINYLID_FILE)
    fun paraFile(): File = File(modelsDir, TinyAsrCatalog.TINYPAR_FILE)

    fun modelFileForLanguage(langCode: String): File? {
        if (!isLanguageInstalled(langCode)) return null
        val pack = TinyAsrCatalog.packForLanguage(langCode) ?: return null
        val f = File(modelsDir, pack.localFileName)
        return if (f.exists() && f.length() > 100_000) f else null
    }

    fun isLanguageInstalled(langCode: String): Boolean {
        return langCode in _state.value.installedLangCodes && _state.value.hasVad
    }

    fun installedLanguages(): List<LanguageItem> {
        val codes = _state.value.installedLangCodes
        if (!_state.value.hasVad || codes.isEmpty()) return emptyList()
        return TinyAsrCatalog.languages.filter { it.code in codes }
    }

    /**
     * Downloads ONLY the selected language (sharing cached pack files invisibly on disk so
     * clicking one language never triggers download spinners on other languages).
     */
    fun startDownloadLanguage(langCode: String) {
        val lang = TinyAsrCatalog.findLanguage(langCode) ?: return
        val pack = TinyAsrCatalog.packById[lang.packId] ?: return
        val packFile = File(modelsDir, pack.localFileName)

        // If the underlying model pack + VAD are already on disk, activate this single language immediately!
        if (packFile.exists() && packFile.length() > 100_000 && vadFile().exists() && vadFile().length() > 50_000) {
            val updated = _state.value.installedLangCodes + lang.code
            saveEnabledLangs(updated)
            _state.update {
                it.copy(
                    installedLangCodes = updated,
                    downloadErrorsByLang = it.downloadErrorsByLang - lang.code,
                )
            }
            return
        }

        // Track ONLY this exact language code as actively downloading
        val watchers = requestedLangsForPack.computeIfAbsent(pack.packId) {
            ConcurrentHashMap.newKeySet()
        }
        watchers.add(lang.code)

        _state.update {
            it.copy(
                downloadingProgressByLang = it.downloadingProgressByLang + (lang.code to 0.01f),
                downloadErrorsByLang = it.downloadErrorsByLang - lang.code,
            )
        }

        // If the underlying pack is already downloading for another explicitly-tapped language, just attach to it
        if (activePackJobs.containsKey(pack.packId)) return

        val job = scope.launch {
            try {
                // 1. Ensure Silero VAD is installed (required by TinyASR)
                if (!vadFile().exists() || vadFile().length() < 50_000) {
                    downloadAndGunzip(
                        urlString = TinyAsrCatalog.SILERO_VAD_URL,
                        destFile = vadFile(),
                        expectedCompressedBytes = TinyAsrCatalog.SILERO_VAD_BYTES,
                    ) { frac ->
                        updatePackWatchersProgress(pack.packId, (frac * 0.08f).coerceAtLeast(0.01f))
                    }
                }

                // 2. Fetch lightweight tinypar (0.68 MB) if missing for smart paragraphing
                if (!paraFile().exists() || paraFile().length() < 10_000) {
                    runCatching {
                        downloadAndGunzip(
                            urlString = TinyAsrCatalog.TINYPAR_URL,
                            destFile = paraFile(),
                            expectedCompressedBytes = TinyAsrCatalog.TINYPAR_BYTES,
                        ) {}
                    }
                }

                // 3. Download and decompress the model pack
                downloadAndGunzip(
                    urlString = pack.downloadUrl,
                    destFile = packFile,
                    expectedCompressedBytes = pack.downloadSizeBytes,
                ) { frac ->
                    updatePackWatchersProgress(pack.packId, (0.08f + frac * 0.92f).coerceIn(0.08f, 0.99f))
                }

                // Enable ONLY the specific language(s) the user actually tapped
                val completedLangs = requestedLangsForPack.remove(pack.packId)?.toSet() ?: setOf(lang.code)
                val updated = _state.value.installedLangCodes + completedLangs
                saveEnabledLangs(updated)
                refreshInstalled()
            } catch (_: CancellationException) {
                File(modelsDir, "${pack.localFileName}.tmp").delete()
            } catch (t: Throwable) {
                File(modelsDir, "${pack.localFileName}.tmp").delete()
                val failedLangs = requestedLangsForPack.remove(pack.packId)?.toSet() ?: setOf(lang.code)
                val msg = t.message ?: "Download failed"
                _state.update { st ->
                    st.copy(
                        downloadErrorsByLang = st.downloadErrorsByLang + failedLangs.associateWith { msg },
                    )
                }
            } finally {
                activePackJobs.remove(pack.packId)
                val remaining = requestedLangsForPack.remove(pack.packId)?.toSet() ?: emptySet()
                val toClear = remaining + lang.code
                _state.update { st ->
                    st.copy(
                        downloadingProgressByLang = st.downloadingProgressByLang - toClear,
                    )
                }
            }
        }
        activePackJobs[pack.packId] = job
    }

    private fun updatePackWatchersProgress(packId: String, progress: Float) {
        val langs = requestedLangsForPack[packId]?.toSet() ?: return
        if (langs.isEmpty()) return
        _state.update { st ->
            st.copy(
                downloadingProgressByLang = st.downloadingProgressByLang + langs.associateWith { progress },
            )
        }
    }

    fun cancelDownloadLanguage(langCode: String) {
        val lang = TinyAsrCatalog.findLanguage(langCode) ?: return
        val watchers = requestedLangsForPack[lang.packId]
        watchers?.remove(lang.code)

        _state.update { st ->
            st.copy(
                downloadingProgressByLang = st.downloadingProgressByLang - lang.code,
                downloadErrorsByLang = st.downloadErrorsByLang - lang.code,
            )
        }

        // Only cancel the network download if no other explicitly-tapped language still needs this pack
        if (watchers == null || watchers.isEmpty()) {
            requestedLangsForPack.remove(lang.packId)
            activePackJobs.remove(lang.packId)?.cancel()
            TinyAsrCatalog.packById[lang.packId]?.let { pack ->
                File(modelsDir, "${pack.localFileName}.tmp").delete()
            }
        }
    }

    fun deleteLanguage(langCode: String) {
        cancelDownloadLanguage(langCode)
        val lang = TinyAsrCatalog.findLanguage(langCode) ?: return
        val updated = _state.value.installedLangCodes - lang.code
        saveEnabledLangs(updated)

        // Delete the underlying .tzf file from disk only if no other installed language still uses this pack
        val stillUsed = updated.any { code -> TinyAsrCatalog.findLanguage(code)?.packId == lang.packId }
        if (!stillUsed) {
            TinyAsrCatalog.packById[lang.packId]?.let { pack ->
                File(modelsDir, pack.localFileName).delete()
            }
        }
        refreshInstalled()
    }

    suspend fun ensureAutoDetectModel(): File = withContext(Dispatchers.IO) {
        if (!vadFile().exists() || vadFile().length() < 50_000) {
            downloadAndGunzip(TinyAsrCatalog.SILERO_VAD_URL, vadFile(), TinyAsrCatalog.SILERO_VAD_BYTES) {}
        }
        val lid = lidFile()
        if (!lid.exists() || lid.length() < 100_000) {
            downloadAndGunzip(TinyAsrCatalog.TINYLID_URL, lid, TinyAsrCatalog.TINYLID_BYTES) {}
        }
        refreshInstalled()
        lid
    }

    private suspend fun downloadAndGunzip(
        urlString: String,
        destFile: File,
        expectedCompressedBytes: Long,
        onProgress: (Float) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val tmpFile = File(destFile.parentFile, "${destFile.name}.tmp")
        tmpFile.delete()

        val conn = openFollowingRedirects(urlString)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code downloading ${destFile.name}")
            }
            val totalBytes = conn.contentLengthLong.takeIf { it > 0 } ?: expectedCompressedBytes

            val countingStream = CountingInputStream(BufferedInputStream(conn.inputStream, 32 * 1024)) { read ->
                if (!isActive) throw CancellationException("Cancelled")
                onProgress((read.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
            }

            GZIPInputStream(countingStream, 32 * 1024).use { gz ->
                FileOutputStream(tmpFile).use { out ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        if (!isActive) throw CancellationException("Cancelled")
                        val n = gz.read(buffer)
                        if (n <= 0) break
                        out.write(buffer, 0, n)
                    }
                    out.flush()
                }
            }

            if (destFile.exists()) destFile.delete()
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun openFollowingRedirects(startUrl: String): HttpURLConnection {
        var current = startUrl
        repeat(6) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 45_000
                setRequestProperty("User-Agent", "AudioToText-Android/1.0")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) return conn
                current = URL(URL(current), loc).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects downloading model")
    }

    private class CountingInputStream(
        private val inner: InputStream,
        private val onBytes: (Long) -> Unit,
    ) : InputStream() {
        private var count = 0L
        private var lastReported = 0L

        override fun read(): Int {
            val b = inner.read()
            if (b >= 0) {
                count++
                maybeReport()
            }
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = inner.read(b, off, len)
            if (n > 0) {
                count += n
                maybeReport()
            }
            return n
        }

        private fun maybeReport() {
            if (count - lastReported >= 65_536L) {
                lastReported = count
                onBytes(count)
            }
        }

        override fun close() {
            inner.close()
        }
    }

    companion object {
        private const val KEY_ENABLED_LANGS = "enabled_language_codes"
    }
}
