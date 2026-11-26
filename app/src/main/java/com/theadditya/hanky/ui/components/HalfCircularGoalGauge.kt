package com.theadditya.hanky.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HalfCircularGoalGauge(
    percentage: Int,
    completedTasksCount: Int,
    totalTasksCount: Int,
    totalElapsedSeconds: Long,
    totalTargetSeconds: Long,
    modifier: Modifier = Modifier,
    shadowOffset: Float = 3.5f
) {
    val clampedPercentage = percentage.coerceIn(0, 100)
    val progressFraction = clampedPercentage / 100f

    // Animated progress sweep
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "gaugeProgress"
    )

    val isGoalAchieved = clampedPercentage >= 80

    val primaryColor by animateColorAsState(
        targetValue = if (isGoalAchieved) AccentGreen else AccentOrange,
        animationSpec = tween(durationMillis = 400),
        label = "gaugeColor"
    )

    val trackColor = NeoInset
    val surfaceColor = SurfaceDark

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, NeoBorder),
        modifier = modifier
            .fillMaxWidth()
            .neoBrutalShadow(
                shadowColor = NeoShadow,
                offsetX = shadowOffset.dp,
                offsetY = shadowOffset.dp,
                cornerRadius = 22.dp
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily 80% Rule Progress",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 15.sp
                )
                // Status Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isGoalAchieved) AccentGreen.copy(alpha = 0.15f) else AccentOrange.copy(alpha = 0.15f))
                        .border(
                            BorderStroke(1.dp, if (isGoalAchieved) AccentGreen else AccentOrange),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isGoalAchieved) Icons.Default.CheckCircle else Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (isGoalAchieved) AccentGreen else AccentOrange,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isGoalAchieved) "Streak Safe" else "80% Needed",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isGoalAchieved) AccentGreen else AccentOrange
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Speedometer Arc & Inside Metrics
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                // Half-Circle Arc Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                ) {
                    val strokeW = 14.dp.toPx()
                    // Diameter fits the height and width nicely
                    val diameter = (size.height * 2f) - (strokeW * 2f)
                    val radius = diameter / 2f
                    val centerX = size.width / 2f
                    val centerY = size.height - 8.dp.toPx()

                    val arcTopLeft = Offset(centerX - radius, centerY - radius)
                    val arcSize = Size(diameter, diameter)

                    // 1. Background Track Arc (180 deg, from left to right)
                    drawArc(
                        color = trackColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // 2. Active Progress Arc
                    val sweepAngle = 180f * animatedProgress
                    if (sweepAngle > 0f) {
                        drawArc(
                            color = primaryColor,
                            startAngle = 180f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }

                    // 3. 80% Goal Threshold Marker Notch
                    // 180 + 180 * 0.8 = 324 degrees
                    val markerAngleDeg = 180f + (180f * 0.8f)
                    val markerRad = markerAngleDeg * (PI / 180.0)
                    val markerX = centerX + (radius * cos(markerRad)).toFloat()
                    val markerY = centerY + (radius * sin(markerRad)).toFloat()

                    drawCircle(
                        color = Color.White,
                        radius = 4.5.dp.toPx(),
                        center = Offset(markerX, markerY)
                    )
                    drawCircle(
                        color = surfaceColor,
                        radius = 2.dp.toPx(),
                        center = Offset(markerX, markerY)
                    )
                }

                // Center Number & Status
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = "$clampedPercentage%",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary,
                        letterSpacing = (-1).sp,
                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = if (isGoalAchieved) "Target Reached" else "${80 - clampedPercentage}% to safety",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isGoalAchieved) AccentGreen else TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom 3-Pill Stat Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NeoInset)
                    .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(12.dp))
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Column 1: Threshold
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "THRESHOLD", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "80% Required", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(NeoBorder)
                )

                // Column 2: Tasks Done
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "TASKS DONE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "$completedTasksCount / $totalTasksCount", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(NeoBorder)
                )

                // Column 3: Total Active Time
                val elapsedMin = totalElapsedSeconds / 60
                val targetMin = totalTargetSeconds / 60
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "FOCUS TIME", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "${elapsedMin}m / ${targetMin}m", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                }
            }
        }
    }
}
