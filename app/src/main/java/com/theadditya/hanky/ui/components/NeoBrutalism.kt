package com.theadditya.hanky.ui.components

import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theadditya.hanky.ui.theme.LocalHankyColors
import com.theadditya.hanky.ui.theme.NeoBrutalTokens

/**
 * Draws a crisp, zero-blur Neo-Brutalist hard offset shadow in the draw phase.
 */
fun Modifier.neoBrutalShadow(
    shadowColor: Color,
    offsetX: Dp = NeoBrutalTokens.ShadowOffset,
    offsetY: Dp = NeoBrutalTokens.ShadowOffset,
    cornerRadius: Dp = 14.dp,
    borderColor: Color? = null,
    borderWidth: Dp = NeoBrutalTokens.BorderWidth
): Modifier {
    val withShadow = if (offsetX > 0.dp || offsetY > 0.dp) {
        this.drawBehind {
            val radiusPx = cornerRadius.toPx()
            drawRoundRect(
                color = shadowColor,
                topLeft = Offset(offsetX.toPx(), offsetY.toPx()),
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
        }
    } else {
        this
    }
    return if (borderColor != null && borderWidth > 0.dp) {
        withShadow.border(BorderStroke(borderWidth, borderColor), RoundedCornerShape(cornerRadius))
    } else {
        withShadow
    }
}

/**
 * GPU-only Neo-Brutalist press-down + hover micro-interaction.
 * Translates the element physically toward its hard offset shadow on press.
 */
@Composable
fun Modifier.neoBrutalInteractive(
    shadowColor: Color = LocalHankyColors.current.neoShadow,
    cornerRadius: Dp = 14.dp,
    restingOffset: Dp = NeoBrutalTokens.CompactShadowOffset,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val targetFraction = when {
        !enabled -> 0f
        isPressed -> 0.72f
        isHovered -> -0.18f
        else -> 0f
    }
    val offsetFraction = animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            stiffness = Spring.StiffnessHigh,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "neoPressShift"
    )
    val rippleColor = LocalHankyColors.current.primary

    return this
        .graphicsLayer {
            val shiftPx = restingOffset.toPx() * offsetFraction.value
            translationX = shiftPx
            translationY = shiftPx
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
 * Complete Neo-Brutalist container modifier with unclipped outer shadow padding,
 * crisp structural border, and zero-blur hard offset shadow.
 */
@Composable
fun Modifier.neoBrutalBox(
    backgroundColor: Color = LocalHankyColors.current.cardBackground,
    borderColor: Color = LocalHankyColors.current.neoBorder,
    shadowColor: Color = LocalHankyColors.current.neoShadow,
    borderWidth: Dp = NeoBrutalTokens.BorderWidth,
    shadowOffset: Dp = NeoBrutalTokens.ShadowOffset,
    cornerRadius: Dp = 14.dp
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .then(
            if (shadowOffset > 0.dp) Modifier.padding(end = shadowOffset, bottom = shadowOffset)
            else Modifier
        )
        .neoBrutalShadow(
            shadowColor = shadowColor,
            offsetX = shadowOffset,
            offsetY = shadowOffset,
            cornerRadius = cornerRadius
        )
        .clip(shape)
        .background(backgroundColor)
        .border(
            border = BorderStroke(borderWidth, borderColor),
            shape = shape
        )
}
