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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
 * Neo-Brutalist 80% Daily Goal card.
 * Smoothly switches between expanded and scroll-compact modes, reading progress animation
 * strictly inside Canvas draw phase and rendering the active theme's multi-stop gradient.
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

    HankyCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = SurfaceDark,
        cornerRadius = if (isCompact) 14.dp else 16.dp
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
                            .border(1.5.dp, NeoBorder, RoundedCornerShape(5.dp))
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
                                color = markerColor,
                                start = Offset(markerX, 0f),
                                end = Offset(markerX, size.height),
                                strokeWidth = 2.dp.toPx()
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
                        .padding(horizontal = 16.dp, vertical = 14.dp),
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
                                fontSize = 27.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            if (isGoalAchieved) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AccentGreen.copy(alpha = 0.18f))
                                        .border(1.5.dp, AccentGreen, RoundedCornerShape(8.dp))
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
                                Text(
                                    text = if (totalTargetSeconds == 0L) "80% daily goal" else "${80 - clampedPercentage}% to goal",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondary
                                )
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

                    // Neo-Brutalist bordered gradient progress bar with 80% threshold marker
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(trackColor)
                            .border(1.5.dp, NeoBorder, RoundedCornerShape(6.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val activeW = size.width * animatedProgressState.value
                            if (activeW > 0f) {
                                drawRoundRect(
                                    brush = progressGradient,
                                    size = Size(activeW, size.height),
                                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                )
                            }
                            val markerX = size.width * 0.8f
                            drawLine(
                                color = markerColor,
                                start = Offset(markerX, 0f),
                                end = Offset(markerX, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }

                    Text(
                        text = when {
                            totalTasksCount == 0 -> "Plan at least one task today to protect your streak"
                            completedTasksCount == totalTasksCount -> "All $totalTasksCount tasks completed"
                            else -> "$completedTasksCount of $totalTasksCount tasks done"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
