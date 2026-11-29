package com.theadditya.hanky.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.ui.theme.*

private fun formatDurationCompact(totalSeconds: Long): String {
    val safeMin = (totalSeconds.coerceAtLeast(0L)) / 60L
    val hrs = safeMin / 60L
    val mins = safeMin % 60L
    return when {
        hrs > 0L && mins > 0L -> "${hrs}h ${mins}m"
        hrs > 0L -> "${hrs}h"
        else -> "${mins}m"
    }
}

/**
 * Hero 80% Daily Goal 3D card.
 * Features a subtle corner aura, sweeping curved architectural lines, a glowing
 * multi-stop gradient progress bar with an 80% milestone marker, and smooth
 * transition into scroll-compact mode.
 */
@Composable
fun HalfCircularGoalGauge(
    percentage: Int,
    completedTasksCount: Int,
    totalTasksCount: Int,
    totalElapsedSeconds: Long,
    totalTargetSeconds: Long,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    shadowOffset: Float = 0f
) {
    val clampedPercentage = percentage.coerceIn(0, 100)
    val progressFraction = clampedPercentage / 100f

    val animatedProgressState = animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 550, easing = HankyEaseOut),
        label = "goalBarProgress"
    )

    val hankyColors = LocalHankyColors.current
    val isGoalAchieved = clampedPercentage >= 80 && totalTargetSeconds > 0L
    val primaryColor by animateColorAsState(
        targetValue = if (isGoalAchieved) AccentGreen else AccentOrange,
        animationSpec = tween(durationMillis = 250),
        label = "goalBarColor"
    )

    val progressGradient = remember(isGoalAchieved, hankyColors) {
        if (isGoalAchieved) {
            Brush.horizontalGradient(listOf(hankyColors.successTone, hankyColors.secondary))
        } else {
            Brush.horizontalGradient(hankyColors.brandGradientColors)
        }
    }

    val remainingSeconds = (totalTargetSeconds - totalElapsedSeconds).coerceAtLeast(0L)
    val (remainingLabel, elapsedLabel, targetLabel) = remember(totalElapsedSeconds, totalTargetSeconds) {
        Triple(
            formatDurationCompact(remainingSeconds),
            formatDurationCompact(totalElapsedSeconds),
            formatDurationCompact(totalTargetSeconds)
        )
    }

    val trackColor = NeoInset
    val markerColor = TextPrimary

    val wavePrimaryPath = remember { Path() }
    val waveSecondaryPath = remember { Path() }
    val waveCrestPath = remember { Path() }

    HankyCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = SurfaceDark,
        borderColor = primaryColor.copy(alpha = 0.42f),
        elevation = 9.dp,
        shadowTint = primaryColor,
        cornerRadius = if (isCompact) 14.dp else 20.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val auraColor = if (isGoalAchieved) hankyColors.successTone else hankyColors.primary
                    val auraCenter = Offset(size.width * 0.50f, size.height * 0.50f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                auraColor.copy(alpha = if (hankyColors.isDark) 0.18f else 0.12f),
                                hankyColors.secondary.copy(alpha = if (hankyColors.isDark) 0.08f else 0.05f),
                                Color.Transparent
                            ),
                            center = auraCenter,
                            radius = size.width * 0.62f
                        ),
                        radius = size.width * 0.62f,
                        center = auraCenter
                    )

                    if (!isCompact) {
                        val w = size.width
                        val h = size.height

                        // Dynamic sweeping ribbon 1 (back crest)
                        wavePrimaryPath.reset()
                        wavePrimaryPath.moveTo(w * 0.22f, h)
                        wavePrimaryPath.cubicTo(
                            w * 0.42f, h * 0.48f,
                            w * 0.66f, h * 0.72f,
                            w, h * 0.08f
                        )
                        wavePrimaryPath.lineTo(w, h)
                        wavePrimaryPath.close()
                        drawPath(
                            path = wavePrimaryPath,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    auraColor.copy(alpha = if (hankyColors.isDark) 0.16f else 0.10f),
                                    hankyColors.secondary.copy(alpha = if (hankyColors.isDark) 0.08f else 0.05f),
                                    Color.Transparent
                                ),
                                start = Offset(w, 0f),
                                end = Offset(w * 0.25f, h)
                            )
                        )

                        // Dynamic crest highlight curve
                        waveCrestPath.reset()
                        waveCrestPath.moveTo(w * 0.22f, h)
                        waveCrestPath.cubicTo(
                            w * 0.42f, h * 0.48f,
                            w * 0.66f, h * 0.72f,
                            w, h * 0.08f
                        )
                        drawPath(
                            path = waveCrestPath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    auraColor.copy(alpha = if (hankyColors.isDark) 0.34f else 0.24f),
                                    hankyColors.secondary.copy(alpha = if (hankyColors.isDark) 0.40f else 0.28f)
                                ),
                                startX = w * 0.22f,
                                endX = w
                            ),
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Dynamic sweeping ribbon 2 (foreground fold)
                        waveSecondaryPath.reset()
                        waveSecondaryPath.moveTo(w * 0.46f, h)
                        waveSecondaryPath.cubicTo(
                            w * 0.62f, h * 0.66f,
                            w * 0.80f, h * 0.84f,
                            w, h * 0.36f
                        )
                        waveSecondaryPath.lineTo(w, h)
                        waveSecondaryPath.close()
                        drawPath(
                            path = waveSecondaryPath,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    hankyColors.tertiary.copy(alpha = if (hankyColors.isDark) 0.14f else 0.09f),
                                    auraColor.copy(alpha = if (hankyColors.isDark) 0.06f else 0.04f)
                                ),
                                start = Offset(w, h * 0.36f),
                                end = Offset(w * 0.50f, h)
                            )
                        )

                        // Subtle precision orbital dot + arc near upper-right crest
                        val orbCenter = Offset(w * 0.88f, h * 0.22f)
                        drawCircle(
                            color = auraColor.copy(alpha = if (hankyColors.isDark) 0.22f else 0.16f),
                            radius = 12.dp.toPx(),
                            center = orbCenter,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = auraColor.copy(alpha = if (hankyColors.isDark) 0.45f else 0.32f),
                            radius = 2.5.dp.toPx(),
                            center = orbCenter
                        )
                    }
                }
        ) {
            AnimatedContent(
                targetState = isCompact,
                transitionSpec = {
                    fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(130))
                },
                label = "goalCardMode"
            ) { compact ->
                if (compact) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "$clampedPercentage%",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = primaryColor,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(trackColor)
                                .border(0.75.dp, DividerColor.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val activeW = size.width * animatedProgressState.value
                                if (activeW > 0f) {
                                    drawRoundRect(
                                        brush = progressGradient,
                                        size = Size(activeW, size.height),
                                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                    )
                                }
                                val markerX = size.width * 0.8f
                                drawLine(
                                    color = markerColor.copy(alpha = 0.78f),
                                    start = Offset(markerX, 0f),
                                    end = Offset(markerX, size.height),
                                    strokeWidth = 1.75.dp.toPx()
                                )
                            }
                        }

                        Text(
                            text = "$remainingLabel left · $completedTasksCount/$totalTasksCount",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "$clampedPercentage%",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                if (isGoalAchieved) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(AccentGreen.copy(alpha = 0.16f))
                                            .border(0.75.dp, AccentGreen.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = AccentGreen,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "80% goal met",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(hankyColors.primary.copy(alpha = 0.12f))
                                            .border(0.75.dp, hankyColors.primary.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (totalTargetSeconds == 0L) "80% daily goal" else "${80 - clampedPercentage}% to goal",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = hankyColors.primary
                                        )
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$elapsedLabel / $targetLabel",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                Text(
                                    text = if (remainingSeconds > 0L) "$remainingLabel left" else "All time done",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextSecondary,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }

                        // 3D glossy gradient progress bar with crisp 80% threshold marker
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(trackColor)
                                .border(0.75.dp, DividerColor.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val activeW = size.width * animatedProgressState.value
                                if (activeW > 0f) {
                                    drawRoundRect(
                                        brush = progressGradient,
                                        size = Size(activeW, size.height),
                                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                    )
                                    // Crisp top specular sheen on filled bar for 3D pill depth
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = if (hankyColors.isDark) 0.20f else 0.34f),
                                        topLeft = Offset(1.dp.toPx(), 1.2.dp.toPx()),
                                        size = Size((activeW - 2.dp.toPx()).coerceAtLeast(0f), size.height * 0.32f),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                    )
                                }
                                val markerX = size.width * 0.8f
                                drawLine(
                                    color = markerColor.copy(alpha = 0.78f),
                                    start = Offset(markerX, 1.5.dp.toPx()),
                                    end = Offset(markerX, size.height - 1.5.dp.toPx()),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    totalTasksCount == 0 -> "Plan at least one task today to protect your streak"
                                    completedTasksCount == totalTasksCount -> "All $totalTasksCount tasks completed"
                                    else -> "$completedTasksCount of $totalTasksCount tasks done"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "80% mark",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}
