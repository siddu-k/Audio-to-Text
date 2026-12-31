package com.animide.audiototext.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.animide.audiototext.AudioToTextApp
import com.animide.audiototext.asr.TinyAsrCatalog
import com.animide.audiototext.audio.LiveAudioRecorder
import com.animide.audiototext.audio.RecordingPhase
import com.animide.audiototext.data.SourceType
import com.animide.audiototext.export.formatDurationHms
import com.animide.audiototext.ui.components.NeoBackgroundCanvas
import com.animide.audiototext.ui.components.NeoButton
import com.animide.audiototext.ui.components.NeoCard
import com.animide.audiototext.ui.components.NeoFlatCard
import com.animide.audiototext.ui.components.NeoLanguagePickerDialog
import com.animide.audiototext.ui.components.NeoSubTopBar
import com.animide.audiototext.ui.components.RealWaveformView
import com.animide.audiototext.ui.components.TranscriptionCompleteDialog
import com.animide.audiototext.ui.theme.NeoTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiveRecordingScreen(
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

    val recorder = remember { LiveAudioRecorder() }
    val recState by recorder.state.collectAsState()

    val installedLanguages = remember(modelState) { app.modelManager.installedLanguages() }
    var selectedLangCode by remember {
        mutableStateOf(
            installedLanguages.firstOrNull { it.code == settings.defaultLanguageCode }?.code
                ?: installedLanguages.firstOrNull()?.code
                ?: settings.defaultLanguageCode
        )
    }
    var langMenuExpanded by remember { mutableStateOf(false) }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var isTranscribing by remember { mutableStateOf(false) }
    var transcribeProgress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Transcribing...") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var completedProjectId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(installedLanguages) {
        if (installedLanguages.isNotEmpty() && installedLanguages.none { it.code == selectedLangCode }) {
            selectedLangCode = installedLanguages.first().code
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            errorMessage = null
            recorder.start()
        } else {
            errorMessage = "Microphone permission is required for live recording."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recorder.cancel()
            app.transcriptionService.cancelActive()
            activeJob?.cancel()
        }
    }

    val isRecording = recState.phase == RecordingPhase.RECORDING
    val isPaused = recState.phase == RecordingPhase.PAUSED
    val isIdle = recState.phase == RecordingPhase.IDLE

    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val idleBreath by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "idleBreath",
    )

    // Voice-reactive spring animations driven directly by live microphone amplitude
    val voiceLevel = if (isRecording) recState.currentLevel else 0f
    val outerRingScale by animateFloatAsState(
        targetValue = if (isRecording) (0.94f + voiceLevel * 0.42f) * idleBreath else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "outerRingScale",
    )
    val midRingScale by animateFloatAsState(
        targetValue = if (isRecording) (0.97f + voiceLevel * 0.24f) else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "midRingScale",
    )
    val micCoreScale by animateFloatAsState(
        targetValue = if (isRecording) (1.0f + voiceLevel * 0.11f) else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "micCoreScale",
    )

    val selectedLangItem = TinyAsrCatalog.findLanguage(selectedLangCode)
    val isSelectedModelReady = app.modelManager.isLanguageInstalled(selectedLangCode)

    Box(modifier = Modifier.fillMaxSize()) {
        NeoBackgroundCanvas()

        Column(modifier = Modifier.fillMaxSize()) {
            NeoSubTopBar(
                title = "Live Recording",
                onBack = {
                    recorder.cancel()
                    onBack()
                },
                onHome = {
                    recorder.cancel()
                    onHome()
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(14.dp))

                // Voice-Reactive Concentric Purple Mic Button matching Showcase Panel 3
                Box(
                    modifier = Modifier.size(210.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Outer soft lavender aura ring reacting strongly to live voice amplitude
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .scale(outerRingScale)
                            .clip(CircleShape)
                            .background(colors.lavenderBg.copy(alpha = (0.50f + voiceLevel * 0.45f).coerceAtMost(0.95f)))
                    )
                    // Middle crisp purple ring reacting to voice syllables
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .scale(midRingScale)
                            .clip(CircleShape)
                            .border(
                                BorderStroke(
                                    width = (4.5f + voiceLevel * 3.5f).dp,
                                    color = colors.primary.copy(alpha = (0.45f + voiceLevel * 0.55f).coerceAtMost(1f)),
                                ),
                                CircleShape,
                            )
                            .background(colors.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .scale(micCoreScale)
                                .clip(CircleShape)
                                .background(if (isRecording) colors.primary else colors.primaryDark)
                                .clickable(enabled = !isTranscribing) {
                                    errorMessage = null
                                    if (!isSelectedModelReady) {
                                        errorMessage = "Please download ${selectedLangItem?.name ?: selectedLangCode} from Download Language first."
                                        return@clickable
                                    }
                                    when (recState.phase) {
                                        RecordingPhase.IDLE -> {
                                            if (hasPermission) {
                                                recorder.start()
                                            } else {
                                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }

                                        RecordingPhase.RECORDING -> recorder.pause()
                                        RecordingPhase.PAUSED -> recorder.resume()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Record Microphone",
                                tint = Color.White,
                                modifier = Modifier.size(56.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Large Recording Timer
                Text(
                    text = formatDurationHms(recState.elapsedMs),
                    color = colors.textPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )

                Spacer(Modifier.height(22.dp))

                // Real-time Microphone Waveform
                RealWaveformView(
                    amplitudes = recState.waveformBars,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp),
                )

                Spacer(Modifier.height(28.dp))

                // Pause / Resume & Stop Buttons matching Showcase Panel 3
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NeoButton(
                        text = if (isPaused) "Resume" else if (isIdle) "Start" else "Pause",
                        leadingIcon = if (isRecording) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        isPrimary = false,
                        enabled = !isTranscribing,
                        onClick = {
                            errorMessage = null
                            when (recState.phase) {
                                RecordingPhase.IDLE -> {
                                    if (!isSelectedModelReady) {
                                        errorMessage = "Please download a language model first."
                                    } else if (hasPermission) {
                                        recorder.start()
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }

                                RecordingPhase.RECORDING -> recorder.pause()
                                RecordingPhase.PAUSED -> recorder.resume()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )

                    NeoButton(
                        text = "Stop",
                        leadingIcon = Icons.Rounded.Stop,
                        isPrimary = false,
                        enabled = !isIdle && !isTranscribing,
                        onClick = {
                            val elapsed = recState.elapsedMs
                            val wavFile = app.transcriptionService.createProjectAudioFile("rec")
                            val saved = recorder.stopAndSave(wavFile)
                            if (saved == null) {
                                errorMessage = "Recording was too short. Please speak for at least 1 second."
                                return@NeoButton
                            }
                            val (file, pcm) = saved
                            isTranscribing = true
                            transcribeProgress = 0.05f
                            statusText = "Transcribing..."
                            errorMessage = null

                            val stamp = SimpleDateFormat("MMM_dd_HHmm", Locale.getDefault()).format(Date())
                            activeJob = scope.launch {
                                try {
                                    val project = app.transcriptionService.transcribeAndSave(
                                        title = "Voice_Note_$stamp",
                                        sourceType = SourceType.RECORDING,
                                        savedWavFile = file,
                                        pcm16kMono = pcm,
                                        selectedLanguageCode = selectedLangCode,
                                        durationMs = elapsed,
                                        onStatus = { statusText = it },
                                        onProgress = { transcribeProgress = it },
                                    ).getOrThrow()
                                    completedProjectId = project.id
                                } catch (_: CancellationException) {
                                    // cancelled
                                } catch (t: Throwable) {
                                    if (t.message != "CANCELLED") {
                                        errorMessage = t.message ?: "Transcription failed."
                                    }
                                } finally {
                                    isTranscribing = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Full-width Neo-Brutalist Language Selector right above the status note
                NeoCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.surface,
                    cornerRadius = 12.dp,
                    shadowOffset = 3.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = if (isIdle && !isTranscribing) {
                        { langMenuExpanded = true }
                    } else {
                        null
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Language: ",
                            color = colors.textSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = selectedLangItem?.name ?: selectedLangCode.uppercase(),
                            color = if (isSelectedModelReady) colors.textPrimary else colors.destructive,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(Modifier.width(6.dp))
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

                Spacer(Modifier.height(12.dp))

                // Bottom Status Pill matching Showcase ("Transcribing...")
                val pillLabel = when {
                    isTranscribing -> "$statusText ${(transcribeProgress * 100).toInt()}%"
                    isRecording -> "Recording live audio..."
                    isPaused -> "Recording paused — tap Resume or Stop"
                    !isSelectedModelReady -> "Download a language model to transcribe"
                    else -> "Tap the microphone to start recording"
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.lavenderBg)
                        .clickable(enabled = !isSelectedModelReady && !isTranscribing) {
                            onOpenDownloadLanguage()
                        }
                        .padding(vertical = 15.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (isTranscribing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.5.dp,
                                color = colors.primary,
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            text = pillLabel,
                            color = colors.primaryDark,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                val combinedError = errorMessage ?: recState.error
                if (combinedError != null) {
                    Spacer(Modifier.height(12.dp))
                    NeoFlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = colors.destructiveBg,
                        borderColor = colors.destructive,
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Text(
                            text = combinedError,
                            color = colors.destructive,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    completedProjectId?.let { id ->
        TranscriptionCompleteDialog(
            onViewResult = {
                completedProjectId = null
                onOpenResult(id)
            },
            onDismiss = { completedProjectId = null },
        )
    }
}
