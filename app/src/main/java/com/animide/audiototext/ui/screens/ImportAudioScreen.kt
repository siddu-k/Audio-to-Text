package com.animide.audiototext.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animide.audiototext.AudioToTextApp
import com.animide.audiototext.asr.TinyAsrCatalog
import com.animide.audiototext.audio.AudioDecoderEngine
import com.animide.audiototext.audio.MediaFileInfo
import com.animide.audiototext.data.SourceType
import com.animide.audiototext.export.formatDurationClock
import com.animide.audiototext.export.formatFileSize
import com.animide.audiototext.ui.components.AudioFileDocBadge
import com.animide.audiototext.ui.components.NeoAudioSlider
import com.animide.audiototext.ui.components.NeoBackgroundCanvas
import com.animide.audiototext.ui.components.NeoButton
import com.animide.audiototext.ui.components.NeoCard
import com.animide.audiototext.ui.components.NeoFlatCard
import com.animide.audiototext.ui.components.NeoLanguagePickerDialog
import com.animide.audiototext.ui.components.NeoPlayPauseButton
import com.animide.audiototext.ui.components.NeoSubTopBar
import com.animide.audiototext.ui.components.RealWaveformView
import com.animide.audiototext.ui.components.TranscriptionCompleteDialog
import com.animide.audiototext.ui.theme.NeoTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun ImportAudioScreen(
    app: AudioToTextApp,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onOpenDownloadLanguage: () -> Unit,
    onOpenResult: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = NeoTheme.colors
    val scope = rememberCoroutineScope()
    val settings by app.settingsStore.settings.collectAsState()
    val modelState by app.modelManager.state.collectAsState()
    val playback by app.playbackController.state.collectAsState()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var mediaInfo by remember { mutableStateOf<MediaFileInfo?>(null) }
    var waveformBars by remember { mutableStateOf<List<Float>>(emptyList()) }
    var isAnalyzingAudio by remember { mutableStateOf(false) }

    val installedLanguages = remember(modelState) { app.modelManager.installedLanguages() }
    var selectedLangCode by remember {
        mutableStateOf(
            installedLanguages.firstOrNull { it.code == settings.defaultLanguageCode }?.code
                ?: installedLanguages.firstOrNull()?.code
                ?: settings.defaultLanguageCode
        )
    }
    var langMenuExpanded by remember { mutableStateOf(false) }

    var isProcessing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Processing with TinyASR...") }
    var progress by remember { mutableFloatStateOf(0f) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var completedProjectId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(installedLanguages) {
        if (installedLanguages.isNotEmpty() && installedLanguages.none { it.code == selectedLangCode }) {
            selectedLangCode = installedLanguages.first().code
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            app.playbackController.stop()
            app.transcriptionService.cancelActive()
            activeJob?.cancel()
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            app.playbackController.stop()
            selectedUri = uri
            errorMessage = null
            waveformBars = emptyList()
            isAnalyzingAudio = true
            scope.launch {
                runCatching {
                    val info = AudioDecoderEngine.inspectMedia(context, uri)
                    mediaInfo = info
                    val bars = AudioDecoderEngine.extractWaveformBars(context, uri, barCount = 44)
                    waveformBars = bars
                }.onFailure { t ->
                    errorMessage = t.message ?: "Unable to read the selected audio file."
                }
                isAnalyzingAudio = false
            }
        }
    }

    val activeForThisUri = selectedUri != null && playback.activeSourceId == selectedUri.toString()
    val totalDurationMs = mediaInfo?.durationMs?.takeIf { it > 0 } ?: playback.durationMs
    val currentPosMs = if (activeForThisUri) playback.positionMs else 0L
    val playbackFraction = if (totalDurationMs > 0L) (currentPosMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val selectedLangItem = TinyAsrCatalog.findLanguage(selectedLangCode)
    val isSelectedModelReady = app.modelManager.isLanguageInstalled(selectedLangCode)

    Box(modifier = Modifier.fillMaxSize()) {
        NeoBackgroundCanvas()

        Column(modifier = Modifier.fillMaxSize()) {
            NeoSubTopBar(
                title = "Import Audio",
                onBack = {
                    app.playbackController.stop()
                    onBack()
                },
                onHome = {
                    app.playbackController.stop()
                    onHome()
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
            ) {
                Spacer(Modifier.height(6.dp))

                // File Card (empty picker state OR selected file card matching showcase)
                if (mediaInfo == null) {
                    NeoCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(24.dp),
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.lavenderBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AudioFile,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Select Audio File",
                                color = colors.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Supports MP3, WAV, M4A, AAC, OGG, FLAC",
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                            )
                            Spacer(Modifier.height(16.dp))
                            NeoButton(
                                text = "Browse Audio Files",
                                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    val info = mediaInfo!!
                    NeoFlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = colors.surface,
                        borderColor = colors.borderSubtle,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(14.dp),
                        onClick = {
                            if (!isProcessing) audioPicker.launch(arrayOf("audio/*"))
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AudioFileDocBadge(size = 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = info.displayName,
                                    color = colors.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${formatFileSize(info.sizeBytes)} • ${formatDurationClock(info.durationMs)}",
                                    color = colors.textSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            Text(
                                text = "Change",
                                color = colors.primary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Actual Audio Waveform Visualization
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isAnalyzingAudio) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.5.dp,
                                    color = colors.primary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Analyzing audio waveform...",
                                    color = colors.textSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        } else {
                            RealWaveformView(
                                amplitudes = waveformBars,
                                progress = playbackFraction,
                                onSeek = { frac ->
                                    if (totalDurationMs > 0L) {
                                        selectedUri?.let { u ->
                                            if (!activeForThisUri) app.playbackController.togglePlayUri(u)
                                            app.playbackController.seekTo((frac * totalDurationMs).toLong())
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Playback controls matching Showcase with smooth Neo-Brutalist slider & play button
                    var previewFrac by remember(selectedUri) { mutableStateOf<Float?>(null) }
                    val displayPosMs = previewFrac?.let { (it * totalDurationMs).toLong() } ?: currentPosMs

                    NeoFlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = colors.surface,
                        borderColor = colors.border,
                        borderWidth = 1.6.dp,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NeoPlayPauseButton(
                                isPlaying = activeForThisUri && playback.isPlaying,
                                enabled = selectedUri != null && !isProcessing,
                                size = 44.dp,
                                onClick = {
                                    selectedUri?.let { app.playbackController.togglePlayUri(it) }
                                },
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = formatDurationClock(displayPosMs),
                                        color = colors.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        text = formatDurationClock(totalDurationMs),
                                        color = colors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                NeoAudioSlider(
                                    value = playbackFraction,
                                    enabled = totalDurationMs > 0L && !isProcessing,
                                    onScrubPreview = { previewFrac = it },
                                    onSeekCommitted = { frac ->
                                        previewFrac = null
                                        if (totalDurationMs > 0L) {
                                            selectedUri?.let { u ->
                                                app.playbackController.seekUriTo(u, (frac * totalDurationMs).toLong())
                                            }
                                        }
                                    },
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (playback.isMuted) colors.lavenderBg else colors.surfaceMuted)
                                    .clickable { app.playbackController.toggleMute() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (playback.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Mute",
                                    tint = if (playback.isMuted) colors.primary else colors.textPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Language Selection Card matching Showcase
                NeoFlatCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.surface,
                    borderColor = colors.borderSubtle,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    onClick = {
                        if (!isProcessing) langMenuExpanded = true
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Language",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = selectedLangItem?.name ?: selectedLangCode.uppercase(),
                            color = if (isSelectedModelReady) colors.textPrimary else colors.destructive,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (langMenuExpanded) {
                    NeoLanguagePickerDialog(
                        title = "Select Language",
                        languages = installedLanguages,
                        selectedCode = selectedLangCode,
                        onSelect = { selectedLangCode = it.code },
                        onDownloadMore = onOpenDownloadLanguage,
                        onDismiss = { langMenuExpanded = false },
                    )
                }

                if (!isSelectedModelReady) {
                    Spacer(Modifier.height(10.dp))
                    NeoFlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = colors.lavenderBg.copy(alpha = 0.65f),
                        borderColor = colors.primary,
                        contentPadding = PaddingValues(12.dp),
                        onClick = onOpenDownloadLanguage,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Download the ${selectedLangItem?.name ?: selectedLangCode} TinyASR model first to transcribe offline.",
                                color = colors.textPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Download →",
                                color = colors.primary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Start Transcription CTA Button
                NeoButton(
                    text = if (isProcessing) "Transcribing..." else "Start Transcription",
                    trailingIcon = Icons.Rounded.PlayArrow,
                    enabled = mediaInfo != null && !isProcessing && !isAnalyzingAudio && isSelectedModelReady,
                    onClick = {
                        val uri = selectedUri ?: return@NeoButton
                        val info = mediaInfo ?: return@NeoButton
                        app.playbackController.stop()
                        errorMessage = null
                        isProcessing = true
                        progress = 0.02f
                        statusText = "Decoding audio..."

                        activeJob = scope.launch {
                            try {
                                val outWav = app.transcriptionService.createProjectAudioFile("audio")
                                val decoded = AudioDecoderEngine.decodeToPcm16kAndWav(
                                    context = context,
                                    uri = uri,
                                    outputWavFile = outWav,
                                ) { decFrac ->
                                    progress = (decFrac * 0.20f).coerceIn(0.02f, 0.20f)
                                }

                                val project = app.transcriptionService.transcribeAndSave(
                                    title = info.displayName,
                                    sourceType = SourceType.AUDIO,
                                    savedWavFile = decoded.savedWavFile,
                                    pcm16kMono = decoded.pcm16kMono,
                                    selectedLanguageCode = selectedLangCode,
                                    durationMs = decoded.durationMs,
                                    onStatus = { statusText = it },
                                    onProgress = { asrFrac ->
                                        progress = (0.20f + asrFrac * 0.80f).coerceIn(0.20f, 1f)
                                    },
                                ).getOrThrow()

                                completedProjectId = project.id
                            } catch (_: CancellationException) {
                                // User cancelled
                            } catch (t: Throwable) {
                                if (t.message != "CANCELLED") {
                                    errorMessage = t.message ?: "Transcription failed."
                                }
                            } finally {
                                isProcessing = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                // Real TinyASR Processing Progress Card
                if (isProcessing) {
                    Spacer(Modifier.height(14.dp))
                    NeoFlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = colors.surface,
                        borderColor = colors.borderSubtle,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = colors.primary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = statusText,
                                    color = colors.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    color = colors.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                color = colors.primary,
                                trackColor = colors.lavenderBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(Modifier.height(12.dp))
                    NeoFlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = colors.destructiveBg,
                        borderColor = colors.destructive,
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = colors.destructive,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Cancel button matching showcase
                NeoButton(
                    text = "Cancel",
                    isPrimary = false,
                    onClick = {
                        if (isProcessing) {
                            app.transcriptionService.cancelActive()
                            activeJob?.cancel()
                            isProcessing = false
                        } else {
                            app.playbackController.stop()
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    completedProjectId?.let { projectId ->
        TranscriptionCompleteDialog(
            onViewResult = {
                completedProjectId = null
                onOpenResult(projectId)
            },
            onDismiss = {
                completedProjectId = null
            },
        )
    }
}
