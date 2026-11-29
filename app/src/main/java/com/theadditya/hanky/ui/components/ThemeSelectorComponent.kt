package com.theadditya.hanky.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.ui.theme.*
import kotlin.math.roundToInt

private data class ThemeModeOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Modern 3D Appearance Card: Theme Mode, Text Size, and 6 Live-Preview Themes.
 * Derives all pill colors synchronously from [LocalHankyColors] in the same render pass
 * with clipped segments.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeAndPaletteSelectorCard(
    modifier: Modifier = Modifier
) {
    val prefs = HankyApplication.instance.preferencesManager
    val haptic = LocalHapticFeedback.current
    val activeColors = LocalHankyColors.current

    val currentThemeMode by prefs.themeModeState.collectAsState()
    val currentColorTheme by prefs.colorThemeState.collectAsState()
    val currentFontScale by prefs.fontScaleState.collectAsState()
    val currentDisplayScale by prefs.displayScaleState.collectAsState()
    val controlShadowTint = remember(activeColors) { resolve3DShadowColor(activeColors) }
    val topSheenPath = remember { Path() }
    val backWavePath = remember { Path() }
    val frontWavePath = remember { Path() }
    val crestCurvePath = remember { Path() }

    HankyCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = activeColors.surface,
        cornerRadius = 16.dp
    ) {
        CompositionLocalProvider(LocalRippleConfiguration provides null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        if (w <= 0f || h <= 0f) return@drawBehind

                        // Ambient top-right theme tint wash
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    activeColors.primary.copy(alpha = if (activeColors.isDark) 0.10f else 0.06f),
                                    activeColors.tertiary.copy(alpha = if (activeColors.isDark) 0.08f else 0.045f),
                                    Color.Transparent
                                ),
                                start = Offset(w, 0f),
                                end = Offset(w * 0.15f, h * 0.55f)
                            )
                        )

                        // Frosted top-right sheen ribbon behind header controls
                        topSheenPath.reset()
                        topSheenPath.moveTo(w * 0.52f, 0f)
                        topSheenPath.cubicTo(
                            w * 0.68f, h * 0.10f,
                            w * 0.84f, h * 0.06f,
                            w, h * 0.22f
                        )
                        topSheenPath.lineTo(w, 0f)
                        topSheenPath.close()
                        drawPath(
                            path = topSheenPath,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (activeColors.isDark) 0.055f else 0.30f),
                                    activeColors.primary.copy(alpha = if (activeColors.isDark) 0.11f else 0.07f),
                                    Color.Transparent
                                ),
                                start = Offset(w, 0f),
                                end = Offset(w * 0.52f, h * 0.22f)
                            )
                        )

                        // Subtle precision orbital rings near top-right corner
                        val orbCenter = Offset(w * 0.91f, h * 0.11f)
                        drawCircle(
                            color = activeColors.primary.copy(alpha = if (activeColors.isDark) 0.14f else 0.09f),
                            radius = 34.dp.toPx(),
                            center = orbCenter,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = activeColors.secondary.copy(alpha = if (activeColors.isDark) 0.10f else 0.06f),
                            radius = 52.dp.toPx(),
                            center = orbCenter,
                            style = Stroke(width = 0.85.dp.toPx())
                        )

                        // Sweeping architectural back wave across bottom half
                        backWavePath.reset()
                        backWavePath.moveTo(0f, h * 0.78f)
                        backWavePath.cubicTo(
                            w * 0.32f, h * 0.58f,
                            w * 0.66f, h * 0.88f,
                            w, h * 0.56f
                        )
                        backWavePath.lineTo(w, h)
                        backWavePath.lineTo(0f, h)
                        backWavePath.close()
                        drawPath(
                            path = backWavePath,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    activeColors.tertiary.copy(alpha = if (activeColors.isDark) 0.12f else 0.07f),
                                    activeColors.primary.copy(alpha = if (activeColors.isDark) 0.06f else 0.035f),
                                    Color.Transparent
                                ),
                                start = Offset(w, h * 0.56f),
                                end = Offset(0f, h)
                            )
                        )

                        // Sculpted foreground wave & luminous crest curve
                        frontWavePath.reset()
                        frontWavePath.moveTo(w * 0.24f, h)
                        frontWavePath.cubicTo(
                            w * 0.48f, h * 0.72f,
                            w * 0.76f, h * 0.92f,
                            w, h * 0.70f
                        )
                        frontWavePath.lineTo(w, h)
                        frontWavePath.close()
                        drawPath(
                            path = frontWavePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    activeColors.primary.copy(alpha = if (activeColors.isDark) 0.14f else 0.085f),
                                    activeColors.secondary.copy(alpha = if (activeColors.isDark) 0.07f else 0.04f),
                                    Color.Transparent
                                ),
                                startY = h * 0.70f,
                                endY = h
                            )
                        )

                        crestCurvePath.reset()
                        crestCurvePath.moveTo(w * 0.24f, h)
                        crestCurvePath.cubicTo(
                            w * 0.48f, h * 0.72f,
                            w * 0.76f, h * 0.92f,
                            w, h * 0.70f
                        )
                        drawPath(
                            path = crestCurvePath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    activeColors.primary.copy(alpha = if (activeColors.isDark) 0.20f else 0.13f),
                                    activeColors.secondary.copy(alpha = if (activeColors.isDark) 0.24f else 0.15f)
                                ),
                                startX = w * 0.24f,
                                endX = w
                            ),
                            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Theme Mode Segmented Control
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Theme Mode",
                        color = activeColors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(activeColors.neoInset)
                            .border(Card3DTokens.SubtleBorderWidth, activeColors.divider.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val modes = remember {
                            listOf(
                                ThemeModeOption("LIGHT", "Light", Icons.Default.LightMode),
                                ThemeModeOption("DARK", "Dark", Icons.Default.DarkMode),
                                ThemeModeOption("SYSTEM", "System", Icons.Default.SettingsSuggest)
                            )
                        }
                        modes.forEach { mode ->
                            val isSelected = currentThemeMode.equals(mode.key, ignoreCase = true)
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val pillShape = RoundedCornerShape(9.dp)
                            val pillBg = if (isSelected) activeColors.surface else Color.Transparent
                            val pillBorderColor = if (isSelected) activeColors.primary.copy(alpha = 0.35f) else Color.Transparent
                            val iconTint = if (isSelected) activeColors.primary else activeColors.primary.copy(alpha = 0.58f)
                            val labelColor = if (isSelected) activeColors.textPrimary else activeColors.textSecondary

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        val s = if (isPressed) 0.96f else 1f
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .then(
                                        if (isSelected) {
                                            Modifier.shadow(
                                                elevation = 2.dp,
                                                shape = pillShape,
                                                clip = false,
                                                ambientColor = controlShadowTint,
                                                spotColor = controlShadowTint
                                            )
                                        } else Modifier
                                    )
                                    .clip(pillShape)
                                    .background(pillBg)
                                    .then(
                                        if (isSelected) Modifier.border(Card3DTokens.SubtleBorderWidth, pillBorderColor, pillShape)
                                        else Modifier
                                    )
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        if (!isSelected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            prefs.setThemeMode(mode.key)
                                        }
                                    }
                                    .padding(vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = mode.icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = mode.label,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = labelColor
                                )
                            }
                        }
                    }
                }

                // 2. Text Size & Display Size (5-part stepped bar selectors)
                val fontStep = resolveFontScaleStep(currentFontScale)
                val displayStep = resolveDisplayScaleStep(currentDisplayScale)
                HankyFiveStepScaleBar(
                    title = "Text Size",
                    valuePercent = (FONT_SCALE_STEPS[fontStep] * 100f).roundToInt(),
                    selectedStep = fontStep,
                    onSelectStep = { step ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        prefs.setFontScale("STEP_$step")
                    },
                    activeColors = activeColors
                )

                HankyFiveStepScaleBar(
                    title = "Display Size",
                    valuePercent = (DISPLAY_SCALE_STEPS[displayStep] * 100f).roundToInt(),
                    selectedStep = displayStep,
                    onSelectStep = { step ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        prefs.setDisplayScale("STEP_$step")
                    },
                    activeColors = activeColors
                )

                // 3. Live Mini-UI Theme Cards (6 palettes in 2-column grid)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Color Themes",
                            color = activeColors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${ColorThemePalette.entries.size} themes",
                            color = activeColors.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    val palettePairs = remember { ColorThemePalette.entries.chunked(2) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        palettePairs.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { palette ->
                                    val isSelected = currentColorTheme.equals(palette.id, ignoreCase = true)
                                    ThemeMiniPreviewCard(
                                        palette = palette,
                                        isDarkPreview = activeColors.isDark,
                                        isSelected = isSelected,
                                        onSelect = {
                                            if (!isSelected) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                prefs.setColorTheme(palette.id)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeMiniPreviewCard(
    palette: ColorThemePalette,
    isDarkPreview: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = remember(isDarkPreview, palette) {
        buildNeoThemeColors(isDark = isDarkPreview, palette = palette)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "themePreviewScale"
    )
    val shadowColor = remember(preview, isSelected) {
        if (isSelected) preview.primary.copy(alpha = if (preview.isDark) 0.50f else 0.34f)
        else resolve3DShadowColor(preview)
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scaleState
                scaleY = scaleState
            }
            .card3DBox(
                backgroundColor = preview.surface,
                borderColor = if (isSelected) preview.primary else null,
                borderWidth = if (isSelected) 1.5.dp else Card3DTokens.SubtleBorderWidth,
                elevation = if (isSelected) 7.dp else 3.dp,
                pressedElevation = 1.dp,
                cornerRadius = 13.dp,
                shadowTint = shadowColor,
                onClick = onSelect
            )
    ) {
        // Single-node Canvas miniature UI preview (zero nested layout overhead)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            drawRect(preview.background)

            val padX = 8.dp.toPx()
            val padY = 8.dp.toPx()
            val cardW = size.width - padX * 2f
            val cardH = size.height - padY * 2f
            val cardRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())

            if (cardW > 0f && cardH > 0f) {
                // Soft mini card shadow
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (preview.isDark) 0.35f else 0.08f),
                    topLeft = Offset(padX, padY + 2.dp.toPx()),
                    size = Size(cardW, cardH),
                    cornerRadius = cardRadius
                )
                // Mini card surface & subtle rim
                drawRoundRect(
                    color = preview.cardBackground,
                    topLeft = Offset(padX, padY),
                    size = Size(cardW, cardH),
                    cornerRadius = cardRadius
                )
                drawRoundRect(
                    color = preview.divider.copy(alpha = 0.7f),
                    topLeft = Offset(padX, padY),
                    size = Size(cardW, cardH),
                    cornerRadius = cardRadius,
                    style = Stroke(width = 0.75.dp.toPx())
                )

                val innerX = padX + 7.dp.toPx()
                val innerY = padY + 6.dp.toPx()
                val innerW = cardW - 14.dp.toPx()

                // Mini headline bar
                drawRoundRect(
                    color = preview.textPrimary,
                    topLeft = Offset(innerX, innerY + 1.5.dp.toPx()),
                    size = Size(minOf(34.dp.toPx(), innerW * 0.45f), 5.dp.toPx()),
                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                )

                // 3 palette accent dots on top-right
                val dotR = 4.dp.toPx()
                val dotSpacing = 11.dp.toPx()
                val dotsRight = innerX + innerW
                preview.brandGradientColors.reversed().forEachIndexed { idx, stop ->
                    val cx = dotsRight - dotR - idx * dotSpacing
                    val cy = innerY + dotR
                    drawCircle(color = stop, radius = dotR, center = Offset(cx, cy))
                }

                // Mini gradient progress track
                val trackY = padY + cardH - 12.dp.toPx()
                val trackH = 6.dp.toPx()
                val trackRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                drawRoundRect(
                    color = preview.neoInset,
                    topLeft = Offset(innerX, trackY),
                    size = Size(innerW, trackH),
                    cornerRadius = trackRadius
                )
                drawRoundRect(
                    brush = preview.brandGradient,
                    topLeft = Offset(innerX, trackY),
                    size = Size(innerW * 0.76f, trackH),
                    cornerRadius = trackRadius
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.75.dp)
                .background(preview.divider.copy(alpha = 0.7f))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isSelected) preview.cardSelected else preview.surface)
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = palette.displayName,
                    fontWeight = FontWeight.Bold,
                    color = preview.textPrimary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = palette.description,
                    color = preview.textSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelected) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(preview.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = preview.onPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HankyFiveStepScaleBar(
    title: String,
    valuePercent: Int,
    selectedStep: Int,
    onSelectStep: (Int) -> Unit,
    activeColors: NeoThemeColors
) {
    val clampedStep = selectedStep.coerceIn(0, 4)
    val latestStep by rememberUpdatedState(clampedStep)
    val latestOnSelect by rememberUpdatedState(onSelectStep)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedStep / 4f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "fiveStepBarProgress"
    )
    val barShadowTint = remember(activeColors) { resolve3DShadowColor(activeColors, activeColors.primary) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = activeColors.textPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        if (clampedStep != 2) activeColors.primary.copy(alpha = if (activeColors.isDark) 0.18f else 0.11f)
                        else activeColors.neoInset
                    )
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${valuePercent}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (clampedStep != 2) activeColors.primary else activeColors.textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val insetPx = 14.dp.toPx()
                        val usable = (size.width - insetPx * 2f).coerceAtLeast(1f)
                        val fraction = ((offset.x - insetPx) / usable).coerceIn(0f, 1f)
                        val targetStep = (fraction * 4f).roundToInt().coerceIn(0, 4)
                        if (targetStep != latestStep) latestOnSelect(targetStep)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val insetPx = 14.dp.toPx()
                        val usable = (size.width - insetPx * 2f).coerceAtLeast(1f)
                        val fraction = ((change.position.x - insetPx) / usable).coerceIn(0f, 1f)
                        val targetStep = (fraction * 4f).roundToInt().coerceIn(0, 4)
                        if (targetStep != latestStep) latestOnSelect(targetStep)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val insetPx = 14.dp.toPx()
                val usableW = (size.width - insetPx * 2f).coerceAtLeast(1f)
                val centerY = size.height / 2f
                val trackH = 8.dp.toPx()
                val trackTop = centerY - trackH / 2f
                val corner = CornerRadius(trackH / 2f, trackH / 2f)

                // Full recessed 5-part bar groove
                drawRoundRect(
                    color = activeColors.neoInset,
                    topLeft = Offset(insetPx, trackTop),
                    size = Size(usableW, trackH),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = activeColors.divider.copy(alpha = 0.7f),
                    topLeft = Offset(insetPx, trackTop),
                    size = Size(usableW, trackH),
                    cornerRadius = corner,
                    style = Stroke(width = 0.75.dp.toPx())
                )

                // Active filled portion
                val fillW = (usableW * animatedProgress).coerceAtLeast(trackH)
                if (clampedStep > 0 || animatedProgress > 0.01f) {
                    drawRoundRect(
                        brush = activeColors.brandGradient,
                        topLeft = Offset(insetPx, trackTop),
                        size = Size(fillW, trackH),
                        cornerRadius = corner
                    )
                }

                // 5 distinct step notches / divider markers
                for (step in 0..4) {
                    val stepFraction = step / 4f
                    val x = insetPx + usableW * stepFraction
                    val isReached = step <= clampedStep
                    drawCircle(
                        color = if (isReached) {
                            activeColors.onGradient.copy(alpha = 0.85f)
                        } else {
                            activeColors.textMuted.copy(alpha = 0.45f)
                        },
                        radius = if (step == 2) 2.5.dp.toPx() else 1.8.dp.toPx(),
                        center = Offset(x, centerY)
                    )
                }

                // 3D thumb knob
                val thumbX = insetPx + usableW * animatedProgress
                val thumbRadius = 9.dp.toPx()
                drawCircle(
                    color = barShadowTint,
                    radius = thumbRadius + 1.5.dp.toPx(),
                    center = Offset(thumbX, centerY + 1.dp.toPx())
                )
                drawCircle(
                    color = activeColors.surface,
                    radius = thumbRadius,
                    center = Offset(thumbX, centerY)
                )
                drawCircle(
                    color = activeColors.primary,
                    radius = thumbRadius - 1.dp.toPx(),
                    center = Offset(thumbX, centerY),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}
