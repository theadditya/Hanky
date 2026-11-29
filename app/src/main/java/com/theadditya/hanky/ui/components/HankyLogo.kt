package com.theadditya.hanky.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.ui.theme.LauncherIconManager
import com.theadditya.hanky.ui.theme.LocalHankyColors
import com.theadditya.hanky.ui.theme.NeoThemeColors

/**
 * Returns the 3-stop diagonal gradient colors for the Hanky mark from the active theme.
 */
fun resolveLogoGradientColors(colors: NeoThemeColors): List<Color> = listOf(
    colors.secondary,
    colors.primary,
    colors.tertiary
)

/**
 * Returns the luminous 3-stop 3D emblem gradient stops customized for the active theme.
 */
fun resolveLogo3DGradientColors(colors: NeoThemeColors): List<Color> = colors.logoGradientColors

/**
 * Renders the user-provided custom PNG brand mark matching the active color theme.
 */
@Composable
fun HankyThemeImageLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = "Hanky Logo"
) {
    val prefs = HankyApplication.instance.preferencesManager
    val colorTheme by prefs.colorThemeState.collectAsState()
    val resId = remember(colorTheme) { LauncherIconManager.themeLogoDrawableRes(colorTheme) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.95f
                    scaleY = 1.95f
                }
        )
    }
}

/**
 * 3D theme-reactive vector rendering of the official Hanky mark.
 *
 * Paints the rounded-top + S-wave silhouette with:
 * - Multi-layer ambient contact shadow
 * - Extruded 3D depth lip in shaded theme colors
 * - Luminous diagonal multi-stop theme gradient face
 * - Top-left specular gloss sheen and bevel rim lighting
 */
@Composable
fun HankyThemedLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = "Hanky Logo",
    showShadow: Boolean = true,
    useGradient: Boolean = true,
    tintOverride: Color? = null
) {
    val hankyColors = LocalHankyColors.current
    val faceColors = remember(hankyColors) { resolveLogo3DGradientColors(hankyColors) }
    val bevelColors = remember(faceColors) {
        faceColors.map { lerp(it, Color.Black, 0.46f) }
    }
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
        logoPath.cubicTo(
            left + logoWidth * 0.5874f, top + logoWidth * 0.3788f,
            left + logoWidth * 0.3520f, top + logoWidth * 0.9036f,
            left, sideBottomY
        )
        logoPath.close()

        // 1. Soft multi-layer 3D contact shadow + subtle theme glow
        if (showShadow) {
            val shadowColor = if (hankyColors.isDark) {
                Color.Black.copy(alpha = 0.52f)
            } else {
                lerp(Color.Black, faceColors[1], 0.25f).copy(alpha = 0.28f)
            }
            val baseOffsetX = logoWidth * 0.022f
            val baseOffsetY = logoWidth * 0.055f
            val shadowLayers = 4
            for (i in shadowLayers downTo 1) {
                val fraction = i.toFloat() / shadowLayers.toFloat()
                val layerAlpha = shadowColor.alpha * (1.2f - fraction * 0.7f) / shadowLayers
                val spreadWidth = logoWidth * 0.05f * fraction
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

        if (tintOverride != null || !useGradient) {
            val solid = tintOverride ?: hankyColors.primary
            // Subtle 3D bevel even when tinted
            translate(left = logoWidth * 0.018f, top = logoWidth * 0.032f) {
                drawPath(path = logoPath, color = lerp(solid, Color.Black, 0.42f))
            }
            drawPath(path = logoPath, color = solid)
        } else {
            // 2. Extruded 3D thickness lip (back bevel layer)
            val bevelBrush = Brush.linearGradient(
                colors = bevelColors,
                start = Offset(left, top + logoHeight * 0.15f),
                end = Offset(right, top + logoHeight * 0.85f)
            )
            val extrudeSteps = 3
            val maxDx = logoWidth * 0.022f
            val maxDy = logoWidth * 0.038f
            for (step in extrudeSteps downTo 1) {
                val t = step.toFloat() / extrudeSteps.toFloat()
                translate(left = maxDx * t, top = maxDy * t) {
                    drawPath(path = logoPath, brush = bevelBrush)
                }
            }

            // 3. Vibrant main 3D gradient face
            val faceBrush = Brush.linearGradient(
                colors = faceColors,
                start = Offset(left, top + logoHeight * 0.15f),
                end = Offset(right, top + logoHeight * 0.85f)
            )
            drawPath(path = logoPath, brush = faceBrush)

            // 4. Clipped internal 3D specular gloss + bevel rim lighting
            clipPath(logoPath) {
                val specularCenter = Offset(left + logoWidth * 0.22f, top + logoHeight * 0.18f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (hankyColors.isDark) 0.30f else 0.36f),
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = specularCenter,
                        radius = logoWidth * 0.65f
                    ),
                    radius = logoWidth * 0.65f,
                    center = specularCenter
                )

                // Top-left luminous rim highlight
                drawPath(
                    path = logoPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.62f),
                            Color.White.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        start = Offset(left, top),
                        end = Offset(right, top + logoHeight)
                    ),
                    style = Stroke(
                        width = (logoWidth * 0.028f).coerceAtLeast(1.5f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Subtle bottom-right inner shade for 3D curvature
                drawPath(
                    path = logoPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.22f)
                        ),
                        start = Offset(left, top + logoHeight * 0.4f),
                        end = Offset(right, top + logoHeight)
                    ),
                    style = Stroke(
                        width = (logoWidth * 0.032f).coerceAtLeast(1.5f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}
