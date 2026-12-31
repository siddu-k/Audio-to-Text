package com.animide.audiototext.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animide.audiototext.AudioToTextApp
import com.animide.audiototext.asr.TinyAsrCatalog
import com.animide.audiototext.audio.AudioDecoderEngine
import com.animide.audiototext.data.ExportFormat
import com.animide.audiototext.export.TranscriptExporter
import com.animide.audiototext.export.formatDurationClock
import com.animide.audiototext.export.formatDurationShort
import com.animide.audiototext.ui.components.AudioFileDocBadge
import com.animide.audiototext.ui.components.NeoAudioSlider
import com.animide.audiototext.ui.components.NeoBackgroundCanvas
import com.animide.audiototext.ui.components.NeoButton
import com.animide.audiototext.ui.components.NeoDialog
import com.animide.audiototext.ui.components.NeoFlatCard
import com.animide.audiototext.ui.components.NeoLanguagePickerDialog
import com.animide.audiototext.ui.components.NeoOptionRowCard
import com.animide.audiototext.ui.components.NeoPlayPauseButton
import com.animide.audiototext.ui.components.NeoSubTopBar
import com.animide.audiototext.ui.components.NeoTextField
import com.animide.audiototext.ui.theme.NeoTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranscriptionResultsScreen(
    app: AudioToTextApp,
    projectId: String,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onOpenDownloadLanguage: () -> Unit,
) {
    val context = LocalContext.current
    val colors = NeoTheme.colors
    val scope = rememberCoroutineScope()
    val projects by app.projectRepository.projects.collectAsState()
    val modelState by app.modelManager.state.collectAsState()
    val playback by app.playbackController.state.collectAsState()

    val project = remember(projects, projectId) { projects.firstOrNull { it.id == projectId } }
    val installedLanguages = remember(modelState) { app.modelManager.installedLanguages() }

    var editableText by remember(projectId) { mutableStateOf(project?.transcript ?: "") }
    var showTimestampsView by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInput by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showMoreDialog by remember { mutableStateOf(false) }
    var showLangPicker by remember { mutableStateOf(false) }

    var isRetranscribing by remember { mutableStateOf(false) }
    var retranscribeStatus by remember { mutableStateOf("Re-transcribing...") }
    var retranscribeProgress by remember { mutableFloatStateOf(0f) }
    var retranscribeJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(project?.transcript) {
        if (project != null && editableText.isEmpty() && project.transcript.isNotEmpty()) {
            editableText = project.transcript
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            app.playbackController.stop()
            if (isRetranscribing) {
                app.transcriptionService.cancelActive()
                retranscribeJob?.cancel()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NeoBackgroundCanvas()

        Column(modifier = Modifier.fillMaxSize()) {
            NeoSubTopBar(
                title = "Transcription Results",
                onBack = {
                    app.playbackController.stop()
                    onBack()
                },
                onHome = {
                    app.playbackController.stop()
                    onHome()
                },
            )

            if (project == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Transcription not found.",
                        color = colors.textSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                return@Column
            }

            val hasAudioFile = project.audioFilePath.isNotBlank() && File(project.audioFilePath).exists()
            val isPlayingThis = playback.activeSourceId == project.audioFilePath && playback.isPlaying
            val activePosMs = if (playback.activeSourceId == project.audioFilePath) playback.positionMs else 0L
            val totalDurMs = project.durationMs.takeIf { it > 0L } ?: playback.durationMs
            val playbackFrac = if (totalDurMs > 0L) (activePosMs.toFloat() / totalDurMs.toFloat()).coerceIn(0f, 1f) else 0f

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
            ) {
                // Header File Card matching Showcase Panel 5
                NeoFlatCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.surface,
                    borderColor = colors.borderSubtle,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AudioFileDocBadge(size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.title,
                                color = colors.textPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${project.languageName} • ${formatDurationShort(project.durationMs)}",
                                color = colors.textSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        if (hasAudioFile) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        scope.launch {
                                            val savedUri = AudioDecoderEngine.saveAudioToPublicMusic(
                                                context = context,
                                                sourceWav = File(project.audioFilePath),
                                                baseTitle = project.title,
                                            )
                                            if (savedUri != null) {
                                                Toast.makeText(context, "Audio saved to Music/Audio to Text", Toast.LENGTH_LONG).show()
                                            } else {
                                                Toast.makeText(context, "Unable to save audio file", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Save audio to device",
                                    tint = colors.primary,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    renameInput = project.title
                                    showRenameDialog = true
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Rename",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                if (project.words.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModeToggleChip(
                            label = "Edit Text",
                            active = !showTimestampsView,
                            onClick = { showTimestampsView = false },
                        )
                        ModeToggleChip(
                            label = "Word Timestamps (${project.words.size})",
                            active = showTimestampsView,
                            onClick = { showTimestampsView = true },
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Main Editable Transcript / Synchronized Word Timestamps Surface
                NeoFlatCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    containerColor = colors.surface,
                    borderColor = colors.borderSubtle,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    if (showTimestampsView && project.words.isNotEmpty()) {
                        val currentSec = activePosMs / 1000f
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = "Tap any word to jump audio playback",
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                project.words.filter { it.text.isNotBlank() }.forEach { w ->
                                    val highlighted = isPlayingThis && currentSec >= w.startSec && currentSec <= (w.endSec + 0.15f)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (highlighted) colors.primary else colors.surfaceMuted)
                                            .clickable(enabled = hasAudioFile) {
                                                app.playbackController.seekToSeconds(w.startSec, project.audioFilePath)
                                            }
                                            .padding(horizontal = 6.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = w.text,
                                            color = if (highlighted) Color.White else colors.textPrimary,
                                            fontSize = 14.5.sp,
                                            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(end = 24.dp),
                            ) {
                                BasicTextField(
                                    value = editableText,
                                    onValueChange = { updated ->
                                        editableText = updated
                                        app.projectRepository.updateTranscript(project.id, updated)
                                    },
                                    textStyle = TextStyle(
                                        color = colors.textPrimary,
                                        fontSize = 16.sp,
                                        lineHeight = 24.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    cursorBrush = SolidColor(colors.primary),
                                    decorationBox = { inner ->
                                        if (editableText.isEmpty()) {
                                            Text(
                                                text = "No speech was detected in this audio. You can type or edit notes here.",
                                                color = colors.textSecondary,
                                                fontSize = 15.sp,
                                            )
                                        }
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            if (editableText.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear text",
                                    tint = colors.textSecondary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                        .clickable {
                                            editableText = ""
                                            app.projectRepository.updateTranscript(project.id, "")
                                        },
                                )
                            }
                        }
                    }
                }

                if (isRetranscribing) {
                    Spacer(Modifier.height(10.dp))
                    NeoFlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = colors.lavenderBg.copy(alpha = 0.65f),
                        borderColor = colors.primary,
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.2.dp,
                                    color = colors.primary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$retranscribeStatus ${(retranscribeProgress * 100).toInt()}%",
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "Cancel",
                                    color = colors.destructive,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.clickable {
                                        app.transcriptionService.cancelActive()
                                        retranscribeJob?.cancel()
                                        isRetranscribing = false
                                    },
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { retranscribeProgress },
                                color = colors.primary,
                                trackColor = colors.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Synchronized Audio Playback Row + Compact Language Re-transcribe Pill beside slider
                val currentLangItem = TinyAsrCatalog.findLanguage(project.languageCode)
                var previewFraction by remember(project.id) { mutableStateOf<Float?>(null) }
                val shownPosMs = previewFraction?.let { (it * totalDurMs).toLong() } ?: activePosMs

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
                            isPlaying = isPlayingThis,
                            enabled = hasAudioFile && !isRetranscribing,
                            size = 44.dp,
                            onClick = { app.playbackController.togglePlayFile(project.audioFilePath) },
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatDurationClock(shownPosMs),
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = formatDurationClock(totalDurMs),
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            NeoAudioSlider(
                                value = playbackFrac,
                                enabled = hasAudioFile && totalDurMs > 0L && !isRetranscribing,
                                onScrubPreview = { previewFraction = it },
                                onSeekCommitted = { frac ->
                                    previewFraction = null
                                    app.playbackController.seekFileTo(project.audioFilePath, (frac * totalDurMs).toLong())
                                },
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        // Compact Neo-Brutalist language chip beside audio slider to re-transcribe in another language
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.lavenderBg)
                                .border(BorderStroke(1.6.dp, colors.border), RoundedCornerShape(10.dp))
                                .clickable(enabled = hasAudioFile && !isRetranscribing) {
                                    showLangPicker = true
                                }
                                .padding(horizontal = 9.dp, vertical = 8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (currentLangItem != null) {
                                    Text(text = currentLangItem.flagEmoji, fontSize = 13.sp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Language,
                                        contentDescription = "Change Language",
                                        tint = colors.primary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = project.languageCode.substringBefore('-').uppercase(),
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Re-transcribe in another language",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 2x3 Action Grid matching Showcase Panel 5: Copy, Export, Share / Rename, Delete, More
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResultActionTile(
                        icon = Icons.Rounded.ContentCopy,
                        label = "Copy",
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText(project.title, editableText))
                            Toast.makeText(context, "Copied transcript", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ResultActionTile(
                        icon = Icons.Rounded.FileUpload,
                        label = "Export",
                        onClick = { showExportDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    ResultActionTile(
                        icon = Icons.Rounded.Share,
                        label = "Share",
                        onClick = { TranscriptExporter.sharePlainText(context, project.copy(transcript = editableText)) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResultActionTile(
                        icon = Icons.Rounded.Edit,
                        label = "Rename",
                        onClick = {
                            renameInput = project.title
                            showRenameDialog = true
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ResultActionTile(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Delete",
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    ResultActionTile(
                        icon = Icons.Rounded.MoreHoriz,
                        label = "More",
                        onClick = { showMoreDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(20.dp))
            }

            // Re-transcribe Language Picker Dialog
            if (showLangPicker) {
                NeoLanguagePickerDialog(
                    title = "Re-transcribe Language",
                    languages = installedLanguages,
                    selectedCode = project.languageCode,
                    onSelect = { chosen ->
                        if (chosen.code != project.languageCode || editableText.isBlank()) {
                            app.playbackController.stop()
                            isRetranscribing = true
                            retranscribeProgress = 0.04f
                            retranscribeStatus = "Re-transcribing in ${chosen.name}..."
                            retranscribeJob = scope.launch {
                                try {
                                    val updated = app.transcriptionService.retranscribeProject(
                                        project = project,
                                        targetLanguageCode = chosen.code,
                                        onStatus = { retranscribeStatus = it },
                                        onProgress = { retranscribeProgress = it },
                                    ).getOrThrow()
                                    editableText = updated.transcript
                                    Toast.makeText(context, "Updated transcript in ${chosen.name}", Toast.LENGTH_SHORT).show()
                                } catch (_: CancellationException) {
                                    // user cancelled
                                } catch (t: Throwable) {
                                    if (t.message != "CANCELLED") {
                                        Toast.makeText(context, t.message ?: "Re-transcription failed", Toast.LENGTH_LONG).show()
                                    }
                                } finally {
                                    isRetranscribing = false
                                }
                            }
                        }
                    },
                    onDownloadMore = onOpenDownloadLanguage,
                    onDismiss = { showLangPicker = false },
                )
            }

            // Rename Dialog
            if (showRenameDialog) {
                NeoDialog(
                    title = "Rename Project",
                    icon = Icons.Rounded.Edit,
                    onDismiss = { showRenameDialog = false },
                ) {
                    NeoTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        placeholder = "Enter title...",
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NeoButton(
                            text = "Cancel",
                            isPrimary = false,
                            onClick = { showRenameDialog = false },
                            modifier = Modifier.weight(1f),
                        )
                        NeoButton(
                            text = "Save",
                            isPrimary = true,
                            onClick = {
                                app.projectRepository.renameProject(project.id, renameInput)
                                showRenameDialog = false
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Delete Confirmation Dialog
            if (showDeleteDialog) {
                NeoDialog(
                    title = "Delete Transcription?",
                    icon = Icons.Rounded.DeleteOutline,
                    iconBg = colors.destructiveBg,
                    iconTint = colors.destructive,
                    onDismiss = { showDeleteDialog = false },
                ) {
                    Text(
                        text = "This will permanently remove \"${project.title}\" from your Projects history.",
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NeoButton(
                            text = "Cancel",
                            isPrimary = false,
                            onClick = { showDeleteDialog = false },
                            modifier = Modifier.weight(1f),
                        )
                        NeoButton(
                            text = "Delete",
                            isDestructive = true,
                            onClick = {
                                app.playbackController.stop()
                                app.projectRepository.deleteProject(project.id)
                                showDeleteDialog = false
                                onBack()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Export Format Dialog (TXT / SRT / PDF)
            if (showExportDialog) {
                val updatedProject = project.copy(transcript = editableText)
                NeoDialog(
                    title = "Export Transcription",
                    icon = Icons.Rounded.FileUpload,
                    onDismiss = { showExportDialog = false },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExportFormat.entries.forEach { fmt ->
                            NeoOptionRowCard(
                                title = fmt.label,
                                subtitle = "Save to Downloads/Audio to Text",
                                icon = when (fmt) {
                                    ExportFormat.SRT -> Icons.Rounded.Subtitles
                                    else -> Icons.Rounded.Description
                                },
                                onClick = {
                                    showExportDialog = false
                                    scope.launch {
                                        TranscriptExporter.exportToDownloads(context, updatedProject, fmt)
                                            .onSuccess { path ->
                                                Toast.makeText(context, "Saved to $path", Toast.LENGTH_LONG).show()
                                            }
                                            .onFailure { err ->
                                                Toast.makeText(context, err.message ?: "Export failed", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // More Actions Dialog
            if (showMoreDialog) {
                val updatedProject = project.copy(transcript = editableText)
                NeoDialog(
                    title = "More Actions",
                    icon = Icons.Rounded.MoreHoriz,
                    onDismiss = { showMoreDialog = false },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeoOptionRowCard(
                            title = "Copy as SRT Subtitles",
                            subtitle = "Copy timestamped cues to clipboard",
                            icon = Icons.Rounded.ContentCopy,
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("${project.title}.srt", TranscriptExporter.buildSrt(updatedProject)))
                                Toast.makeText(context, "Copied SRT subtitles", Toast.LENGTH_SHORT).show()
                                showMoreDialog = false
                            },
                        )
                        NeoOptionRowCard(
                            title = "Share as PDF Document",
                            subtitle = "Send formatted multi-page PDF",
                            icon = Icons.Rounded.Description,
                            onClick = {
                                showMoreDialog = false
                                scope.launch { TranscriptExporter.shareFile(context, updatedProject, ExportFormat.PDF) }
                            },
                        )
                        NeoOptionRowCard(
                            title = "Share as SRT File",
                            subtitle = "Send subtitle file for video editors",
                            icon = Icons.Rounded.Subtitles,
                            onClick = {
                                showMoreDialog = false
                                scope.launch { TranscriptExporter.shareFile(context, updatedProject, ExportFormat.SRT) }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = NeoTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) colors.primary else colors.surface)
            .border(BorderStroke(1.2.dp, if (active) colors.primary else colors.borderSubtle), RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (active) Color.White else colors.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ResultActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NeoTheme.colors
    NeoFlatCard(
        modifier = modifier.height(62.dp),
        containerColor = colors.surface,
        borderColor = colors.borderSubtle,
        cornerRadius = 11.dp,
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                color = colors.textPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
