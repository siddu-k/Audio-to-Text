package com.animide.audiototext

import android.app.Application
import android.content.Context
import android.os.Bundle
import com.animide.audiototext.asr.ModelDownloadManager
import com.animide.audiototext.asr.TinyAsrCatalog
import com.animide.audiototext.asr.TinyAsrNative
import com.animide.audiototext.audio.AudioDecoderEngine
import com.animide.audiototext.audio.AudioPlaybackController
import com.animide.audiototext.data.ProjectRepository
import com.animide.audiototext.data.SettingsStore
import com.animide.audiototext.data.SourceType
import com.animide.audiototext.data.TranscriptionProject
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.firebase.analytics.FirebaseAnalytics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class AudioToTextApp : Application() {
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var projectRepository: ProjectRepository
        private set
    lateinit var modelManager: ModelDownloadManager
        private set
    lateinit var playbackController: AudioPlaybackController
        private set
    lateinit var transcriptionService: TranscriptionService
        private set
    var firebaseAnalytics: FirebaseAnalytics? = null
        private set

    private val adsInitialized = AtomicBoolean(false)
    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        settingsStore = SettingsStore(this)
        projectRepository = ProjectRepository(this)
        modelManager = ModelDownloadManager(this)
        playbackController = AudioPlaybackController(this)
        firebaseAnalytics = runCatching { FirebaseAnalytics.getInstance(this) }.getOrNull()
        transcriptionService = TranscriptionService(
            context = this,
            modelManager = modelManager,
            projectRepository = projectRepository,
            settingsStore = settingsStore,
            analytics = firebaseAnalytics,
        )
    }

    fun initializeMobileAdsIfNeeded() {
        _canRequestAds.value = true
        if (!adsInitialized.compareAndSet(false, true)) return
        runCatching {
            val requestConfig = RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE)
                .build()
            MobileAds.setRequestConfiguration(requestConfig)
            MobileAds.initialize(this) {}
        }
    }

    fun clearTemporaryFiles(): Long {
        var freed = 0L
        cacheDir.listFiles()?.forEach { f ->
            freed += deleteRecursiveSize(f)
        }
        return freed
    }

    fun calculateTempCacheBytes(): Long = dirSize(cacheDir)

    private fun dirSize(f: File): Long {
        if (!f.exists()) return 0L
        if (f.isFile) return f.length()
        return f.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }

    private fun deleteRecursiveSize(f: File): Long {
        if (!f.exists()) return 0L
        var bytes = 0L
        if (f.isDirectory) {
            f.listFiles()?.forEach { bytes += deleteRecursiveSize(it) }
        } else {
            bytes += f.length()
        }
        f.delete()
        return bytes
    }
}

class TranscriptionService(
    private val context: Context,
    private val modelManager: ModelDownloadManager,
    private val projectRepository: ProjectRepository,
    private val settingsStore: SettingsStore,
    private val analytics: FirebaseAnalytics? = null,
) {
    /**
     * Runs real offline TinyASR transcription (with optional tinylid auto-detect) on 16 kHz mono PCM,
     * saves the result into SQLite Projects DB, and returns the created [TranscriptionProject].
     */
    suspend fun transcribeAndSave(
        title: String,
        sourceType: SourceType,
        savedWavFile: File,
        pcm16kMono: FloatArray,
        selectedLanguageCode: String,
        durationMs: Long,
        onStatus: (String) -> Unit,
        onProgress: (Float) -> Unit,
    ): Result<TranscriptionProject> = withContext(Dispatchers.Default) {
        runCatching {
            val vadFile = modelManager.vadFile()
            if (!vadFile.exists()) {
                throw IllegalStateException("Please download a language model first from Download Language.")
            }

            val autoDetect = settingsStore.settings.value.autoDetectLanguage
            var effectiveLangCode = selectedLanguageCode

            if (autoDetect) {
                val installedLangs = modelManager.installedLanguages()
                if (installedLangs.size > 1) {
                    onStatus("Detecting language...")
                    onProgress(0.05f)
                    val lidFile = runCatching { modelManager.ensureAutoDetectModel() }.getOrNull()
                    if (lidFile != null && lidFile.exists()) {
                        val candidates = installedLangs.map { it.code }
                        val detected = TinyAsrNative.detectLanguage(
                            lidPath = lidFile.absolutePath,
                            vadPath = vadFile.absolutePath,
                            samples = pcm16kMono,
                            candidates = candidates,
                        ).getOrNull()
                        if (detected != null && detected.languageCode.isNotBlank() && modelManager.isLanguageInstalled(detected.languageCode)) {
                            effectiveLangCode = detected.languageCode
                        }
                    }
                }
            }

            val modelFile = modelManager.modelFileForLanguage(effectiveLangCode)
                ?: throw IllegalStateException(
                    "Model for ${TinyAsrCatalog.findLanguage(effectiveLangCode)?.name ?: effectiveLangCode} is not downloaded yet. Open Download Language to install it."
                )

            val paraFile = modelManager.paraFile().takeIf { it.exists() && it.length() > 10_000 }
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

            onStatus("Processing with TinyASR...")
            val result = TinyAsrNative.transcribe(
                asrPath = modelFile.absolutePath,
                vadPath = vadFile.absolutePath,
                paraPath = paraFile?.absolutePath ?: "",
                langCode = effectiveLangCode,
                samples = pcm16kMono,
                threads = threads,
                onProgress = onProgress,
            ).getOrThrow()

            val langName = TinyAsrCatalog.findLanguage(result.languageCode)?.name
                ?: TinyAsrCatalog.findLanguage(effectiveLangCode)?.name
                ?: effectiveLangCode.uppercase()

            val cleanTitle = title.substringBeforeLast('.').ifBlank { "Audio_Transcript" }
            val finalText = result.text.ifBlank { "" }

            val created = projectRepository.createProject(
                title = cleanTitle,
                transcript = finalText,
                words = result.words,
                languageCode = result.languageCode,
                languageName = langName,
                sourceType = sourceType,
                audioFilePath = savedWavFile.absolutePath,
                durationMs = durationMs.coerceAtLeast((pcm16kMono.size * 1000L) / 16_000L),
                fileSizeBytes = savedWavFile.length(),
            )
            runCatching {
                analytics?.logEvent(
                    "transcription_completed",
                    Bundle().apply {
                        putString("source_type", sourceType.value)
                        putString("language_code", result.languageCode)
                    }
                )
            }
            created
        }
    }

    suspend fun retranscribeProject(
        project: TranscriptionProject,
        targetLanguageCode: String,
        onStatus: (String) -> Unit,
        onProgress: (Float) -> Unit,
    ): Result<TranscriptionProject> = withContext(Dispatchers.Default) {
        runCatching {
            val audioFile = File(project.audioFilePath)
            if (!audioFile.exists() || audioFile.length() <= 44L) {
                throw IllegalStateException("Original audio file is no longer available for re-transcription.")
            }
            val vadFile = modelManager.vadFile()
            if (!vadFile.exists()) {
                throw IllegalStateException("Please download a language model first from Download Language.")
            }
            val modelFile = modelManager.modelFileForLanguage(targetLanguageCode)
                ?: throw IllegalStateException(
                    "Model for ${TinyAsrCatalog.findLanguage(targetLanguageCode)?.name ?: targetLanguageCode} is not installed."
                )

            val langDisplay = TinyAsrCatalog.findLanguage(targetLanguageCode)?.name ?: targetLanguageCode.uppercase()
            onStatus("Loading audio...")
            onProgress(0.05f)

            val pcm = AudioDecoderEngine.readWav16kMono(audioFile)
            if (pcm.isEmpty()) {
                throw IllegalStateException("Saved audio contains no readable samples.")
            }

            val paraFile = modelManager.paraFile().takeIf { it.exists() && it.length() > 10_000 }
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

            onStatus("Re-transcribing in $langDisplay...")
            val result = TinyAsrNative.transcribe(
                asrPath = modelFile.absolutePath,
                vadPath = vadFile.absolutePath,
                paraPath = paraFile?.absolutePath ?: "",
                langCode = targetLanguageCode,
                samples = pcm,
                threads = threads,
                onProgress = { p -> onProgress((0.08f + p * 0.92f).coerceIn(0.08f, 1f)) },
            ).getOrThrow()

            val resolvedName = TinyAsrCatalog.findLanguage(result.languageCode)?.name ?: langDisplay
            projectRepository.updateTranscriptionResult(
                id = project.id,
                newTranscript = result.text,
                newWords = result.words,
                newLanguageCode = result.languageCode,
                newLanguageName = resolvedName,
            )

            runCatching {
                analytics?.logEvent(
                    "retranscription_completed",
                    Bundle().apply {
                        putString("language_code", result.languageCode)
                    }
                )
            }

            projectRepository.getById(project.id) ?: project.copy(
                transcript = result.text,
                words = result.words,
                languageCode = result.languageCode,
                languageName = resolvedName,
            )
        }
    }

    fun cancelActive() {
        TinyAsrNative.nativeCancel()
    }

    fun createProjectAudioFile(prefix: String): File {
        val dir = File(context.filesDir, "project_audio").apply { mkdirs() }
        return File(dir, "${prefix}_${System.currentTimeMillis()}.wav")
    }
}
