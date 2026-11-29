package com.theadditya.hanky.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.theadditya.hanky.ui.theme.Card3DTokens
import com.theadditya.hanky.ui.theme.LocalHankyColors
import com.theadditya.hanky.ui.theme.NeoThemeColors

/**
 * Resolves soft ambient/spot shadow colors that give real 3D elevation depth
 * across both Light and Dark themes without altering theme palettes.
 */
fun resolve3DShadowColor(colors: NeoThemeColors, tint: Color? = null): Color {
    return when {
        tint != null -> tint.copy(alpha = if (colors.isDark) 0.50f else 0.34f)
        colors.isDark -> Color.Black.copy(alpha = 0.78f)
        else -> colors.neoBorder.copy(alpha = 0.26f)
    }
}

/**
 * Builds a top-lit 3D bevel rim gradient border for cards and elevated tiles.
 */
fun build3DBevelBorderBrush(
    colors: NeoThemeColors,
    customBorderColor: Color? = null
): Brush {
    if (customBorderColor != null) {
        return Brush.verticalGradient(
            colors = listOf(
                customBorderColor.copy(alpha = 0.85f),
                customBorderColor.copy(alpha = 0.55f)
            )
        )
    }
    val topHighlight = if (colors.isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.92f)
    }
    val midEdge = colors.divider.copy(alpha = if (colors.isDark) 0.45f else 0.55f)
    val bottomDepth = if (colors.isDark) {
        Color.Black.copy(alpha = 0.55f)
    } else {
        colors.divider.copy(alpha = 0.90f)
    }
    return Brush.verticalGradient(colors = listOf(topHighlight, midEdge, bottomDepth))
}

/**
 * Draws subtle 3D surface lighting (top specular sheen + gentle bottom curvature shading)
 * inside a clipped box in the draw phase with zero extra layout overhead.
 */
fun Modifier.card3DSurfaceLighting(isDark: Boolean): Modifier = this.drawBehind {
    val sheenEndY = size.height * 0.45f
    if (sheenEndY > 0f) {
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = if (isDark) 0.06f else 0.50f),
                    0.5f to Color.White.copy(alpha = if (isDark) 0.015f else 0.12f),
                    1.0f to Color.Transparent
                ),
                startY = 0f,
                endY = sheenEndY
            )
        )
    }
    val shadeStartY = size.height * 0.75f
    if (size.height > shadeStartY) {
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = if (isDark) 0.18f else 0.035f)
                ),
                startY = shadeStartY,
                endY = size.height
            )
        )
    }
}

/**
 * Applies a complete, modern 3D elevated box treatment (soft drop shadow, 3D surface
 * sheen, bevel rim border, and optional 3D perspective press/tilt physics when clickable).
 */
@Composable
fun Modifier.card3DBox(
    backgroundColor: Color = LocalHankyColors.current.surface,
    gradientBrush: Brush? = null,
    borderColor: Color? = null,
    borderWidth: Dp = Card3DTokens.BorderWidth,
    elevation: Dp = Card3DTokens.CardElevation,
    pressedElevation: Dp = Card3DTokens.PressedElevation,
    cornerRadius: Dp = 16.dp,
    shadowTint: Color? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
): Modifier {
    val colors = LocalHankyColors.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    var touchOffset by remember { mutableStateOf(Offset.Zero) }
    var hasTouchOffset by remember { mutableStateOf(false) }

    val isInteractive = onClick != null && enabled
    val tiltTargetX: Float
    val tiltTargetY: Float
    if (isInteractive && isPressed && hasTouchOffset && cardSize.width > 0 && cardSize.height > 0) {
        val normX = ((touchOffset.x / cardSize.width.toFloat()) - 0.5f) * 2f
        val normY = ((touchOffset.y / cardSize.height.toFloat()) - 0.5f) * 2f
        tiltTargetY = (normX.coerceIn(-1f, 1f)) * Card3DTokens.MaxTiltDegrees
        tiltTargetX = -(normY.coerceIn(-1f, 1f)) * (Card3DTokens.MaxTiltDegrees * 0.78f)
    } else if (isInteractive && isPressed) {
        tiltTargetX = -1.6f
        tiltTargetY = 0f
    } else {
        tiltTargetX = 0f
        tiltTargetY = 0f
    }

    val targetScale = when {
        !isInteractive -> 1f
        isPressed -> 0.982f
        isHovered -> 1.008f
        else -> 1f
    }
    val targetElevation = when {
        !isInteractive -> elevation
        isPressed -> pressedElevation
        isHovered -> elevation + 2.dp
        else -> elevation
    }

    val tiltSpec = spring<Float>(
        stiffness = Spring.StiffnessMediumLow,
        dampingRatio = Spring.DampingRatioNoBouncy
    )
    val animRotationX by animateFloatAsState(tiltTargetX, tiltSpec, label = "card3DRotX")
    val animRotationY by animateFloatAsState(tiltTargetY, tiltSpec, label = "card3DRotY")
    val animScale by animateFloatAsState(targetScale, tiltSpec, label = "card3DScale")
    val animElevation by animateDpAsState(
        targetValue = targetElevation,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "card3DElevation"
    )

    val resolvedShadow = remember(colors, shadowTint) {
        resolve3DShadowColor(colors, shadowTint)
    }
    val bevelBrush = remember(colors, borderColor) {
        build3DBevelBorderBrush(colors, borderColor)
    }
    val rippleColor = colors.primary

    return this
        .onSizeChanged { cardSize = it }
        .then(
            if (isInteractive) {
                Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val first = event.changes.firstOrNull()
                            if (first != null && first.pressed) {
                                touchOffset = first.position
                                hasTouchOffset = true
                            }
                        }
                    }
                }
            } else Modifier
        )
        .graphicsLayer {
            cameraDistance = 14f * density
            rotationX = animRotationX
            rotationY = animRotationY
            scaleX = animScale
            scaleY = animScale
        }
        .shadow(
            elevation = animElevation,
            shape = shape,
            clip = false,
            ambientColor = resolvedShadow,
            spotColor = resolvedShadow
        )
        .clip(shape)
        .then(
            if (gradientBrush != null) Modifier.background(gradientBrush)
            else Modifier.background(backgroundColor)
        )
        .card3DSurfaceLighting(isDark = colors.isDark)
        .border(BorderStroke(borderWidth, bevelBrush), shape)
        .then(
            if (onClick != null) {
                Modifier
                    .hoverable(interactionSource = interactionSource, enabled = enabled)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = rippleColor),
                        enabled = enabled,
                        onClick = onClick
                    )
            } else {
                Modifier
            }
        )
}
