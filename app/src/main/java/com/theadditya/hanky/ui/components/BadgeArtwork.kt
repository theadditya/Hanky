package com.theadditya.hanky.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AirplanemodeInactive
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theadditya.hanky.domain.badges.BadgeIconKey
import com.theadditya.hanky.domain.badges.BadgeTier
import com.theadditya.hanky.ui.theme.LocalHankyColors
import com.theadditya.hanky.ui.theme.NeoThemeColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun resolveBadgeTierTint(tier: BadgeTier, colors: NeoThemeColors): Color = when (tier) {
    BadgeTier.BRONZE -> colors.tertiary
    BadgeTier.SILVER -> colors.primary
    BadgeTier.GOLD -> colors.successTone
    BadgeTier.APEX -> colors.primary
}

fun resolveBadgeIconVector(key: BadgeIconKey): ImageVector = when (key) {
    BadgeIconKey.TREND_UP -> Icons.AutoMirrored.Filled.TrendingUp
    BadgeIconKey.DOUBLE_BOLT -> Icons.Default.Bolt
    BadgeIconKey.PEAK_STAR -> Icons.Default.Star
    BadgeIconKey.COMEBACK_SHIELD -> Icons.Default.Shield
    BadgeIconKey.CLEAN_HALO -> Icons.Default.Verified
    BadgeIconKey.CONSISTENCY_CROWN -> Icons.Default.WorkspacePremium
    BadgeIconKey.SPARK -> Icons.Default.Star
    BadgeIconKey.FLAME_3,
    BadgeIconKey.FLAME_7,
    BadgeIconKey.FLAME_14,
    BadgeIconKey.FLAME_30 -> Icons.Default.LocalFireDepartment
    BadgeIconKey.HOURS_10,
    BadgeIconKey.HOURS_50,
    BadgeIconKey.HOURS_100 -> Icons.Default.Schedule
    BadgeIconKey.OFFLINE_MONK -> Icons.Default.AirplanemodeInactive
    BadgeIconKey.TASKS_CENTURION -> Icons.Default.CheckCircle
}

@Composable
fun BadgeMedalEmblem(
    iconKey: BadgeIconKey,
    tier: BadgeTier,
    isUnlocked: Boolean,
    progressFraction: Float,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalHankyColors.current
    val tierTint = resolveBadgeTierTint(tier, colors)
    val secondaryTint = when (tier) {
        BadgeTier.APEX -> colors.tertiary
        BadgeTier.GOLD -> colors.primary
        BadgeTier.SILVER -> colors.successTone
        BadgeTier.BRONZE -> colors.primary
    }
    val iconVector = resolveBadgeIconVector(iconKey)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val outerRadius = minOf(w, h) * 0.45f

            if (isUnlocked) {
                // Soft ambient outer halo matching tier and active theme
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tierTint.copy(alpha = if (colors.isDark) 0.24f else 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = minOf(w, h) * 0.52f
                    ),
                    radius = minOf(w, h) * 0.52f,
                    center = Offset(cx, cy)
                )

                val hexPath = buildRoundedHexagonPath(cx, cy, outerRadius)
                drawPath(
                    path = hexPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            tierTint.copy(alpha = if (colors.isDark) 0.30f else 0.19f),
                            secondaryTint.copy(alpha = if (colors.isDark) 0.18f else 0.10f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )

                // Top specular rim highlight
                drawPath(
                    path = hexPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.42f else 0.85f),
                            tierTint.copy(alpha = 0.72f),
                            secondaryTint.copy(alpha = 0.50f)
                        )
                    ),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            } else {
                // Recessed locked medallion + circular progress ring
                val hexPath = buildRoundedHexagonPath(cx, cy, outerRadius * 0.88f)
                drawPath(
                    path = hexPath,
                    color = colors.neoInset.copy(alpha = if (colors.isDark) 0.90f else 0.75f)
                )
                drawPath(
                    path = hexPath,
                    color = colors.divider.copy(alpha = 0.60f),
                    style = Stroke(width = 1.dp.toPx())
                )

                val arcInset = minOf(w, h) * 0.06f
                val arcSize = minOf(w, h) - arcInset * 2f
                drawArc(
                    color = colors.divider.copy(alpha = 0.55f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = Size(arcSize, arcSize),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                if (progressFraction > 0.01f) {
                    drawArc(
                        color = tierTint.copy(alpha = 0.82f),
                        startAngle = -90f,
                        sweepAngle = (progressFraction.coerceIn(0f, 1f) * 360f),
                        useCenter = false,
                        topLeft = Offset(arcInset, arcInset),
                        size = Size(arcSize, arcSize),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        Icon(
            imageVector = iconVector,
            contentDescription = null,
            tint = if (isUnlocked) tierTint else colors.textMuted.copy(alpha = 0.55f),
            modifier = Modifier.size(size * 0.44f)
        )
    }
}

private fun buildRoundedHexagonPath(cx: Float, cy: Float, radius: Float): Path {
    val path = Path()
    for (i in 0 until 6) {
        val angleRad = ((-90.0 + i * 60.0) * PI / 180.0)
        val px = cx + (radius * cos(angleRad)).toFloat()
        val py = cy + (radius * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    return path
}
