package com.theadditya.hanky.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.ui.components.HankyButton
import com.theadditya.hanky.ui.components.HankyCard
import com.theadditya.hanky.ui.components.HankyPillChip
import com.theadditya.hanky.ui.components.HankySectionHeader
import com.theadditya.hanky.ui.components.hankyAmbientBackground
import com.theadditya.hanky.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    COMPLETED("Completed"),
    INCOMPLETE("Incomplete")
}

private val HISTORY_DAY_FORMATTER = DateTimeFormatter.ofPattern("EEE, MMM d")

private fun formatHistoryDateHeader(dateStr: String, todayStr: String): String {
    if (dateStr == todayStr) return "Today"
    return runCatching {
        val date = LocalDate.parse(dateStr)
        val today = LocalDate.parse(todayStr)
        if (date == today.minusDays(1)) "Yesterday" else date.format(HISTORY_DAY_FORMATTER)
    }.getOrDefault(dateStr)
}

@Composable
fun HistoryScreen() {
    val repo = HankyApplication.instance.repository
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var currentTodayDate by remember { mutableStateOf(HankyRepository.getTodayDateString()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowDate = HankyRepository.getTodayDateString()
                if (nowDate != currentTodayDate) {
                    currentTodayDate = nowDate
                    repo.refreshTodayDate(nowDate)
                    scope.launch(Dispatchers.IO) { repo.finalizePastDaysIfNeeded() }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val historyTasks by repo.historyActivitiesState.collectAsState()
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var showAllHistory by remember { mutableStateOf(false) }

    val totalCompleted = remember(historyTasks) { historyTasks.count { it.isCompleted } }
    val totalIncomplete = remember(historyTasks) { historyTasks.count { !it.isCompleted } }
    val totalFocusMinutes = remember(historyTasks) { historyTasks.sumOf { it.elapsedSeconds } / 60 }
    val totalPenaltyMinutes = remember(historyTasks) { historyTasks.sumOf { it.penaltySeconds } / 60 }

    val filteredTasks = remember(historyTasks, selectedFilter) {
        when (selectedFilter) {
            HistoryFilter.ALL -> historyTasks
            HistoryFilter.COMPLETED -> historyTasks.filter { it.isCompleted }
            HistoryFilter.INCOMPLETE -> historyTasks.filter { !it.isCompleted }
        }
    }
    val visibleTasks = remember(filteredTasks, showAllHistory) {
        if (showAllHistory || filteredTasks.size <= 100) filteredTasks else filteredTasks.take(100)
    }
    val groupedTasks = remember(visibleTasks) {
        visibleTasks.groupBy { it.date }
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .hankyAmbientBackground(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = navBottomInset + 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item(key = "history_header") {
            Column {
                Text(
                    text = "History",
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    letterSpacing = (-0.4).sp,
                    color = TextPrimary
                )
                Text(
                    text = "Completed and missed sessions",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Hero Summary Plaque
        item(key = "history_summary") {
            val colors = LocalHankyColors.current
            val totalResolved = (totalCompleted + totalIncomplete).coerceAtLeast(1)
            val completedRatio = (totalCompleted.toFloat() / totalResolved.toFloat()).coerceIn(0f, 1f)
            HankyCard(
                cornerRadius = 18.dp,
                borderColor = colors.primary.copy(alpha = 0.30f),
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            val arcCenter = Offset(size.width * 0.94f, size.height * 0.12f)
                            drawCircle(
                                color = colors.primary.copy(alpha = if (colors.isDark) 0.10f else 0.06f),
                                radius = size.width * 0.28f,
                                center = arcCenter,
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                ) {
                    // 2.5dp Top Brand Gradient Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(colors.brandGradient)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SummaryStatWell(
                            value = "$totalCompleted",
                            label = "Done",
                            valueColor = AccentGreen,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatWell(
                            value = "$totalIncomplete",
                            label = "Missed",
                            valueColor = if (totalIncomplete > 0) AccentRed else TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        val hours = totalFocusMinutes / 60
                        val mins = totalFocusMinutes % 60
                        SummaryStatWell(
                            value = if (hours > 0) "${hours}h ${mins}m" else "${mins}m",
                            label = "Focused",
                            valueColor = AccentOrange,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatWell(
                            value = "${totalPenaltyMinutes}m",
                            label = "Penalties",
                            valueColor = if (totalPenaltyMinutes > 0) AccentRed else TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (totalCompleted + totalIncomplete > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(NeoInset.copy(alpha = 0.45f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Completion rate",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(64.dp)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(DividerColor.copy(alpha = 0.55f))
                                ) {
                                    if (completedRatio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(completedRatio)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(colors.brandGradient)
                                        )
                                    }
                                }
                                Text(
                                    text = "${(completedRatio * 100).toInt()}%",
                                    color = TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Filter Pills
        item(key = "history_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        HistoryFilter.ALL -> historyTasks.size
                        HistoryFilter.COMPLETED -> totalCompleted
                        HistoryFilter.INCOMPLETE -> totalIncomplete
                    }
                    HankyPillChip(
                        label = "${filter.label} ($count)",
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter }
                    )
                }
            }
        }

        if (filteredTasks.isEmpty()) {
            item(key = "history_empty") {
                HankyCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NeoInset),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Checklist,
                                contentDescription = null,
                                tint = AccentOrange,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No sessions yet",
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            fontSize = 15.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Completed and closed tasks appear here.",
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        } else {
            groupedTasks.forEach { (dateStr, tasksForDay) ->
                item(key = "date_hdr_$dateStr", contentType = "date_header") {
                    HankySectionHeader(
                        title = formatHistoryDateHeader(dateStr, currentTodayDate),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(
                    items = tasksForDay,
                    key = { it.id },
                    contentType = { "history_card" }
                ) { task ->
                    HistoryTaskItemCard(task = task)
                }
            }

            if (!showAllHistory && filteredTasks.size > 100) {
                item(key = "history_show_all") {
                    HankyButton(
                        onClick = { showAllHistory = true },
                        containerColor = SurfaceDark,
                        contentColor = AccentOrange,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Show all (${filteredTasks.size - 100} older)",
                            color = AccentOrange,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        item(key = "history_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SummaryStatWell(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(NeoInset.copy(alpha = 0.55f))
            .border(0.75.dp, DividerColor.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
fun HistoryTaskItemCard(
    task: ActivityEntity,
    modifier: Modifier = Modifier
) {
    val isDone = task.isCompleted
    val colors = LocalHankyColors.current

    HankyCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = if (isDone) colors.cardSelected else SurfaceDark,
        elevation = if (isDone) 4.dp else Card3DTokens.CardElevation,
        cornerRadius = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 8.dp, top = 14.dp, bottom = 14.dp)
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isDone) colors.successTone else AccentRed.copy(alpha = 0.78f))
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 11.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = task.title,
                        fontWeight = FontWeight.Normal,
                        color = if (isDone) TextPrimary.copy(alpha = 0.78f) else TextPrimary.copy(alpha = 0.92f),
                        fontSize = 14.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    )

                    val badgeTint = if (isDone) AccentGreen else AccentRed
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(badgeTint.copy(alpha = 0.14f))
                            .border(0.75.dp, badgeTint.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.Cancel,
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = Modifier.size(13.5.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isDone) "Done" else "Missed",
                            color = badgeTint,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = task.category,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal
                        )
                        Text("·", color = TextMuted, fontSize = 12.sp)
                        Icon(
                            imageVector = if (task.requiresOffline) Icons.Default.WifiOff else Icons.Default.Wifi,
                            contentDescription = null,
                            tint = HankyIconTint,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (task.requiresOffline) "Offline" else "Online",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Text(
                        text = "${task.elapsedSeconds / 60}m / ${task.targetSeconds / 60}m",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                if (task.penaltySeconds > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = AccentRed,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+${task.penaltySeconds / 60}m distraction penalty",
                            color = AccentRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompletedTaskItemCard(
    task: ActivityEntity,
    modifier: Modifier = Modifier
) = HistoryTaskItemCard(task = task, modifier = modifier)
