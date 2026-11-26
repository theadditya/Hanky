package com.theadditya.hanky.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theadditya.hanky.ui.theme.LocalHankyColors

/**
 * Draws an authentic Neo-Brutalist solid block shadow behind the composable.
 * Supports optional perimeter outline border on the shadow block for crisp cut-out definition in dark mode.
 */
fun Modifier.neoBrutalShadow(
    shadowColor: Color,
    offsetX: Dp = 3.dp,
    offsetY: Dp = 3.dp,
    cornerRadius: Dp = 18.dp,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp
): Modifier = this.drawBehind {
    val cornerPx = cornerRadius.toPx()
    val offXPx = offsetX.toPx()
    val offsetYPx = offsetY.toPx()
    drawRoundRect(
        color = shadowColor,
        topLeft = Offset(offXPx, offsetYPx),
        size = Size(size.width, size.height),
        cornerRadius = CornerRadius(cornerPx, cornerPx)
    )
    if (borderColor != null && borderColor != Color.Transparent) {
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(offXPx, offsetYPx),
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(cornerPx, cornerPx),
            style = Stroke(width = borderWidth.toPx())
        )
    }
}

/**
 * Tactile mechanical Neo-Brutalist press effect evaluated in the transform/draw phase (zero relayout).
 */
fun Modifier.neoBrutalInteractive(
    shadowColor: Color,
    cornerRadius: Dp = 18.dp,
    restingOffset: Dp = 3.dp,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "neoPress"
    )
    this
        .drawBehind {
            val cornerPx = cornerRadius.toPx()
            val restPx = restingOffset.toPx()
            val currentShadowPx = restPx * (1f - 0.65f * pressProgress)
            drawRoundRect(
                color = shadowColor,
                topLeft = Offset(currentShadowPx + (restPx * 0.6f * pressProgress), currentShadowPx + (restPx * 0.6f * pressProgress)),
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(cornerPx, cornerPx)
            )
        }
        .graphicsLayer {
            val translate = (restingOffset.toPx() * 0.6f) * pressProgress
            translationX = translate
            translationY = translate
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Complete Neo-Brutalist container modifier with background, crisp border, and block shadow.
 */
@Composable
fun Modifier.neoBrutalBox(
    backgroundColor: Color = LocalHankyColors.current.cardBackground,
    borderColor: Color = LocalHankyColors.current.neoBorder,
    shadowColor: Color = LocalHankyColors.current.neoShadow,
    borderWidth: Dp = 1.5.dp,
    shadowOffset: Dp = 3.dp,
    cornerRadius: Dp = 18.dp
): Modifier {
    val isDark = LocalHankyColors.current.isDark
    val shadowBorder = if (isDark) borderColor.copy(alpha = 0.5f) else null
    return this
        .neoBrutalShadow(
            shadowColor = shadowColor,
            offsetX = shadowOffset,
            offsetY = shadowOffset,
            cornerRadius = cornerRadius,
            borderColor = shadowBorder,
            borderWidth = 1.dp
        )
        .clip(RoundedCornerShape(cornerRadius))
        .background(backgroundColor)
        .border(
            border = BorderStroke(borderWidth, borderColor),
            shape = RoundedCornerShape(cornerRadius)
        )
}
