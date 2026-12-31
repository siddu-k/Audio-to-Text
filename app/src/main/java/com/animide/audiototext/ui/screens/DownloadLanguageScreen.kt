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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animide.audiototext.AudioToTextApp
import com.animide.audiototext.asr.LanguageCategory
import com.animide.audiototext.asr.LanguageItem
import com.animide.audiototext.asr.TinyAsrCatalog
import com.animide.audiototext.export.formatFileSize
import com.animide.audiototext.ui.components.NeoBackgroundCanvas
import com.animide.audiototext.ui.components.NeoButton
import com.animide.audiototext.ui.components.NeoDialog
import com.animide.audiototext.ui.components.NeoFlatCard
import com.animide.audiototext.ui.components.NeoSubTopBar
import com.animide.audiototext.ui.theme.NeoTheme

@Composable
fun DownloadLanguageScreen(
    app: AudioToTextApp,
    onBack: () -> Unit,
    onHome: () -> Unit,
) {
    val colors = NeoTheme.colors
    val modelState by app.modelManager.state.collectAsState()

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(LanguageCategory.ALL) }
    var deleteConfirmLang by remember { mutableStateOf<LanguageItem?>(null) }

    val filteredLanguages = remember(query, selectedCategory) {
        TinyAsrCatalog.languages.filter { item ->
            val catOk = selectedCategory == LanguageCategory.ALL || item.category == selectedCategory
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.nativeName.lowercase().contains(q) ||
                item.code.lowercase().contains(q)
            catOk && qOk
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NeoBackgroundCanvas()

        Column(modifier = Modifier.fillMaxSize()) {
            NeoSubTopBar(
                title = "Download Language",
                onBack = onBack,
                onHome = onHome,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                // Search Bar matching Showcase Panel 4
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
                            contentDescription = "Search",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search languages...",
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
                                contentDescription = "Clear search",
                                tint = colors.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { query = "" },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Category Chips Row matching Showcase Panel 4 (All, Indian, European, Asian, Global)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LanguageCategory.entries.forEach { cat ->
                        val active = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.primary else colors.surface)
                                .border(
                                    BorderStroke(1.3.dp, if (active) colors.primary else colors.borderSubtle),
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = cat.label,
                                color = if (active) Color.White else colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Storage summary bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val installedCount = app.modelManager.installedLanguages().size
                    Text(
                        text = "$installedCount of ${TinyAsrCatalog.languages.size} languages ready offline",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Storage: ${formatFileSize(modelState.totalStorageBytes)}",
                        color = colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(8.dp))
            }

            if (filteredLanguages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No matching languages found for \"$query\".",
                        color = colors.textSecondary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredLanguages, key = { it.code }) { lang ->
                        val pack = TinyAsrCatalog.packById[lang.packId]!!
                        val isInstalled = lang.code in modelState.installedLangCodes && modelState.hasVad
                        val isPackAlreadyCached = lang.packId in modelState.cachedPackIds && modelState.hasVad
                        val dlProgress = modelState.downloadingProgressByLang[lang.code]
                        val dlError = modelState.downloadErrorsByLang[lang.code]

                        LanguageModelRow(
                            item = lang,
                            subtitleLabel = if (isPackAlreadyCached && !isInstalled) "0 MB • Ready to enable" else pack.downloadSizeMbLabel,
                            isInstalled = isInstalled,
                            downloadProgress = dlProgress,
                            errorText = dlError,
                            onDownload = { app.modelManager.startDownloadLanguage(lang.code) },
                            onCancel = { app.modelManager.cancelDownloadLanguage(lang.code) },
                            onRequestDelete = { deleteConfirmLang = lang },
                        )
                    }
                }
            }
        }
    }

    deleteConfirmLang?.let { lang ->
        NeoDialog(
            title = "Remove ${lang.name}?",
            icon = Icons.Rounded.DeleteOutline,
            iconBg = colors.destructiveBg,
            iconTint = colors.destructive,
            onDismiss = { deleteConfirmLang = null },
        ) {
            Text(
                text = "Remove offline support for ${lang.name}? You can re-download it anytime.",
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
                    onClick = { deleteConfirmLang = null },
                    modifier = Modifier.weight(1f),
                )
                NeoButton(
                    text = "Delete",
                    isDestructive = true,
                    onClick = {
                        app.modelManager.deleteLanguage(lang.code)
                        deleteConfirmLang = null
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LanguageModelRow(
    item: LanguageItem,
    subtitleLabel: String,
    isInstalled: Boolean,
    downloadProgress: Float?,
    errorText: String?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val colors = NeoTheme.colors

    NeoFlatCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = colors.surface,
        borderColor = if (isInstalled) colors.successBorder else colors.borderSubtle,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Flag pill badge matching showcase
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 32.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(colors.surfaceMuted)
                        .border(BorderStroke(1.dp, colors.borderSubtle), RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = item.flagEmoji, fontSize = 20.sp)
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        color = colors.textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitleLabel,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(8.dp))

                when {
                    downloadProgress != null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.lavenderBg)
                                .clickable(onClick = onCancel)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = colors.primary,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${(downloadProgress * 100).toInt()}%",
                                color = colors.primaryDark,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancel download",
                                tint = colors.primaryDark,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    isInstalled -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.successBg)
                                    .border(BorderStroke(1.dp, colors.successBorder), RoundedCornerShape(9.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.successText,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Installed",
                                    color = colors.successText,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onRequestDelete),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete model",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }

                    else -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.surface)
                                .border(BorderStroke(1.3.dp, colors.primary.copy(alpha = 0.45f)), RoundedCornerShape(9.dp))
                                .clickable(onClick = onDownload)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(colors.lavenderBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Download",
                                color = colors.primary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }

            if (downloadProgress != null) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    color = colors.primary,
                    trackColor = colors.lavenderBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
            }

            if (errorText != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Download failed: $errorText",
                    color = colors.destructive,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
