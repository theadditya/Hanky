package com.theadditya.hanky.ui.screens.activities

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.theadditya.hanky.ui.components.HalfCircularGoalGauge
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.ui.components.neoBrutalShadow
import com.theadditya.hanky.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun TasksScreen(
    onNavigateToFocus: (Long) -> Unit
) {
    val repo = HankyApplication.instance.repository
    val todayTasks by repo.getTodayActivities().collectAsState(initial = emptyList())
    val currentStreak by repo.preferences.currentStreak.collectAsState(initial = 0)

    var showAddDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val totalTargetSec = todayTasks.sumOf { it.totalRequiredSeconds }
    val totalElapsedSec = todayTasks.sumOf { it.elapsedSeconds }
    val overallPercentage = if (totalTargetSec > 0) {
        ((totalElapsedSec.toFloat() / totalTargetSec.toFloat()) * 100).toInt()
    } else 0

    Scaffold(
        containerColor = DarkBackground,
        floatingActionButtonPosition = FabPosition.Start, // Bottom-left as required by Hanky.md
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = AccentOrange,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Task")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Modern, Theme-Universal Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Tasks",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 24.sp
                    )
                    Text(
                        text = "Daily Commitments",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                // Theme-adaptive streak badge with animated flame micro-interaction
                val infiniteTransition = rememberInfiniteTransition(label = "streakPulse")
                val flameScale by infiniteTransition.animateFloat(
                    initialValue = 0.94f,
                    targetValue = 1.08f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "flameScale"
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .neoBrutalShadow(
                            shadowColor = NeoShadow,
                            offsetX = 2.dp,
                            offsetY = 2.dp,
                            cornerRadius = 16.dp
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardBackground)
                        .border(BorderStroke(1.5.dp, NeoBorder), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = "Streak Flame",
                        tint = AccentOrange,
                        modifier = Modifier
                            .size(18.dp)
                            .scale(flameScale)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$currentStreak ${if (currentStreak == 1) "Day" else "Days"}",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic ambient breathing 3D float animation for the Hero Daily 80% Goal Card
            val goalPulseTransition = rememberInfiniteTransition(label = "heroGoalPulse")
            val goalShadowOffset by goalPulseTransition.animateFloat(
                initialValue = 2.5f,
                targetValue = 4.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "goalShadowOffset"
            )

            // Daily 80% Goal Half-Circular Speedometer Gauge
            HalfCircularGoalGauge(
                percentage = overallPercentage,
                completedTasksCount = todayTasks.count { it.isCompleted },
                totalTasksCount = todayTasks.size,
                totalElapsedSeconds = totalElapsedSec,
                totalTargetSeconds = totalTargetSec,
                shadowOffset = goalShadowOffset
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Tasks List
            if (todayTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.Checklist,
                            contentDescription = null,
                            tint = AccentOrange.copy(alpha = 0.6f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No tasks committed for today yet",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap the '+' button at bottom-left\nto lock in your focus commitments for today.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(todayTasks) { task ->
                        TaskItemCard(
                            task = task,
                            onClick = { onNavigateToFocus(task.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, minutes, requiresOffline, category, penaltyMinutes ->
                scope.launch {
                    repo.addTask(title, minutes, requiresOffline, category, penaltyMinutes)
                    showAddDialog = false
                }
            }
        )
    }
}

// Backward-compatible alias
@Composable
fun ActivitiesScreen(onNavigateToFocus: (Long) -> Unit) = TasksScreen(onNavigateToFocus)

@Composable
fun TaskItemCard(
    task: ActivityEntity,
    onClick: () -> Unit
) {
    val targetMin = task.targetSeconds / 60
    val elapsedMin = task.elapsedSeconds / 60
    val penaltyMin = task.penaltySeconds / 60

    // Tactile mechanical press-down spring animation
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pressOffset"
    )
    val shadowOffset by animateDpAsState(
        targetValue = if (isPressed) 1.dp else 3.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "shadowOffset"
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
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Badges Row: Category + Offline Policy
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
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
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = task.category,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Data Mode Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (task.requiresOffline) AccentOrange.copy(alpha = 0.15f)
                                else AccentBlue.copy(alpha = 0.15f)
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
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (task.isCompleted) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = AccentGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Done", color = AccentGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Text(
                        text = "${task.remainingSeconds / 60}m left",
                        color = AccentOrange,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Task Title
            Text(
                text = task.title,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { task.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (task.isCompleted) AccentGreen else AccentOrange,
                trackColor = CardBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$elapsedMin / $targetMin min",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                if (penaltyMin > 0) {
                    Text(
                        text = "+${penaltyMin}m penalty",
                        color = AccentRed,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

// Backward-compatible alias
@Composable
fun ActivityItemCard(activity: ActivityEntity, onClick: () -> Unit) = TaskItemCard(task = activity, onClick = onClick)
