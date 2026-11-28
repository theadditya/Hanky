package com.theadditya.hanky.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.ui.theme.*

private data class ThemeModeOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Neo-Brutalist Appearance Card: Theme Mode, Text Size, and 6 Live-Preview Themes.
 * Derives all pill colors synchronously from [LocalHankyColors] in the same render pass
 * with clipped segments (no overflowing Android circular ripple).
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

    HankyCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = activeColors.surface,
        cornerRadius = 16.dp
    ) {
        CompositionLocalProvider(LocalRippleConfiguration provides null) {
            Column(
                modifier = Modifier.padding(16.dp),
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
                            .border(NeoBrutalTokens.SubtleBorderWidth, activeColors.neoBorder, RoundedCornerShape(12.dp))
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
                            val pillBorderColor = if (isSelected) activeColors.primary else Color.Transparent
                            val iconTint = if (isSelected) activeColors.primary else activeColors.textSecondary
                            val labelColor = if (isSelected) activeColors.textPrimary else activeColors.textSecondary

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer { alpha = if (isPressed) 0.72f else 1f }
                                    .clip(pillShape)
                                    .background(pillBg)
                                    .then(
                                        if (isSelected) Modifier.border(NeoBrutalTokens.SubtleBorderWidth, pillBorderColor, pillShape)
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

                // 2. Text Size Segmented Control
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Text Size",
                        color = activeColors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(activeColors.neoInset)
                            .border(NeoBrutalTokens.SubtleBorderWidth, activeColors.neoBorder, RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val fontSizes = remember {
                            listOf(
                                "SMALL" to "A- Small",
                                "DEFAULT" to "A Default",
                                "LARGE" to "A+ Large"
                            )
                        }
                        fontSizes.forEach { (scaleKey, scaleLabel) ->
                            val isSelected = currentFontScale.equals(scaleKey, ignoreCase = true)
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val pillShape = RoundedCornerShape(9.dp)
                            val pillBg = if (isSelected) activeColors.surface else Color.Transparent
                            val pillBorderColor = if (isSelected) activeColors.primary else Color.Transparent
                            val labelColor = if (isSelected) activeColors.textPrimary else activeColors.textSecondary

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer { alpha = if (isPressed) 0.72f else 1f }
                                    .clip(pillShape)
                                    .background(pillBg)
                                    .then(
                                        if (isSelected) Modifier.border(NeoBrutalTokens.SubtleBorderWidth, pillBorderColor, pillShape)
                                        else Modifier
                                    )
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        if (!isSelected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            prefs.setFontScale(scaleKey)
                                        }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = scaleLabel,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = labelColor
                                )
                            }
                        }
                    }
                }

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
    val shape = RoundedCornerShape(12.dp)
    val shadowOffset = if (isSelected) 3.dp else 2.dp
    val borderColor = if (isSelected) preview.primary else preview.neoBorder
    val borderWidth = if (isSelected) NeoBrutalTokens.BorderWidth else NeoBrutalTokens.SubtleBorderWidth

    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .neoBrutalShadow(
                shadowColor = if (isSelected) preview.primary else preview.neoShadow,
                offsetX = shadowOffset,
                offsetY = shadowOffset,
                cornerRadius = 12.dp
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (isPressed) {
                        val shiftPx = shadowOffset.toPx() * 0.7f
                        translationX = shiftPx
                        translationY = shiftPx
                    }
                }
                .clip(shape)
                .background(preview.surface)
                .border(BorderStroke(borderWidth, borderColor), shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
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
                val shadowPx = 2.dp.toPx()
                val cardW = size.width - padX * 2f - shadowPx
                val cardH = size.height - padY * 2f - shadowPx
                val cardRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())

                if (cardW > 0f && cardH > 0f) {
                    // Mini shadow
                    drawRoundRect(
                        color = preview.neoShadow,
                        topLeft = Offset(padX + shadowPx, padY + shadowPx),
                        size = Size(cardW, cardH),
                        cornerRadius = cardRadius
                    )
                    // Mini card surface & border
                    drawRoundRect(
                        color = preview.cardBackground,
                        topLeft = Offset(padX, padY),
                        size = Size(cardW, cardH),
                        cornerRadius = cardRadius
                    )
                    drawRoundRect(
                        color = preview.neoBorder,
                        topLeft = Offset(padX, padY),
                        size = Size(cardW, cardH),
                        cornerRadius = cardRadius,
                        style = Stroke(width = 1.dp.toPx())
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
                        drawCircle(
                            color = preview.neoBorder,
                            radius = dotR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.75.dp.toPx())
                        )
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
                    drawRoundRect(
                        color = preview.neoBorder.copy(alpha = 0.5f),
                        topLeft = Offset(innerX, trackY),
                        size = Size(innerW, trackH),
                        cornerRadius = trackRadius,
                        style = Stroke(width = 0.75.dp.toPx())
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(preview.divider)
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
                            .background(preview.primary)
                            .border(1.25.dp, preview.neoBorder, CircleShape),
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
}
