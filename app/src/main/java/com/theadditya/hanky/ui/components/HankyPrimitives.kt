package com.theadditya.hanky.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * Professional Neo-Brutalist card container with crisp 2dp border, zero-blur hard offset
 * shadow, optional gradient surface, and tactile press-down physics when clickable.
 */
@Composable
fun HankyCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SurfaceDark,
    borderColor: Color = NeoBorder,
    shadowColor: Color = NeoShadow,
    borderWidth: Dp = NeoBrutalTokens.BorderWidth,
    shadowOffset: Dp = NeoBrutalTokens.ShadowOffset,
    cornerRadius: Dp = 14.dp,
    gradientBrush: Brush? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val targetShift = when {
        onClick == null -> 0f
        isPressed -> 0.72f
        isHovered -> -0.15f
        else -> 0f
    }
    val shiftFraction = animateFloatAsState(
        targetValue = targetShift,
        animationSpec = spring(
            stiffness = Spring.StiffnessHigh,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "neoCardPress"
    )
    val rippleColor = LocalHankyColors.current.primary

    Box(
        modifier = modifier
            .then(
                if (shadowOffset > 0.dp) Modifier.padding(end = shadowOffset, bottom = shadowOffset)
                else Modifier
            )
            .then(
                if (shadowOffset > 0.dp) {
                    Modifier.drawBehind {
                        val r = cornerRadius.toPx()
                        drawRoundRect(
                            color = shadowColor,
                            topLeft = Offset(shadowOffset.toPx(), shadowOffset.toPx()),
                            size = size,
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                } else Modifier
            )
    ) {
        val surfaceModifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (onClick != null && shadowOffset > 0.dp) {
                    val shiftPx = shadowOffset.toPx() * shiftFraction.value
                    translationX = shiftPx
                    translationY = shiftPx
                }
            }
            .clip(shape)
            .then(
                if (gradientBrush != null) Modifier.background(gradientBrush)
                else Modifier.background(containerColor)
            )
            .border(BorderStroke(borderWidth, borderColor), shape)
            .then(
                if (onClick != null) {
                    Modifier
                        .hoverable(interactionSource = interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = rippleColor),
                            onClick = onClick
                        )
                } else {
                    Modifier
                }
            )

        Column(
            modifier = surfaceModifier,
            content = content
        )
    }
}

/**
 * Tactile Neo-Brutalist action button with crisp 2dp border, stationary 4dp hard offset
 * shadow, and GPU-only press-down travel. Supports both solid and multi-stop gradient fills.
 */
@Composable
fun HankyNeoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = AccentOrange,
    gradientBrush: Brush? = null,
    contentColor: Color = OnNeoPrimary,
    borderColor: Color = NeoBorder,
    shadowColor: Color = NeoShadow,
    cornerRadius: Dp = 14.dp,
    borderWidth: Dp = NeoBrutalTokens.BorderWidth,
    shadowOffset: Dp = NeoBrutalTokens.ShadowOffset,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val targetShift = when {
        !enabled -> 0f
        isPressed -> 0.78f
        isHovered -> -0.15f
        else -> 0f
    }
    val shiftFraction = animateFloatAsState(
        targetValue = targetShift,
        animationSpec = spring(
            stiffness = Spring.StiffnessHigh,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "neoBtnPress"
    )

    val effectiveFillModifier = when {
        !enabled -> Modifier.background(NeoInset)
        gradientBrush != null -> Modifier.background(gradientBrush)
        else -> Modifier.background(containerColor)
    }
    val effectiveContentColor = if (enabled) contentColor else TextMuted
    val effectiveShadowColor = if (enabled) shadowColor else shadowColor.copy(alpha = 0.4f)

    Box(
        modifier = modifier
            .then(
                if (shadowOffset > 0.dp) Modifier.padding(end = shadowOffset, bottom = shadowOffset)
                else Modifier
            )
            .then(
                if (shadowOffset > 0.dp) {
                    Modifier.drawBehind {
                        val r = cornerRadius.toPx()
                        drawRoundRect(
                            color = effectiveShadowColor,
                            topLeft = Offset(shadowOffset.toPx(), shadowOffset.toPx()),
                            size = size,
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                } else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .graphicsLayer {
                    if (enabled && shadowOffset > 0.dp) {
                        val shiftPx = shadowOffset.toPx() * shiftFraction.value
                        translationX = shiftPx
                        translationY = shiftPx
                    }
                }
                .clip(shape)
                .then(effectiveFillModifier)
                .border(BorderStroke(borderWidth, borderColor), shape)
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
}

/**
 * Quiet, bold Neo-Brutalist section header with optional trailing action.
 */
@Composable
fun HankySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.2.sp
        )
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Grouped settings row with Neo-Brutalist icon badge, title/subtitle, and trailing content or chevron.
 */
@Composable
fun HankySettingRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = AccentOrange,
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
                fontWeight = FontWeight.Bold,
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
                tint = TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Neo-Brutalist pill chip with crisp structural border, offset shadow when selected,
 * and guaranteed text contrast.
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
    val borderColor = if (selected) selectedColor else activeColors.neoBorder
    val contentColor = if (selected) activeColors.textPrimary else activeColors.textSecondary
    val shadowOffset = if (selected) 2.dp else 0.dp
    val shadowColor = if (selected) selectedColor else Color.Transparent
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .padding(end = 2.dp, bottom = 2.dp)
            .neoBrutalShadow(
                shadowColor = shadowColor,
                offsetX = shadowOffset,
                offsetY = shadowOffset,
                cornerRadius = 11.dp
            )
    ) {
        Row(
            modifier = Modifier
                .graphicsLayer {
                    if (isPressed && selected) {
                        val shiftPx = shadowOffset.toPx() * 0.7f
                        translationX = shiftPx
                        translationY = shiftPx
                    } else if (isPressed) {
                        alpha = 0.72f
                    }
                }
                .clip(RoundedCornerShape(11.dp))
                .background(bgColor)
                .border(
                    width = if (selected) NeoBrutalTokens.BorderWidth else NeoBrutalTokens.SubtleBorderWidth,
                    color = borderColor,
                    shape = RoundedCornerShape(11.dp)
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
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
                    tint = if (selected) selectedColor else contentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = contentColor,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Clean ModalBottomSheet header bar with Neo-Brutalist close button.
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
                fontWeight = FontWeight.ExtraBold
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
                    .border(NeoBrutalTokens.SubtleBorderWidth, NeoBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Shared Neo-Brutalist text field colors with high-contrast borders and legible inputs.
 */
@Composable
fun hankyTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = AccentOrange,
    unfocusedBorderColor = NeoBorder,
    focusedContainerColor = SurfaceDark,
    unfocusedContainerColor = NeoInset,
    focusedLabelColor = AccentOrange,
    unfocusedLabelColor = TextSecondary,
    cursorColor = AccentOrange
)
