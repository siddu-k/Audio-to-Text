package com.animide.audiototext.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.animide.audiototext.asr.LanguageItem
import com.animide.audiototext.ui.theme.NeoTheme

/**
 * Unified Neo-Brutalist modal dialog replacing default Material3 AlertDialog everywhere.
 */
@Composable
fun NeoDialog(
    title: String,
    onDismiss: () -> Unit,
    icon: ImageVector? = null,
    iconBg: Color = NeoTheme.colors.lavenderBg,
    iconTint: Color = NeoTheme.colors.primary,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NeoTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            NeoCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = colors.surface,
                borderColor = colors.border,
                shadowColor = colors.shadow,
                cornerRadius = 18.dp,
                borderWidth = 2.dp,
                shadowOffset = 5.dp,
                contentPadding = PaddingValues(20.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (icon != null) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(iconBg)
                                    .border(BorderStroke(1.5.dp, colors.border), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                        }
                        Text(
                            text = title,
                            color = colors.textPrimary,
                            fontSize = 18.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(BorderStroke(1.4.dp, colors.borderSubtle), RoundedCornerShape(8.dp))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    content()
                }
            }
        }
    }
}

/**
 * Neo-Brutalist popup dropdown menu replacing default Material3 DropdownMenu (for 3-dot menus, etc.).
 */
@Composable
fun NeoPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    offset: DpOffset = DpOffset(0.dp, 6.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NeoTheme.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        shape = RoundedCornerShape(12.dp),
        containerColor = colors.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(2.dp, colors.border),
        content = content,
    )
}

@Composable
fun NeoPopupMenuItem(
    text: String,
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
    isSelected: Boolean = false,
    showDividerAfter: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = NeoTheme.colors
    val fg = when {
        isDestructive -> colors.destructive
        isSelected -> colors.primary
        else -> colors.textPrimary
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isSelected) colors.lavenderBg.copy(alpha = 0.55f) else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = text,
                color = fg,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (isSelected) {
                Spacer(Modifier.width(12.dp))
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        if (showDividerAfter) {
            HorizontalDivider(thickness = 1.2.dp, color = colors.borderSubtle)
        }
    }
}

/**
 * Neo-Brutalist single-line text input replacing Material OutlinedTextField in Rename dialogs.
 */
@Composable
fun NeoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = NeoTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val shadowOffset: Dp = 2.5.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(colors.shadow)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfaceMuted)
                .border(BorderStroke(1.8.dp, colors.border), shape)
                .padding(horizontal = 14.dp, vertical = 13.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = colors.textSecondary,
                    fontSize = 15.sp,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Neo-Brutalist clickable option card for Export / Format / More action dialogs.
 */
@Composable
fun NeoOptionRowCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = NeoTheme.colors
    NeoCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (selected) colors.lavenderBg else colors.surface,
        borderColor = if (selected) colors.primary else colors.border,
        shadowOffset = 2.5.dp,
        cornerRadius = 12.dp,
        borderWidth = 1.6.dp,
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.primary else colors.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(11.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = if (selected) colors.primary else colors.textPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Neo-Brutalist scrollable Language Picker Dialog (used in Import Audio, Import Video, Live Recording, Settings).
 */
@Composable
fun NeoLanguagePickerDialog(
    title: String = "Select Language",
    languages: List<LanguageItem>,
    selectedCode: String,
    showDownloadMore: Boolean = true,
    onSelect: (LanguageItem) -> Unit,
    onDownloadMore: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = NeoTheme.colors
    NeoDialog(
        title = title,
        onDismiss = onDismiss,
    ) {
        if (languages.isEmpty()) {
            Text(
                text = "No offline language models are installed yet. Download at least one language pack to transcribe.",
                color = colors.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(16.dp))
            if (onDownloadMore != null) {
                NeoButton(
                    text = "Download Language",
                    leadingIcon = Icons.Rounded.Add,
                    isPrimary = true,
                    onClick = {
                        onDismiss()
                        onDownloadMore()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(languages, key = { it.code }) { lang ->
                    val isSelected = lang.code == selectedCode
                    NeoCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (isSelected) colors.lavenderBg else colors.surface,
                        borderColor = if (isSelected) colors.primary else colors.border,
                        shadowOffset = 2.dp,
                        cornerRadius = 11.dp,
                        borderWidth = 1.6.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        onClick = {
                            onSelect(lang)
                            onDismiss()
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = lang.flagEmoji, fontSize = 20.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lang.name,
                                    color = colors.textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = lang.nativeName,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(colors.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showDownloadMore && onDownloadMore != null) {
                Spacer(Modifier.height(14.dp))
                NeoButton(
                    text = "Download More Languages",
                    leadingIcon = Icons.Rounded.Add,
                    isPrimary = false,
                    onClick = {
                        onDismiss()
                        onDownloadMore()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
