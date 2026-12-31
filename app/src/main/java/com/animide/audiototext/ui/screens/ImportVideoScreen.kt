package com.animide.audiototext.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.animide.audiototext.AudioToTextApp
import com.animide.audiototext.asr.TinyAsrCatalog
import com.animide.audiototext.audio.AudioDecoderEngine
import com.animide.audiototext.audio.MediaFileInfo
import com.animide.audiototext.data.SourceType
import com.animide.audiototext.export.formatDurationClock
import com.animide.audiototext.export.formatFileSize
import com.animide.audiototext.ui.components.NeoBackgroundCanvas
import com.animide.audiototext.ui.components.NeoButton
import com.animide.audiototext.ui.components.NeoCard
import com.animide.audiototext.ui.components.NeoFlatCard
import com.animide.audiototext.ui.components.NeoLanguagePickerDialog
import com.animide.audiototext.ui.components.NeoSubTopBar
import com.animide.audiototext.ui.components.TranscriptionCompleteDialog
import com.animide.audiototext.ui.theme.NeoTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun ImportVideoScreen(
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

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var mediaInfo by remember { mutableStateOf<MediaFileInfo?>(null) }
    var isVideoPlaying by remember { mutableStateOf(false) }
    var videoPositionMs by remember { mutableLongStateOf(0L) }

    var trimStartMs by remember { mutableLongStateOf(0L) }
    var trimEndMs by remember { mutableLongStateOf(0L) }
    var showTrimSlider by remember { mutableStateOf(false) }
    var saveExtractedAudio by remember { mutableStateOf(true) }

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
    var statusText by remember { mutableStateOf("Extracting audio...") }
    var progress by remember { mutableFloatStateOf(0f) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var completedProjectId by remember { mutableStateOf<String?>(null) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    isVideoPlaying = isPlaying
                }
            })
        }
    }

    LaunchedEffect(isVideoPlaying) {
        while (isActive && isVideoPlaying) {
            videoPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            delay(150L)
        }
    }

    LaunchedEffect(installedLanguages) {
        if (installedLanguages.isNotEmpty() && installedLanguages.none { it.code == selectedLangCode }) {
            selectedLangCode = installedLanguages.first().code
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
            app.transcriptionService.cancelActive()
            activeJob?.cancel()
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            errorMessage = null
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.pause()
            videoPositionMs = 0L

            scope.launch {
                runCatching {
                    val info = AudioDecoderEngine.inspectMedia(context, uri)
                    mediaInfo = info
                    trimStartMs = 0L
                    trimEndMs = info.durationMs
                }.onFailure { t ->
                    errorMessage = t.message ?: "Unable to read the selected video file."
                }
            }
        }
    }

    val totalDurationMs = mediaInfo?.durationMs?.coerceAtLeast(1000L) ?: 1000L
    val selectedLangItem = TinyAsrCatalog.findLanguage(selectedLangCode)
    val isSelectedModelReady = app.modelManager.isLanguageInstalled(selectedLangCode)

    Box(modifier = Modifier.fillMaxSize()) {
        NeoBackgroundCanvas()

        Column(modifier = Modifier.fillMaxSize()) {
            NeoSubTopBar(
                title = "Import Video",
                onBack = onBack,
                onHome = onHome,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
            ) {
                Spacer(Modifier.height(4.dp))

                if (selectedUri == null || mediaInfo == null) {
                    NeoCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(24.dp),
                        onClick = { videoPicker.launch(arrayOf("video/*")) },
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
                                    imageVector = Icons.Rounded.VideoFile,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Select Video File",
                                color = colors.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Supports MP4, MOV, MKV, WEBM",
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                            )
                            Spacer(Modifier.height(16.dp))
                            NeoButton(
                                text = "Browse Video Files",
                                onClick = { videoPicker.launch(arrayOf("video/*")) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    val info = mediaInfo!!

                    // Video Preview Card with Play Overlay + Duration Badge (matching Showcase Panel 2)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black)
                            .border(BorderStroke(1.8.dp, colors.border), RoundedCornerShape(14.dp))
                            .clickable {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = exoPlayer
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )

                        if (!isVideoPlaying) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play Video",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Pause,
                                    contentDescription = "Pause Video",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${formatDurationClock(videoPositionMs)} / ${formatDurationClock(info.durationMs)}",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Video File Info Card
                    NeoFlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = colors.surface,
                        borderColor = colors.borderSubtle,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { if (!isProcessing) videoPicker.launch(arrayOf("video/*")) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.primaryDark),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = info.displayName,
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${formatFileSize(info.sizeBytes)} • ${formatDurationClock(info.durationMs)}",
                                    color = colors.textSecondary,
                                    fontSize = 12.5.sp,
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

                    Spacer(Modifier.height(14.dp))

                    // Trim (Optional) Section matching Showcase
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Trim (Optional)",
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = if (showTrimSlider) "Hide Range" else "Adjust Range",
                            color = colors.primary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { showTrimSlider = !showTrimSlider },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NeoFlatCard(
                            modifier = Modifier.weight(1f),
                            containerColor = colors.surface,
                            borderColor = colors.borderSubtle,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                            onClick = { showTrimSlider = true },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccessTime,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Start",
                                        color = colors.textSecondary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    text = formatDurationClock(trimStartMs),
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }

                        NeoFlatCard(
                            modifier = Modifier.weight(1f),
                            containerColor = colors.surface,
                            borderColor = colors.borderSubtle,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                            onClick = { showTrimSlider = true },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "End",
                                    color = colors.textSecondary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = formatDurationClock(trimEndMs),
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }

                    if (showTrimSlider && totalDurationMs > 1000L) {
                        Spacer(Modifier.height(6.dp))
                        val startFrac = (trimStartMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
                        val endFrac = (trimEndMs.toFloat() / totalDurationMs.toFloat()).coerceIn(startFrac, 1f)
                        RangeSlider(
                            value = startFrac..endFrac,
                            onValueChange = { range ->
                                val newStart = (range.start * totalDurationMs).toLong()
                                val newEnd = (range.endInclusive * totalDurationMs).toLong()
                                if (newEnd - newStart >= 1000L) {
                                    trimStartMs = newStart
                                    trimEndMs = newEnd
                                    exoPlayer.seekTo(newStart)
                                    videoPositionMs = newStart
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = colors.primary,
                                activeTrackColor = colors.primary,
                                inactiveTrackColor = colors.borderSubtle,
                            ),
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Save Extracted Audio Checkbox
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveExtractedAudio = !saveExtractedAudio },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = saveExtractedAudio,
                            onCheckedChange = { saveExtractedAudio = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.primaryDark,
                                checkmarkColor = Color.White,
                            ),
                        )
                        Text(
                            text = "Save Extracted Audio",
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Language Selector Row
                NeoFlatCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.surface,
                    borderColor = colors.borderSubtle,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = { if (!isProcessing) langMenuExpanded = true },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Language",
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = selectedLangItem?.name ?: selectedLangCode.uppercase(),
                            color = if (isSelectedModelReady) colors.textPrimary else colors.destructive,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.textPrimary,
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

                Spacer(Modifier.height(14.dp))

                // Extract & Transcribe CTA
                NeoButton(
                    text = if (isProcessing) "Working..." else "Extract & Transcribe",
                    trailingIcon = Icons.Rounded.PlayArrow,
                    enabled = mediaInfo != null && !isProcessing && isSelectedModelReady,
                    onClick = {
                        val uri = selectedUri ?: return@NeoButton
                        val info = mediaInfo ?: return@NeoButton
                        exoPlayer.pause()
                        errorMessage = null
                        isProcessing = true
                        progress = 0.03f
                        statusText = "Extracting audio..."

                        activeJob = scope.launch {
                            try {
                                val outWav = app.transcriptionService.createProjectAudioFile("video_audio")
                                val endParam = if (trimEndMs > 0L && trimEndMs < info.durationMs) trimEndMs else -1L
                                val decoded = AudioDecoderEngine.decodeToPcm16kAndWav(
                                    context = context,
                                    uri = uri,
                                    outputWavFile = outWav,
                                    startMs = trimStartMs,
                                    endMs = endParam,
                                ) { extFrac ->
                                    progress = (extFrac * 0.35f).coerceIn(0.03f, 0.35f)
                                }

                                if (saveExtractedAudio) {
                                    AudioDecoderEngine.saveAudioToPublicMusic(
                                        context = context,
                                        sourceWav = decoded.savedWavFile,
                                        baseTitle = info.displayName.substringBeforeLast('.'),
                                    )
                                    Toast.makeText(context, "Saved audio to Music/Audio to Text", Toast.LENGTH_SHORT).show()
                                }

                                val project = app.transcriptionService.transcribeAndSave(
                                    title = info.displayName,
                                    sourceType = SourceType.VIDEO,
                                    savedWavFile = decoded.savedWavFile,
                                    pcm16kMono = decoded.pcm16kMono,
                                    selectedLanguageCode = selectedLangCode,
                                    durationMs = decoded.durationMs,
                                    onStatus = { statusText = it },
                                    onProgress = { asrFrac ->
                                        progress = (0.35f + asrFrac * 0.65f).coerceIn(0.35f, 1f)
                                    },
                                ).getOrThrow()

                                completedProjectId = project.id
                            } catch (_: CancellationException) {
                                // cancelled
                            } catch (t: Throwable) {
                                if (t.message != "CANCELLED") {
                                    errorMessage = t.message ?: "Video extraction or transcription failed."
                                }
                            } finally {
                                isProcessing = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (isProcessing) {
                    Spacer(Modifier.height(12.dp))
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
                            Spacer(Modifier.height(8.dp))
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
                    Spacer(Modifier.height(10.dp))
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

                Spacer(Modifier.height(12.dp))

                NeoButton(
                    text = "Cancel",
                    isPrimary = false,
                    onClick = {
                        if (isProcessing) {
                            app.transcriptionService.cancelActive()
                            activeJob?.cancel()
                            isProcessing = false
                        } else {
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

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
