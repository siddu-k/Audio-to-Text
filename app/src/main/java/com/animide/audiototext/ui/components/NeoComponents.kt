package com.animide.audiototext.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.animide.audiototext.ui.theme.NeoTheme
import kotlin.math.abs

/**
 * Core Neo-Brutalist surface card matching the reference dashboard & showcase:
 * crisp rounded surface + bold 2dp black outline + solid hard offset shadow.
 */
@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = NeoTheme.colors.surface,
    borderColor: Color = NeoTheme.colors.border,
    shadowColor: Color = NeoTheme.colors.shadow,
    cornerRadius: Dp = 14.dp,
    borderWidth: Dp = 1.8.dp,
    shadowOffset: Dp = 3.5.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val activeShift = if (onClick != null && pressed) shadowOffset * 0.55f else 0.dp

    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        // Hard solid offset shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(shadowColor)
        )

        // Foreground surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(x = activeShift, y = activeShift)
                .clip(shape)
                .background(containerColor)
                .border(BorderStroke(borderWidth, borderColor), shape)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Subtle outlined card (used for secondary lists, search bars, and grouped rows inside showcase screens).
 */
@Composable
fun NeoFlatCard(
    modifier: Modifier = Modifier,
    containerColor: Color = NeoTheme.colors.surface,
    borderColor: Color = NeoTheme.colors.borderSubtle,
    cornerRadius: Dp = 12.dp,
    borderWidth: Dp = 1.3.dp,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .border(BorderStroke(borderWidth, borderColor), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Tactile Neo-Brutalist primary purple or secondary white CTA button.
 */
@Composable
fun NeoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPrimary: Boolean = true,
    isDestructive: Boolean = false,
    trailingIcon: ImageVector? = null,
    leadingIcon: ImageVector? = null,
    height: Dp = 50.dp,
) {
    val colors = NeoTheme.colors
    val bg = when {
        !enabled && (isPrimary || isDestructive) -> colors.primary.copy(alpha = 0.45f)
        isDestructive -> colors.destructive
        isPrimary -> colors.primary
        else -> colors.surface
    }
    val fg = when {
        isDestructive -> Color.White
        isPrimary -> colors.primaryOn
        !enabled -> colors.textSecondary
        else -> colors.textPrimary
    }
    val borderColor = if (isPrimary) colors.border else colors.border
    val shape = RoundedCornerShape(12.dp)
    val shadowOffset = if (enabled) 3.dp else 0.dp
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift = if (enabled && pressed) 1.8.dp else 0.dp

    Box(
        modifier = modifier
            .height(height + shadowOffset)
            .padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        if (enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .clip(shape)
                    .background(colors.shadow)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .offset(x = shift, y = shift)
                .clip(shape)
                .background(bg)
                .border(BorderStroke(1.8.dp, borderColor), shape)
                .then(
                    if (enabled) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = fg,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

/**
 * Square Neo-Brutalist icon button matching the top-right Settings & Pro buttons on Home.
 */
@Composable
fun NeoIconSquareButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = NeoTheme.colors.surface,
    iconTint: Color = NeoTheme.colors.textPrimary,
    size: Dp = 44.dp,
) {
    val colors = NeoTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val shadowOffset = 3.dp
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift = if (pressed) 1.6.dp else 0.dp

    Box(
        modifier = modifier
            .size(size + shadowOffset)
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
                .fillMaxSize()
                .offset(x = shift, y = shift)
                .clip(shape)
                .background(containerColor)
                .border(BorderStroke(1.8.dp, colors.border), shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Consistent top navigation bar for sub-screens matching the showcase:
 * [←]   Title   [Home]
 */
@Composable
fun NeoSubTopBar(
    title: String,
    onBack: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NeoTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = colors.textPrimary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onHome),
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
}

/**
 * Purple document-with-music-note badge matching Home Recent, Import Audio, Results, and Projects cards.
 */
@Composable
fun AudioFileDocBadge(
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
) {
    val colors = NeoTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

/**
 * Brand waveform mark shown at the top-left of the Home screen.
 */
@Composable
fun BrandWaveformLogo(
    modifier: Modifier = Modifier,
    tint: Color = NeoTheme.colors.textPrimary,
) {
    Canvas(modifier = modifier.size(width = 40.dp, height = 36.dp)) {
        val heights = listOf(0.32f, 0.62f, 0.96f, 0.72f, 0.42f)
        val barWidth = size.width / (heights.size * 1.85f)
        val gap = (size.width - barWidth * heights.size) / (heights.size - 1)
        heights.forEachIndexed { idx, frac ->
            val h = size.height * frac
            val top = (size.height - h) / 2f
            val x = idx * (barWidth + gap)
            drawRoundRect(
                color = tint,
                topLeft = Offset(x, top),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

/**
 * Custom Neo-Brutalist Hero Illustration matching the reference dashboard:
 * Diagonal purple & black accent stripes + white document with folded corner,
 * grey lines, bold black [T] badge, and overlapping lavender waveform card with offset shadow.
 */
@Composable
fun HomeHeroIllustration(
    modifier: Modifier = Modifier,
) {
    val colors = NeoTheme.colors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Diagonal purple accent ribbon behind card
        val stripePath = Path().apply {
            moveTo(w * 0.12f, h * 0.98f)
            lineTo(w * 0.96f, h * 0.06f)
            lineTo(w * 1.08f, h * 0.28f)
            lineTo(w * 0.34f, h * 1.05f)
            close()
        }
        drawPath(stripePath, color = colors.lavenderStripe.copy(alpha = 0.78f))

        // Bold dark diagonal accent slash underneath
        val darkSlash = Path().apply {
            moveTo(w * 0.56f, h * 0.88f)
            lineTo(w * 1.05f, h * 0.40f)
            lineTo(w * 1.05f, h * 0.52f)
            lineTo(w * 0.66f, h * 0.94f)
            close()
        }
        drawPath(darkSlash, color = colors.border)

        // Document coordinates
        val docLeft = w * 0.14f
        val docTop = h * 0.08f
        val docW = w * 0.56f
        val docH = h * 0.68f
        val fold = docW * 0.24f
        val shadowShift = w * 0.032f

        fun buildDocPath(dx: Float, dy: Float): Path = Path().apply {
            val l = docLeft + dx
            val t = docTop + dy
            moveTo(l, t + 10f)
            lineTo(l + docW - fold, t + 10f)
            lineTo(l + docW, t + 10f + fold)
            lineTo(l + docW, t + docH)
            lineTo(l, t + docH - 6f)
            close()
        }

        // Document hard black shadow
        drawPath(buildDocPath(shadowShift, shadowShift * 1.2f), color = colors.shadow)
        // Document white fill + thick black border
        val docPath = buildDocPath(0f, 0f)
        drawPath(docPath, color = colors.surface)
        drawPath(docPath, color = colors.border, style = Stroke(width = 5.5f, cap = StrokeCap.Round))

        // Folded corner triangle
        val foldPath = Path().apply {
            moveTo(docLeft + docW - fold, docTop + 10f)
            lineTo(docLeft + docW - fold, docTop + 10f + fold)
            lineTo(docLeft + docW, docTop + 10f + fold)
            close()
        }
        drawPath(foldPath, color = colors.border)

        // Placeholder text lines inside document
        val lineColor = colors.textSecondary.copy(alpha = 0.45f)
        drawRoundRect(
            color = lineColor,
            topLeft = Offset(docLeft + docW * 0.15f, docTop + docH * 0.22f),
            size = Size(docW * 0.45f, h * 0.035f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = lineColor,
            topLeft = Offset(docLeft + docW * 0.15f, docTop + docH * 0.33f),
            size = Size(docW * 0.58f, h * 0.035f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = lineColor,
            topLeft = Offset(docLeft + docW * 0.15f, docTop + docH * 0.44f),
            size = Size(docW * 0.68f, h * 0.035f),
            cornerRadius = CornerRadius(6f, 6f),
        )

        // Bold black [T] square badge inside document
        val tSize = docW * 0.32f
        val tLeft = docLeft + docW * 0.15f
        val tTop = docTop + docH * 0.57f
        drawRoundRect(
            color = colors.border,
            topLeft = Offset(tLeft, tTop),
            size = Size(tSize, tSize),
            cornerRadius = CornerRadius(8f, 8f),
        )
        // White "T" glyph
        val strokeT = tSize * 0.16f
        drawRect(
            color = colors.surface,
            topLeft = Offset(tLeft + tSize * 0.22f, tTop + tSize * 0.22f),
            size = Size(tSize * 0.56f, strokeT),
        )
        drawRect(
            color = colors.surface,
            topLeft = Offset(tLeft + (tSize - strokeT) / 2f, tTop + tSize * 0.22f),
            size = Size(strokeT, tSize * 0.58f),
        )

        // Overlapping lavender waveform card at bottom-right
        val waveW = w * 0.50f
        val waveH = h * 0.35f
        val waveLeft = w * 0.44f
        val waveTop = h * 0.54f
        val waveCorner = CornerRadius(14f, 14f)

        // Hard offset shadow for waveform card
        drawRoundRect(
            color = colors.shadow,
            topLeft = Offset(waveLeft + shadowShift, waveTop + shadowShift * 1.15f),
            size = Size(waveW, waveH),
            cornerRadius = waveCorner,
        )
        // Lavender fill + crisp border
        drawRoundRect(
            color = colors.lavenderBg,
            topLeft = Offset(waveLeft, waveTop),
            size = Size(waveW, waveH),
            cornerRadius = waveCorner,
        )
        drawRoundRect(
            color = colors.primary.copy(alpha = 0.7f),
            topLeft = Offset(waveLeft, waveTop),
            size = Size(waveW, waveH),
            cornerRadius = waveCorner,
            style = Stroke(width = 4f),
        )

        // Crisp indigo waveform bars inside lavender badge
        val bars = listOf(0.28f, 0.55f, 0.38f, 0.78f, 0.92f, 0.60f, 0.80f, 0.44f, 0.26f)
        val innerPad = waveW * 0.12f
        val usableW = waveW - innerPad * 2f
        val barW = usableW / (bars.size * 1.75f)
        val barGap = (usableW - barW * bars.size) / (bars.size - 1)
        bars.forEachIndexed { idx, frac ->
            val bh = waveH * 0.64f * frac
            val bx = waveLeft + innerPad + idx * (barW + barGap)
            val by = waveTop + (waveH - bh) / 2f
            drawRoundRect(
                color = colors.primary,
                topLeft = Offset(bx, by),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }

        // Two small Neo-Brutalist accent spark lines at top-right
        drawLine(
            color = colors.border,
            start = Offset(w * 0.82f, h * 0.22f),
            end = Offset(w * 0.86f, h * 0.14f),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = colors.border,
            start = Offset(w * 0.88f, h * 0.27f),
            end = Offset(w * 0.94f, h * 0.22f),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Real waveform visualizer displaying normalized PCM amplitudes (0f..1f).
 * Uses vibrant purple center bars fading softly to lavender edges, matching the UI showcase.
 */
@Composable
fun RealWaveformView(
    amplitudes: List<Float>,
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    onSeek: ((Float) -> Unit)? = null,
) {
    val colors = NeoTheme.colors
    val bars = if (amplitudes.isEmpty()) List(42) { 0.08f } else amplitudes

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onSeek != null) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeek(frac)
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val count = bars.size.coerceAtLeast(1)
        val totalW = size.width
        val totalH = size.height
        val barWidth = (totalW / (count * 1.75f)).coerceIn(2.5.dp.toPx(), 6.dp.toPx())
        val gap = if (count > 1) (totalW - barWidth * count) / (count - 1) else 0f
        val playedIndex = (progress.coerceIn(0f, 1f) * count).toInt()

        bars.forEachIndexed { index, rawAmp ->
            val amp = rawAmp.coerceIn(0.08f, 1f)
            val barH = (totalH * 0.88f * amp).coerceAtLeast(6.dp.toPx())
            val x = index * (barWidth + gap)
            val y = (totalH - barH) / 2f

            // Center bars are vibrant indigo, outer edges blend smoothly into lavender
            val distFromCenter = abs((index.toFloat() / count) - 0.5f) * 2f
            val baseColor = Color(
                red = colors.primary.red + (colors.lavenderStripe.red - colors.primary.red) * distFromCenter * 0.7f,
                green = colors.primary.green + (colors.lavenderStripe.green - colors.primary.green) * distFromCenter * 0.7f,
                blue = colors.primary.blue + (colors.lavenderStripe.blue - colors.primary.blue) * distFromCenter * 0.7f,
                alpha = 1f,
            )
            val barColor = if (progress > 0f && index <= playedIndex) colors.primaryDark else baseColor

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

/**
 * 3-Tab Bottom Navigation Bar (Home, Projects, Settings — Tools section removed as requested).
 * Styled with exact lavender active block, vertical dividers, and bold typography.
 */
enum class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("home", "Home", Icons.Rounded.Home),
    PROJECTS("projects", "Projects", Icons.Rounded.Folder),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings),
}

@Composable
fun NeoBottomNavBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NeoTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.5.dp, color = colors.borderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEachIndexed { index, tab ->
                val active = tab == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) colors.lavenderBg else Color.Transparent)
                        .clickable { onSelectTab(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (active) colors.primary else colors.textPrimary,
                            modifier = Modifier.size(23.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = if (active) colors.primary else colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        )
                    }
                }
                if (index < MainTab.entries.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(colors.borderSubtle)
                    )
                }
            }
        }
    }
}

/**
 * Transcription Complete confirmation dialog matching the showcase screen exactly.
 */
@Composable
fun TranscriptionCompleteDialog(
    onViewResult: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = NeoTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            NeoCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                shadowOffset = 5.dp,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 26.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Success",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Transcription Complete!",
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Your text has been saved\nin Projects.",
                        color = colors.textSecondary,
                        fontSize = 14.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(22.dp))
                    NeoButton(
                        text = "View Result",
                        onClick = onViewResult,
                        isPrimary = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    NeoButton(
                        text = "OK",
                        onClick = onDismiss,
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * Clean circular Play/Pause button with crisp border and no drop shadow.
 */
@Composable
fun NeoPlayPauseButton(
    isPlaying: Boolean,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NeoTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val bg = when {
        !enabled -> colors.borderSubtle
        isPlaying -> colors.primary
        else -> colors.textPrimary
    }
    val iconTint = if (isPlaying) Color.White else colors.surface

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(BorderStroke(1.6.dp, colors.border), CircleShape)
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = iconTint,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

/**
 * Smooth, jitter-free Neo-Brutalist audio scrubber slider.
 * Tracks finger position locally during drag so MediaPlayer ticks never fight user input,
 * and commits seek cleanly on tap or drag release.
 */
@Composable
fun NeoAudioSlider(
    value: Float,
    enabled: Boolean = true,
    onScrubPreview: (Float) -> Unit = {},
    onSeekCommitted: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NeoTheme.colors
    var isDragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(value.coerceIn(0f, 1f)) }
    val displayValue = (if (isDragging) dragValue else value).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                dragValue = frac
                                onScrubPreview(frac)
                                onSeekCommitted(frac)
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isDragging = true
                                    val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                    dragValue = frac
                                    onScrubPreview(frac)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                    dragValue = frac
                                    onScrubPreview(frac)
                                },
                                onDragEnd = {
                                    isDragging = false
                                    onSeekCommitted(dragValue)
                                },
                                onDragCancel = {
                                    isDragging = false
                                },
                            )
                        }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        ) {
            val thumbRadius = if (isDragging) 10.dp.toPx() else 8.5.dp.toPx()
            val trackHeight = 9.dp.toPx()
            val trackStart = thumbRadius
            val trackEnd = (size.width - thumbRadius).coerceAtLeast(trackStart + 1f)
            val trackWidth = trackEnd - trackStart
            val centerY = size.height / 2f
            val trackTop = centerY - trackHeight / 2f
            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            // Inactive track background
            drawRoundRect(
                color = colors.surfaceMuted,
                topLeft = Offset(trackStart, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = corner,
            )

            // Active played track fill
            val activeW = (trackWidth * displayValue).coerceIn(0f, trackWidth)
            if (activeW > 0f) {
                drawRoundRect(
                    color = if (enabled) colors.primary else colors.borderSubtle,
                    topLeft = Offset(trackStart, trackTop),
                    size = Size(activeW, trackHeight),
                    cornerRadius = corner,
                )
            }

            // Crisp Neo-Brutalist black border around full track
            drawRoundRect(
                color = if (enabled) colors.border else colors.borderSubtle,
                topLeft = Offset(trackStart, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = corner,
                style = Stroke(width = 1.6.dp.toPx()),
            )

            // Tactile Neo-Brutalist circular thumb with subtle hard shadow
            val thumbX = trackStart + activeW
            if (enabled) {
                drawCircle(
                    color = colors.shadow,
                    radius = thumbRadius,
                    center = Offset(thumbX + 1.5.dp.toPx(), centerY + 1.5.dp.toPx()),
                )
            }
            drawCircle(
                color = colors.surface,
                radius = thumbRadius,
                center = Offset(thumbX, centerY),
            )
            drawCircle(
                color = if (enabled) colors.border else colors.borderSubtle,
                radius = thumbRadius,
                center = Offset(thumbX, centerY),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = if (enabled) colors.primary else colors.borderSubtle,
                radius = thumbRadius * 0.42f,
                center = Offset(thumbX, centerY),
            )
        }
    }
}

/**
 * Shared light diagonal subtle background canvas matching Neo-Brutalist Audio-to-Text Dashboard.png
 */
@Composable
fun NeoBackgroundCanvas(
    modifier: Modifier = Modifier,
) {
    val colors = NeoTheme.colors
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = colors.background)
        val facet = Path().apply {
            moveTo(size.width * 0.35f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * 0.42f)
            lineTo(0f, size.height * 0.72f)
            lineTo(0f, size.height * 0.42f)
            close()
        }
        drawPath(
            path = facet,
            brush = Brush.linearGradient(
                colors = listOf(colors.backgroundFacet.copy(alpha = 0.7f), colors.background),
                start = Offset(size.width, 0f),
                end = Offset(0f, size.height * 0.65f),
            ),
        )
    }
}
