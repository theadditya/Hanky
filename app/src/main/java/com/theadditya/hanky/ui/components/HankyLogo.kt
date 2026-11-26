package com.theadditya.hanky.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.theadditya.hanky.ui.theme.LocalHankyColors

/**
 * Theme-reactive vector rendering of the official Hanky mark.
 *
 * Dynamically paints the rounded-top + S-wave silhouette using the active
 * [LocalHankyColors] palette (`secondary -> primary -> tertiary`) with a subtle
 * contact drop shadow, staying crisp at any density and reacting immediately
 * to Light/Dark mode and color palette changes.
 */
@Composable
fun HankyThemedLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = "Hanky Logo",
    showShadow: Boolean = true
) {
    val hankyColors = LocalHankyColors.current
    val logoPath = remember { Path() }

    val semanticModifier = if (contentDescription != null) {
        modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        modifier
    }

    Canvas(modifier = semanticModifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        // Silhouette aspect ratio from Hanky-Logo.png: height = 0.7139 * width
        val maxShapeHeight = 0.7139f
        val logoWidth = minOf(size.width, size.height / maxShapeHeight)
        val logoHeight = logoWidth * maxShapeHeight

        val left = (size.width - logoWidth) / 2f
        val top = (size.height - logoHeight) / 2f
        val right = left + logoWidth
        val cornerRadius = logoWidth * 0.104f
        val sideBottomY = top + logoWidth * 0.6403f

        logoPath.reset()
        logoPath.moveTo(left, top + cornerRadius)
        logoPath.quadraticTo(left, top, left + cornerRadius, top)
        logoPath.lineTo(right - cornerRadius, top)
        logoPath.quadraticTo(right, top, right, top + cornerRadius)
        logoPath.lineTo(right, sideBottomY)
        // Smooth S-wave bottom fitted to Hanky-Logo.png contour
        logoPath.cubicTo(
            left + logoWidth * 0.5874f, top + logoWidth * 0.3788f,
            left + logoWidth * 0.3520f, top + logoWidth * 0.9036f,
            left, sideBottomY
        )
        logoPath.close()

        if (showShadow) {
            val shadowColor = if (hankyColors.isDark) {
                Color.Black.copy(alpha = 0.42f)
            } else {
                Color.Black.copy(alpha = 0.22f)
            }
            val baseOffsetX = logoWidth * 0.008f
            val baseOffsetY = logoWidth * 0.018f
            val shadowLayers = 4
            for (i in shadowLayers downTo 1) {
                val fraction = i.toFloat() / shadowLayers.toFloat()
                val layerAlpha = shadowColor.alpha * (1.15f - fraction * 0.75f) / shadowLayers
                val spreadWidth = logoWidth * 0.032f * fraction
                translate(left = baseOffsetX, top = baseOffsetY) {
                    drawPath(
                        path = logoPath,
                        color = shadowColor.copy(alpha = layerAlpha)
                    )
                    drawPath(
                        path = logoPath,
                        color = shadowColor.copy(alpha = layerAlpha * 0.75f),
                        style = Stroke(width = spreadWidth, join = StrokeJoin.Round)
                    )
                }
            }
        }

        val gradientBrush = Brush.linearGradient(
            colors = listOf(
                hankyColors.secondary,
                hankyColors.primary,
                hankyColors.tertiary
            ),
            start = Offset(left, top),
            end = Offset(right, top + logoHeight)
        )

        drawPath(
            path = logoPath,
            brush = gradientBrush
        )
    }
}
