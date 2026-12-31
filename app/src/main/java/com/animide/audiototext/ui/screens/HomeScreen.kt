package com.animide.audiototext.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.animide.audiototext.AudioToTextApp
import com.animide.audiototext.data.TranscriptionProject
import com.animide.audiototext.export.formatDurationShort
import com.animide.audiototext.export.formatRelativeDate
import com.animide.audiototext.ui.components.AudioFileDocBadge
import com.animide.audiototext.ui.components.BrandWaveformLogo
import com.animide.audiototext.ui.components.HomeHeroIllustration
import com.animide.audiototext.ui.components.NeoAdMobBannerCard
import com.animide.audiototext.ui.components.NeoBackgroundCanvas
import com.animide.audiototext.ui.components.NeoButton
import com.animide.audiototext.ui.components.NeoCard
import com.animide.audiototext.ui.components.NeoDialog
import com.animide.audiototext.ui.components.NeoIconSquareButton
import com.animide.audiototext.ui.components.NeoPopupMenu
import com.animide.audiototext.ui.components.NeoPopupMenuItem
import com.animide.audiototext.ui.components.NeoTextField
import com.animide.audiototext.ui.theme.NeoTheme

@Composable
fun HomeScreen(
    app: AudioToTextApp,
    onImportAudio: () -> Unit,
    onImportVideo: () -> Unit,
    onRecordAudio: () -> Unit,
    onDownloadLanguage: () -> Unit,
    onSeeAllProjects: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProject: (String) -> Unit,
) {
    val colors = NeoTheme.colors
    val projects by app.projectRepository.projects.collectAsState()
    val settings by app.settingsStore.settings.collectAsState()
    val playback by app.playbackController.state.collectAsState()
    val modelState by app.modelManager.state.collectAsState()

    var showProDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<TranscriptionProject?>(null) }
    var renameInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        NeoBackgroundCanvas()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))

            // Top App Header: Brand logo + Title on left, Pro crown icon beside Settings gear icon on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandWaveformLogo(tint = colors.textPrimary)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Audio to Text",
                        color = colors.textPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                    )
                    Text(
                        text = "Offline AI • 75+ Languages",
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                // Pro Crown Icon moved right beside Settings
                NeoIconSquareButton(
                    icon = Icons.Rounded.WorkspacePremium,
                    contentDescription = "Pro Features",
                    onClick = { showProDialog = true },
                    containerColor = colors.lavenderBg,
                    iconTint = colors.primary,
                    size = 42.dp,
                )
                Spacer(Modifier.width(8.dp))
                NeoIconSquareButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    onClick = onOpenSettings,
                    containerColor = colors.surface,
                    iconTint = colors.textPrimary,
                    size = 42.dp,
                )
            }

            Spacer(Modifier.height(16.dp))

            // Hero Section matching Neo-Brutalist Audio-to-Text Dashboard.png
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1.08f),
                ) {
                    Text(
                        text = "Turn Speech\ninto Text",
                        color = colors.textPrimary,
                        fontSize = 33.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 36.sp,
                        letterSpacing = (-0.9).sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(4.5.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.primary)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Transcribe meetings, notes,\nand videos — 100% offline.",
                        color = colors.textPrimary.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 19.sp,
                    )
                }

                Spacer(Modifier.width(6.dp))

                HomeHeroIllustration(
                    modifier = Modifier
                        .weight(0.92f)
                        .height(174.dp),
                )
            }

            Spacer(Modifier.height(14.dp))

            // 2x2 Action Feature Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HomeFeatureCard(
                    icon = Icons.Rounded.Headphones,
                    title = "Import Audio",
                    subtitle = "MP3, WAV, M4A etc.",
                    onClick = onImportAudio,
                    modifier = Modifier.weight(1f),
                )
                HomeFeatureCard(
                    icon = Icons.Rounded.PlayArrow,
                    title = "Import Video",
                    subtitle = "MP4, MOV, MKV etc.",
                    onClick = onImportVideo,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))

            val installedLangCount = app.modelManager.installedLanguages().size
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HomeFeatureCard(
                    icon = Icons.Rounded.Mic,
                    title = "Record Audio",
                    subtitle = "Live Recording",
                    onClick = onRecordAudio,
                    modifier = Modifier.weight(1f),
                )
                HomeFeatureCard(
                    icon = Icons.Rounded.Language,
                    title = "Download\nLanguage",
                    subtitle = if (installedLangCount > 0) "$installedLangCount Installed • 75+" else "75+ Languages",
                    showDownloadBadge = true,
                    onClick = onDownloadLanguage,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(22.dp))

            // Recent Transcriptions Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Recent Transcriptions",
                    color = colors.textPrimary,
                    fontSize = 18.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSeeAllProjects)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "See All",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "See All",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Recent items or realistic empty state (never mock transcripts)
            val recent = projects.take(2)
            if (recent.isEmpty()) {
                NeoCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
                    onClick = onImportAudio,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AudioFileDocBadge(size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No transcriptions yet",
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (modelState.installedLangCodes.isEmpty()) {
                                    "Download a language model, then import or record audio."
                                } else {
                                    "Tap Import Audio, Video, or Record to start."
                                },
                                color = colors.textSecondary,
                                fontSize = 12.5.sp,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textPrimary,
                        )
                    }
                }
            } else {
                recent.forEachIndexed { idx, project ->
                    RecentTranscriptionRowCard(
                        project = project,
                        isPlaying = playback.activeSourceId == project.audioFilePath && playback.isPlaying,
                        onOpen = { onOpenProject(project.id) },
                        onPlayToggle = {
                            if (project.audioFilePath.isNotBlank()) {
                                app.playbackController.togglePlayFile(project.audioFilePath)
                            }
                        },
                        onDelete = { app.projectRepository.deleteProject(project.id) },
                        onRename = {
                            renameTarget = project
                            renameInput = project.title
                        },
                    )
                    if (idx < recent.lastIndex) {
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Small Banner AdMob Ad placed in the "Unlock Pro Features" slot
            NeoAdMobBannerCard(
                isProUnlocked = settings.isProUnlocked,
            )

            Spacer(Modifier.height(18.dp))
        }
    }

    if (showProDialog) {
        ProFeaturesDialog(
            onDismiss = { showProDialog = false },
        )
    }

    renameTarget?.let { target ->
        NeoDialog(
            title = "Rename Transcription",
            icon = Icons.Rounded.Edit,
            onDismiss = { renameTarget = null },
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
                    onClick = { renameTarget = null },
                    modifier = Modifier.weight(1f),
                )
                NeoButton(
                    text = "Save",
                    isPrimary = true,
                    onClick = {
                        app.projectRepository.renameProject(target.id, renameInput)
                        renameTarget = null
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HomeFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDownloadBadge: Boolean = false,
) {
    val colors = NeoTheme.colors
    NeoCard(
        modifier = modifier,
        cornerRadius = 14.dp,
        shadowOffset = 3.5.dp,
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 13.dp),
        onClick = onClick,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(30.dp),
                )
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 16.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            if (showDownloadBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RecentTranscriptionRowCard(
    project: TranscriptionProject,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onPlayToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onRename: (() -> Unit)? = null,
) {
    val colors = NeoTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    NeoCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        shadowOffset = 3.5.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AudioFileDocBadge(size = 40.dp)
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
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${project.languageName} • ${formatDurationShort(project.durationMs)} • ${formatRelativeDate(project.createdAtMs)}",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(colors.borderSubtle)
            )
            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.textPrimary)
                    .clickable(onClick = onPlayToggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = colors.surface,
                    modifier = Modifier.size(19.dp),
                )
            }

            Spacer(Modifier.width(6.dp))

            Box {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Options",
                    tint = colors.textPrimary,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { menuExpanded = true }
                        .padding(3.dp),
                )
                NeoPopupMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    NeoPopupMenuItem(
                        text = "Open Transcript",
                        icon = Icons.Rounded.Description,
                        showDividerAfter = true,
                        onClick = {
                            menuExpanded = false
                            onOpen()
                        },
                    )
                    if (onRename != null) {
                        NeoPopupMenuItem(
                            text = "Rename",
                            icon = Icons.Rounded.Edit,
                            showDividerAfter = true,
                            onClick = {
                                menuExpanded = false
                                onRename()
                            },
                        )
                    }
                    NeoPopupMenuItem(
                        text = "Delete",
                        icon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun ProFeaturesDialog(
    onDismiss: () -> Unit,
) {
    val colors = NeoTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NeoCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            shadowOffset = 5.dp,
            contentPadding = PaddingValues(22.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(colors.lavenderBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Audio to Text Pro",
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "All core offline transcription, 75+ TinyASR languages, video extraction, and TXT/SRT/PDF exports are already unlocked for free.\n\nAd-free Pro upgrade via Google Play Billing will be available in an upcoming release.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(18.dp))
                NeoButton(
                    text = "Got It",
                    onClick = onDismiss,
                    isPrimary = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
