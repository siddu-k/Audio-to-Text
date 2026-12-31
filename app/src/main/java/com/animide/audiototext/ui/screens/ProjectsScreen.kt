package com.animide.audiototext.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animide.audiototext.AudioToTextApp
import com.animide.audiototext.data.TranscriptionProject
import com.animide.audiototext.ui.components.NeoAdMobBannerCard
import com.animide.audiototext.ui.components.NeoBackgroundCanvas
import com.animide.audiototext.ui.components.NeoButton
import com.animide.audiototext.ui.components.NeoDialog
import com.animide.audiototext.ui.components.NeoFlatCard
import com.animide.audiototext.ui.components.NeoTextField
import com.animide.audiototext.ui.theme.NeoTheme

private enum class ProjectSort(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    NAME("A–Z"),
    DURATION("Longest"),
}

@Composable
fun ProjectsScreen(
    app: AudioToTextApp,
    onGoHome: () -> Unit,
    onStartNow: () -> Unit,
    onOpenProject: (String) -> Unit,
) {
    val colors = NeoTheme.colors
    val projects by app.projectRepository.projects.collectAsState()
    val settings by app.settingsStore.settings.collectAsState()
    val playback by app.playbackController.state.collectAsState()

    var query by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf(ProjectSort.NEWEST) }
    var renameTarget by remember { mutableStateOf<TranscriptionProject?>(null) }
    var renameText by remember { mutableStateOf("") }

    val filtered = remember(projects, query, sortBy) {
        val q = query.trim().lowercase()
        val matching = projects.filter { p ->
            q.isEmpty() ||
                p.title.lowercase().contains(q) ||
                p.transcript.lowercase().contains(q) ||
                p.languageName.lowercase().contains(q)
        }
        when (sortBy) {
            ProjectSort.NEWEST -> matching.sortedByDescending { it.createdAtMs }
            ProjectSort.OLDEST -> matching.sortedBy { it.createdAtMs }
            ProjectSort.NAME -> matching.sortedBy { it.title.lowercase() }
            ProjectSort.DURATION -> matching.sortedByDescending { it.durationMs }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NeoBackgroundCanvas()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            // Top bar matching Showcase Panel 6 & Empty State Panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Projects",
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onGoHome),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = "Home",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            if (projects.isEmpty()) {
                // Exact Neo-Brutalist Empty State matching Showcase Bottom-Right Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier.size(88.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(72.dp),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(colors.background)
                                .border(BorderStroke(2.dp, colors.textPrimary), RoundedCornerShape(17.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "No Projects Yet",
                        color = colors.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Transcribe audio or video\nto see your history here.",
                        color = colors.textSecondary,
                        fontSize = 14.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(24.dp))
                    NeoButton(
                        text = "Start Now",
                        trailingIcon = Icons.Rounded.PlayArrow,
                        onClick = onStartNow,
                        modifier = Modifier.width(210.dp),
                    )
                }
            } else {
                // Search Bar
                NeoFlatCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.surface,
                    borderColor = colors.borderSubtle,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search projects",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search projects...",
                                    color = colors.textSecondary,
                                    fontSize = 14.5.sp,
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = colors.textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                cursorBrush = SolidColor(colors.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (query.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = colors.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { query = "" },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Sort chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProjectSort.entries.forEach { opt ->
                        val active = opt == sortBy
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) colors.primary else colors.surface)
                                .border(
                                    BorderStroke(1.2.dp, if (active) colors.primary else colors.borderSubtle),
                                    RoundedCornerShape(9.dp),
                                )
                                .clickable { sortBy = opt }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = opt.label,
                                color = if (active) Color.White else colors.textPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No projects match \"$query\".",
                            color = colors.textSecondary,
                            fontSize = 14.5.sp,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp),
                    ) {
                        items(filtered, key = { it.id }) { project ->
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
                                    renameText = project.title
                                },
                            )
                        }
                    }
                }
            }

            // Small Banner AdMob Card at bottom (replacing Go Pro banner)
            NeoAdMobBannerCard(
                isProUnlocked = settings.isProUnlocked,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
    }

    renameTarget?.let { target ->
        NeoDialog(
            title = "Rename Project",
            icon = Icons.Rounded.Edit,
            onDismiss = { renameTarget = null },
        ) {
            NeoTextField(
                value = renameText,
                onValueChange = { renameText = it },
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
                        app.projectRepository.renameProject(target.id, renameText)
                        renameTarget = null
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
