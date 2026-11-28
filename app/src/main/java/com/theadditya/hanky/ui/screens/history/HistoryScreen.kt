package com.theadditya.hanky.ui.screens.history

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.ui.components.HankyCard
import com.theadditya.hanky.ui.components.HankyNeoButton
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

        // Summary Strip
        item(key = "history_summary") {
            HankyCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SummaryStatColumn(
                        value = "$totalCompleted",
                        label = "Done",
                        valueColor = AccentGreen
                    )
                    VerticalDivider(modifier = Modifier.height(28.dp), color = DividerColor)
                    SummaryStatColumn(
                        value = "$totalIncomplete",
                        label = "Missed",
                        valueColor = if (totalIncomplete > 0) AccentRed else TextSecondary
                    )
                    VerticalDivider(modifier = Modifier.height(28.dp), color = DividerColor)
                    val hours = totalFocusMinutes / 60
                    val mins = totalFocusMinutes % 60
                    SummaryStatColumn(
                        value = if (hours > 0) "${hours}h ${mins}m" else "${mins}m",
                        label = "Focused",
                        valueColor = AccentOrange
                    )
                    VerticalDivider(modifier = Modifier.height(28.dp), color = DividerColor)
                    SummaryStatColumn(
                        value = "${totalPenaltyMinutes}m",
                        label = "Penalties",
                        valueColor = if (totalPenaltyMinutes > 0) AccentRed else TextSecondary
                    )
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
                    HankyNeoButton(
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
private fun SummaryStatColumn(
    value: String,
    label: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary
        )
    }
}

@Composable
fun HistoryTaskItemCard(
    task: ActivityEntity,
    modifier: Modifier = Modifier
) {
    val isDone = task.isCompleted

    HankyCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = SurfaceDark,
        cornerRadius = 16.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = task.title,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    fontSize = 15.5.sp,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = if (isDone) AccentGreen else AccentRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isDone) "Done" else "Missed",
                        color = if (isDone) AccentGreen else AccentRed,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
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
                        fontWeight = FontWeight.Medium
                    )
                    Text("·", color = TextMuted, fontSize = 12.sp)
                    Icon(
                        imageVector = if (task.requiresOffline) Icons.Default.WifiOff else Icons.Default.Wifi,
                        contentDescription = null,
                        tint = if (task.requiresOffline) AccentOrange else AccentBlue,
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
                        fontWeight = FontWeight.Medium
                    )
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
