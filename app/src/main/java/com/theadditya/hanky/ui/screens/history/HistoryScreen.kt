package com.theadditya.hanky.ui.screens.history

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.ui.components.neoBrutalBox
import com.theadditya.hanky.ui.components.neoBrutalShadow
import com.theadditya.hanky.ui.theme.*

@Composable
fun HistoryScreen() {
    val repo = HankyApplication.instance.repository
    val completedTasks by repo.getAllCompletedActivities().collectAsState(initial = emptyList())
    val infractions by repo.getAllInfractions().collectAsState(initial = emptyList())

    val totalCompleted = completedTasks.size
    val totalFocusMinutes = completedTasks.sumOf { it.elapsedSeconds } / 60
    val totalPenaltyMinutes = completedTasks.sumOf { it.penaltySeconds } / 60

    // Dynamic ambient breathing 3D float animation for History Hero Card
    val historyHeroTransition = rememberInfiniteTransition(label = "historyHeroPulse")
    val heroShadowOffset by historyHeroTransition.animateFloat(
        initialValue = 2.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "historyHeroShadowOffset"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "Task History",
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Completed focus tasks and accountability records.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Summary Hero Card with dynamic breathing shadow
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, NeoBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .neoBrutalShadow(
                        shadowColor = NeoShadow,
                        offsetX = heroShadowOffset.dp,
                        offsetY = heroShadowOffset.dp,
                        cornerRadius = 20.dp
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Total Sessions
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$totalCompleted",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentOrange
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Sessions",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                    }

                    VerticalDivider(modifier = Modifier.height(32.dp), color = DividerColor)

                    // Deep Focus Time
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val hours = totalFocusMinutes / 60
                        val mins = totalFocusMinutes % 60
                        Text(
                            text = if (hours > 0) "${hours}h ${mins}m" else "${mins}m",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentGreen
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Deep Focus",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                    }

                    VerticalDivider(modifier = Modifier.height(32.dp), color = DividerColor)

                    // Total Penalties
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${totalPenaltyMinutes}m",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (totalPenaltyMinutes > 0) AccentRed else TextSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Penalties",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Section Title
        item {
            Text(
                text = "LOGGED SESSIONS",
                color = AccentOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        // Empty State or List of Completed Tasks
        if (completedTasks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .neoBrutalBox(
                            backgroundColor = SurfaceDark,
                            borderColor = NeoBorder,
                            shadowColor = NeoShadow,
                            borderWidth = 1.5.dp,
                            shadowOffset = 3.dp,
                            cornerRadius = 20.dp
                        )
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Checklist,
                            contentDescription = null,
                            tint = AccentOrange,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Completed Tasks Yet",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Finish your first daily focus task to start building your record of relentless execution.",
                            color = TextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        } else {
            items(completedTasks) { task ->
                CompletedTaskItemCard(task = task)
            }
        }

        // Bottom clearance for navigation bar
        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun CompletedTaskItemCard(task: ActivityEntity) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "completedCardPress"
    )
    val shadowOffset by animateDpAsState(
        targetValue = if (isPressed) 1.dp else 3.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "completedCardShadow"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, NeoBorder),
        modifier = Modifier
            .fillMaxWidth()
            .offset(x = pressOffset, y = pressOffset)
            .neoBrutalShadow(
                shadowColor = NeoShadow,
                offsetX = shadowOffset,
                offsetY = shadowOffset,
                cornerRadius = 18.dp
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Badges Row: Category + Offline/Online Policy + Date Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Category Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CardBackground)
                            .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = task.category,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Offline / Online Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (task.requiresOffline) AccentOrange.copy(alpha = 0.15f)
                                else AccentBlue.copy(alpha = 0.15f)
                            )
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (task.requiresOffline) AccentOrange.copy(alpha = 0.5f)
                                    else AccentBlue.copy(alpha = 0.5f)
                                ),
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (task.requiresOffline) Icons.Default.WifiOff else Icons.Default.Wifi,
                                contentDescription = null,
                                tint = if (task.requiresOffline) AccentOrange else AccentBlue,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (task.requiresOffline) "Strict Offline" else "Online Allowed",
                                color = if (task.requiresOffline) AccentOrange else AccentBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Date Chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(NeoInset)
                        .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = task.date,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = task.title,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = AccentGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${task.elapsedSeconds / 60} min completed (Goal: ${task.targetSeconds / 60}m)",
                        color = AccentGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (task.penaltySeconds > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = AccentRed,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+${task.penaltySeconds / 60}m penalty",
                            color = AccentRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
