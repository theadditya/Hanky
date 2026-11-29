package com.theadditya.hanky.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.theadditya.hanky.ui.theme.*

/**
 * Shared snappy ease-out motion curve for screen, sheet, and component transitions.
 */
val HankyEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Draw-phase atmospheric canvas wash that tints the top edge of screens with the
 * active theme's primary and secondary tones while keeping surface contrast crisp.
 */
@Composable
fun Modifier.hankyAmbientBackground(): Modifier {
    val colors = LocalHankyColors.current
    return this.drawBehind {
        drawRect(colors.background)
        val fadeHeight = size.height * 0.58f
        if (fadeHeight > 0f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to colors.ambientGlowColor,
                        0.38f to colors.secondary.copy(alpha = colors.ambientGlowColor.alpha * 0.38f),
                        1.0f to Color.Transparent
                    ),
                    startY = 0f,
                    endY = fadeHeight
                )
            )
        }
    }
}

/**
 * GPU-only press + hover micro-interaction modifier.
 * Evaluates scale strictly in [graphicsLayer] (transform phase) so there are zero layout passes
 * and zero child recompositions during touch/hover transitions.
 */
@Composable
fun Modifier.hankyInteractive(
    enabled: Boolean = true,
    cornerRadius: Dp = 14.dp,
    pressScale: Float = 0.98f,
    hoverScale: Float = 1.008f,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val targetScale = when {
        !enabled -> 1f
        isPressed -> pressScale
        isHovered -> hoverScale
        else -> 1f
    }
    val scaleState = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "hankyPressScale"
    )
    val rippleColor = LocalHankyColors.current.primary

    return this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .clip(RoundedCornerShape(cornerRadius))
        .hoverable(interactionSource = interactionSource, enabled = enabled)
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true, color = rippleColor),
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Modern elevated 3D card container with soft ambient drop shadow, subtle surface
 * specular sheen, top-lit bevel rim border, and tactile 3D tilt/press physics when clickable.
 */
@Composable
fun HankyCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SurfaceDark,
    borderColor: Color? = null,
    borderWidth: Dp = Card3DTokens.BorderWidth,
    elevation: Dp = Card3DTokens.CardElevation,
    cornerRadius: Dp = 16.dp,
    gradientBrush: Brush? = null,
    shadowTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.card3DBox(
            backgroundColor = containerColor,
            gradientBrush = gradientBrush,
            borderColor = borderColor,
            borderWidth = borderWidth,
            elevation = elevation,
            cornerRadius = cornerRadius,
            shadowTint = shadowTint,
            onClick = onClick
        ),
        content = content
    )
}

/**
 * Modern tactile 3D action button with soft colored elevation shadow, subtle top-edge
 * highlight bevel, and smooth GPU-only press compression.
 */
@Composable
fun HankyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = AccentOrange,
    gradientBrush: Brush? = null,
    contentColor: Color = OnNeoPrimary,
    borderColor: Color? = null,
    cornerRadius: Dp = 14.dp,
    elevation: Dp = 6.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val colors = LocalHankyColors.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val targetScale = when {
        !enabled -> 1f
        isPressed -> 0.978f
        isHovered -> 1.008f
        else -> 1f
    }
    val targetElevation = when {
        !enabled -> 0.dp
        isPressed -> 2.dp
        isHovered -> elevation + 2.dp
        else -> elevation
    }

    val scaleState = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "hankyBtnScale"
    )
    val elevationState by animateDpAsState(
        targetValue = targetElevation,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "hankyBtnElevation"
    )

    val effectiveFillModifier = when {
        !enabled -> Modifier.background(NeoInset)
        gradientBrush != null -> Modifier.background(gradientBrush)
        else -> Modifier.background(containerColor)
    }
    val effectiveContentColor = if (enabled) contentColor else TextMuted
    val shadowTintColor = remember(enabled, colors, containerColor) {
        if (!enabled) Color.Transparent
        else if (containerColor == colors.surface || containerColor == colors.cardBackground) {
            resolve3DShadowColor(colors)
        } else {
            containerColor.copy(alpha = if (colors.isDark) 0.55f else 0.40f)
        }
    }
    val rimBorderBrush = remember(enabled, colors, containerColor, borderColor) {
        when {
            borderColor != null -> Brush.verticalGradient(listOf(borderColor, borderColor))
            !enabled -> Brush.verticalGradient(listOf(colors.divider.copy(alpha = 0.6f), colors.divider.copy(alpha = 0.6f)))
            containerColor == colors.surface || containerColor == colors.cardBackground -> build3DBevelBorderBrush(colors)
            else -> Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.30f),
                    Color.Black.copy(alpha = 0.16f)
                )
            )
        }
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .then(
                if (elevationState > 0.dp) {
                    Modifier.shadow(
                        elevation = elevationState,
                        shape = shape,
                        clip = false,
                        ambientColor = shadowTintColor,
                        spotColor = shadowTintColor
                    )
                } else Modifier
            )
            .clip(shape)
            .then(effectiveFillModifier)
            .then(if (enabled) Modifier.card3DSurfaceLighting(isDark = colors.isDark) else Modifier)
            .border(BorderStroke(Card3DTokens.BorderWidth, rimBorderBrush), shape)
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = effectiveContentColor),
                enabled = enabled,
                onClick = onClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides effectiveContentColor) {
            content()
        }
    }
}

/**
 * Clean section header with optional trailing action.
 */
@Composable
fun HankySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = LocalHankyColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.brandGradient)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.1.sp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                colors.divider.copy(alpha = 0.75f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Grouped settings row with rounded icon badge, title/subtitle, and trailing content or chevron.
 */
@Composable
fun HankySettingRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = HankyIconTint,
    showChevron: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val hoverBg by animateColorAsState(
        targetValue = if (isHovered && onClick != null) NeoInset.copy(alpha = 0.65f) else Color.Transparent,
        animationSpec = tween(140),
        label = "settingRowHover"
    )
    val rippleColor = LocalHankyColors.current.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(hoverBg)
            .let { base ->
                if (onClick != null) {
                    base
                        .hoverable(interactionSource = interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = rippleColor),
                            onClick = onClick
                        )
                } else base
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        } else if (showChevron && onClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = HankyIconTint.copy(alpha = 0.72f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Modern pill chip with subtle 3D elevation when selected, smooth press scale,
 * and crisp text contrast.
 */
@Composable
fun HankyPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = AccentOrange,
    leadingIcon: ImageVector? = null
) {
    val activeColors = LocalHankyColors.current
    val bgColor = if (selected) activeColors.cardSelected else activeColors.surface
    val borderColor = if (selected) selectedColor.copy(alpha = 0.65f) else activeColors.divider.copy(alpha = 0.75f)
    val contentColor = if (selected) activeColors.textPrimary else activeColors.textSecondary
    val chipShape = RoundedCornerShape(12.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "chipScale"
    )
    val shadowTint = if (selected) selectedColor.copy(alpha = 0.35f) else resolve3DShadowColor(activeColors)

    Row(
        modifier = modifier
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = if (selected) 3.dp else 1.dp,
                shape = chipShape,
                clip = false,
                ambientColor = shadowTint,
                spotColor = shadowTint
            )
            .clip(chipShape)
            .background(bgColor)
            .border(
                width = if (selected) Card3DTokens.BorderWidth else Card3DTokens.SubtleBorderWidth,
                color = borderColor,
                shape = chipShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = selectedColor),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) selectedColor else activeColors.primary.copy(alpha = 0.72f),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

/**
 * Clean ModalBottomSheet header bar with refined circular close button.
 */
@Composable
fun HankySheetHeader(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 12.5.sp
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (trailingAction != null) {
                trailingAction()
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(NeoInset)
                    .border(Card3DTokens.SubtleBorderWidth, DividerColor.copy(alpha = 0.75f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = HankyIconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Shared text field colors with clean subtle borders and legible inputs.
 */
@Composable
fun hankyTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = AccentOrange,
    unfocusedBorderColor = DividerColor,
    focusedContainerColor = SurfaceDark,
    unfocusedContainerColor = NeoInset.copy(alpha = 0.65f),
    focusedLabelColor = AccentOrange,
    unfocusedLabelColor = TextSecondary,
    cursorColor = AccentOrange
)

/**
 * Re-applies Hanky's scaled density (display + font) inside overlay windows
 * such as Dialogs and ModalBottomSheets, which otherwise reset LocalDensity.
 */
@Composable
fun WithHankyScaledDensity(content: @Composable () -> Unit) {
    val activeDensity = LocalHankyDensity.current ?: LocalDensity.current
    CompositionLocalProvider(LocalDensity provides activeDensity) {
        content()
    }
}

@Composable
fun HankyDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        WithHankyScaledDensity(content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HankyModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    containerColor: Color = SurfaceDark,
    dragHandle: (@Composable () -> Unit)? = { BottomSheetDefaults.DragHandle(color = DividerColor) },
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        containerColor = containerColor,
        dragHandle = dragHandle
    ) {
        WithHankyScaledDensity {
            content()
        }
    }
}

@Composable
fun HankyAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    containerColor: Color = SurfaceDark,
    shape: Shape = RoundedCornerShape(18.dp)
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { WithHankyScaledDensity(confirmButton) },
        dismissButton = dismissButton?.let { btn -> { WithHankyScaledDensity(btn) } },
        title = title?.let { t -> { WithHankyScaledDensity(t) } },
        text = text?.let { b -> { WithHankyScaledDensity(b) } },
        containerColor = containerColor,
        shape = shape
    )
}
