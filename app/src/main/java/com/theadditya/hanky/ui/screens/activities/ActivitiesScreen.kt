package com.theadditya.hanky.ui.screens.activities

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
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
import com.theadditya.hanky.data.model.NotificationEntity
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.service.NotificationCategory
import com.theadditya.hanky.ui.components.HalfCircularGoalGauge
import com.theadditya.hanky.ui.components.HankyButton
import com.theadditya.hanky.ui.components.HankyCard
import com.theadditya.hanky.ui.components.HankyEaseOut
import com.theadditya.hanky.ui.components.HankyModalBottomSheet
import com.theadditya.hanky.ui.components.HankySheetHeader
import com.theadditya.hanky.ui.components.build3DBevelBorderBrush
import com.theadditya.hanky.ui.components.card3DSurfaceLighting
import com.theadditya.hanky.ui.components.hankyAmbientBackground
import com.theadditya.hanky.ui.components.hankyInteractive
import com.theadditya.hanky.ui.components.resolve3DShadowColor
import com.theadditya.hanky.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class TaskProgressSummary(
    val totalTargetSec: Long,
    val totalElapsedSec: Long,
    val overallPercentage: Int,
    val completedTasksCount: Int
)

@Composable
fun TasksScreen(
    onNavigateToFocus: (Long) -> Unit,
    openAddTaskSignal: Int = 0,
    onConsumedAddTaskSignal: () -> Unit = {}
) {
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
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000L)
            val nowDate = HankyRepository.getTodayDateString()
            if (nowDate != currentTodayDate) {
                currentTodayDate = nowDate
                repo.refreshTodayDate(nowDate)
                repo.finalizePastDaysIfNeeded()
            }
        }
    }

    val todayTasks by repo.todayActivitiesState.collectAsState()
    val currentStreak by repo.preferences.currentStreakState.collectAsState()
    val unreadCount by repo.unreadNotificationCountState.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openAddTaskSignal) {
        if (openAddTaskSignal > 0) {
            showAddDialog = true
            onConsumedAddTaskSignal()
        }
    }

    val progressSummary = remember(todayTasks) {
        val target = todayTasks.sumOf { it.totalRequiredSeconds }
        val elapsed = todayTasks.sumOf { it.elapsedSeconds }
        val pct = if (target > 0) ((elapsed.toFloat() / target.toFloat()) * 100).toInt() else 0
        val done = todayTasks.count { it.isCompleted }
        TaskProgressSummary(
            totalTargetSec = target,
            totalElapsedSec = elapsed,
            overallPercentage = pct,
            completedTasksCount = done
        )
    }

    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val collapseThresholdPx = remember(density) { with(density) { 48.dp.toPx() } }
    var accumulatedUpDragPx by remember { mutableFloatStateOf(0f) }
    var isGaugeCompact by remember { mutableStateOf(false) }

    LaunchedEffect(todayTasks.size) {
        if (todayTasks.isEmpty()) {
            isGaugeCompact = false
            accumulatedUpDragPx = 0f
        }
    }

    val nestedScrollConnection = remember(listState, collapseThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (todayTasks.isEmpty()) return Offset.Zero
                if (available.y < -2f) {
                    if (!isGaugeCompact) {
                        accumulatedUpDragPx += -available.y
                        if (accumulatedUpDragPx >= collapseThresholdPx) {
                            isGaugeCompact = true
                            accumulatedUpDragPx = 0f
                        }
                    }
                } else if (available.y > 2f) {
                    val atTop = listState.firstVisibleItemIndex == 0 &&
                        listState.firstVisibleItemScrollOffset <= 4
                    if (isGaugeCompact && atTop) {
                        accumulatedUpDragPx += available.y
                        if (accumulatedUpDragPx >= collapseThresholdPx * 0.6f) {
                            isGaugeCompact = false
                            accumulatedUpDragPx = 0f
                        }
                    } else if (!isGaugeCompact) {
                        accumulatedUpDragPx = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

    val headerDateLabel = remember(currentTodayDate) {
        runCatching {
            LocalDate.parse(currentTodayDate).format(DateTimeFormatter.ofPattern("EEEE, MMM d"))
        }.getOrDefault(currentTodayDate)
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        containerColor = DarkBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButtonPosition = FabPosition.End,
        floatingActionButton = {
            val fabColors = LocalHankyColors.current
            val fabShape = RoundedCornerShape(16.dp)
            val fabShadow = fabColors.primary.copy(alpha = if (fabColors.isDark) 0.55f else 0.42f)
            Row(
                modifier = Modifier
                    .padding(bottom = navBottomInset + 86.dp, end = 4.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = fabShape,
                        clip = false,
                        ambientColor = fabShadow,
                        spotColor = fabShadow
                    )
                    .hankyInteractive(
                        cornerRadius = 16.dp,
                        pressScale = 0.96f,
                        onClick = { showAddDialog = true }
                    )
                    .background(AccentOrange)
                    .card3DSurfaceLighting(isDark = fabColors.isDark)
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.28f),
                        shape = fabShape
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New Task",
                    tint = OnNeoPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "New Task",
                    color = OnNeoPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hankyAmbientBackground()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .nestedScroll(nestedScrollConnection)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Clean Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Today",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 26.sp,
                        letterSpacing = (-0.4).sp
                    )
                    Text(
                        text = headerDateLabel,
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotificationBellButton(
                        unreadCount = unreadCount,
                        onClick = {
                            showNotificationsSheet = true
                            scope.launch { repo.markAllNotificationsRead() }
                        }
                    )
                    StreakPillBadge(currentStreak = currentStreak)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            HalfCircularGoalGauge(
                percentage = progressSummary.overallPercentage,
                completedTasksCount = progressSummary.completedTasksCount,
                totalTasksCount = todayTasks.size,
                totalElapsedSeconds = progressSummary.totalElapsedSec,
                totalTargetSeconds = progressSummary.totalTargetSec,
                isCompact = isGaugeCompact
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (todayTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    HankyCard(
                        containerColor = SurfaceDark,
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val emptyColors = LocalHankyColors.current
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    val c = Offset(size.width / 2f, 58.dp.toPx())
                                    drawCircle(
                                        color = emptyColors.primary.copy(alpha = if (emptyColors.isDark) 0.12f else 0.08f),
                                        radius = 44.dp.toPx(),
                                        center = c,
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                    drawCircle(
                                        color = emptyColors.secondary.copy(alpha = if (emptyColors.isDark) 0.08f else 0.05f),
                                        radius = 66.dp.toPx(),
                                        center = c,
                                        style = Stroke(width = 0.85.dp.toPx())
                                    )
                                }
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AccentOrange.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Checklist,
                                    contentDescription = null,
                                    tint = AccentOrange,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Nothing planned yet",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Commit your focus tasks for today. Once added, tasks stay locked until completed.",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            HankyButton(
                                onClick = { showAddDialog = true },
                                containerColor = AccentOrange,
                                contentColor = OnNeoPrimary,
                                modifier = Modifier.widthIn(max = 220.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add first task", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = navBottomInset + 160.dp)
                ) {
                    items(
                        items = todayTasks,
                        key = { it.id },
                        contentType = { "task_card" }
                    ) { task ->
                        TaskItemCard(
                            task = task,
                            modifier = Modifier.animateItem(),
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

    if (showNotificationsSheet) {
        val savedNotifications by repo.getAllNotifications().collectAsState(initial = emptyList())
        SavedNotificationsSheet(
            notifications = savedNotifications,
            onDismiss = { showNotificationsSheet = false },
            onClearAll = {
                scope.launch { repo.clearAllNotifications() }
            },
            onOpenTask = { activityId ->
                showNotificationsSheet = false
                onNavigateToFocus(activityId)
            }
        )
    }
}

@Composable
fun ActivitiesScreen(onNavigateToFocus: (Long) -> Unit) = TasksScreen(onNavigateToFocus)

@Composable
private fun NotificationBellButton(
    unreadCount: Int,
    onClick: () -> Unit
) {
    val colors = LocalHankyColors.current
    val pillShape = RoundedCornerShape(12.dp)
    val badgeShadow = if (unreadCount > 0) AccentOrange.copy(alpha = 0.35f) else resolve3DShadowColor(colors)
    val rimBrush = remember(colors, unreadCount) {
        build3DBevelBorderBrush(
            colors,
            customBorderColor = if (unreadCount > 0) colors.primary.copy(alpha = 0.45f) else null
        )
    }

    Row(
        modifier = Modifier
            .shadow(
                elevation = 4.dp,
                shape = pillShape,
                clip = false,
                ambientColor = badgeShadow,
                spotColor = badgeShadow
            )
            .hankyInteractive(
                cornerRadius = 12.dp,
                pressScale = 0.94f,
                onClick = onClick
            )
            .background(SurfaceDark)
            .border(androidx.compose.foundation.BorderStroke(Card3DTokens.BorderWidth, rimBrush), pillShape)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (unreadCount > 0) Icons.Default.Notifications else Icons.Default.NotificationsNone,
            contentDescription = "Notifications",
            tint = HankyIconTint,
            modifier = Modifier.size(18.dp)
        )
        if (unreadCount > 0) {
            Spacer(modifier = Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(AccentOrange)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (unreadCount > 99) "99+" else "$unreadCount",
                    color = OnNeoPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedNotificationsSheet(
    notifications: List<NotificationEntity>,
    onDismiss: () -> Unit,
    onClearAll: () -> Unit,
    onOpenTask: (Long) -> Unit
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("MMM d, h:mm a") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    HankyModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        dragHandle = { BottomSheetDefaults.DragHandle(color = DividerColor) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.76f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            HankySheetHeader(
                title = "Notifications",
                subtitle = if (notifications.isEmpty()) null else "${notifications.size} saved",
                onDismiss = onDismiss,
                trailingAction = if (notifications.isNotEmpty()) {
                    {
                        TextButton(
                            onClick = onClearAll,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Clear all", color = AccentRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                } else null
            )

            HorizontalDivider(color = DividerColor)
            Spacer(modifier = Modifier.height(12.dp))

            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.NotificationsNone,
                            contentDescription = null,
                            tint = HankyIconTint.copy(alpha = 0.65f),
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No notifications yet",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Reminders, penalties, and daily summaries appear here.",
                            color = TextSecondary,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = notifications,
                        key = { it.id },
                        contentType = { "notif_row" }
                    ) { item ->
                        val categoryLabel = runCatching {
                            NotificationCategory.valueOf(item.category).label
                        }.getOrDefault(item.category)
                        val formattedTime = remember(item.createdAt) {
                            Instant.ofEpochMilli(item.createdAt)
                                .atZone(ZoneId.systemDefault())
                                .format(timeFormatter)
                        }

                        HankyCard(
                            containerColor = NeoInset.copy(alpha = 0.55f),
                            cornerRadius = 14.dp,
                            onClick = if (item.relatedActivityId != null) {
                                { onOpenTask(item.relatedActivityId) }
                            } else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = categoryLabel,
                                        color = AccentOrange,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = formattedTime,
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = item.title,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = item.body,
                                    color = TextSecondary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakPillBadge(currentStreak: Int) {
    val flameScale = remember { Animatable(1f) }
    var previousStreak by remember { mutableIntStateOf(currentStreak) }

    LaunchedEffect(currentStreak) {
        if (currentStreak > previousStreak) {
            flameScale.animateTo(1.22f, animationSpec = tween(160, easing = HankyEaseOut))
            flameScale.animateTo(1f, animationSpec = tween(220, easing = HankyEaseOut))
        }
        previousStreak = currentStreak
    }

    val colors = LocalHankyColors.current
    val pillShape = RoundedCornerShape(12.dp)
    val badgeShadow = if (currentStreak > 0) AccentOrange.copy(alpha = 0.35f) else resolve3DShadowColor(colors)
    val rimBrush = remember(colors, currentStreak) {
        build3DBevelBorderBrush(
            colors,
            customBorderColor = if (currentStreak > 0) colors.primary.copy(alpha = 0.50f) else null
        )
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .shadow(
                elevation = 4.dp,
                shape = pillShape,
                clip = false,
                ambientColor = badgeShadow,
                spotColor = badgeShadow
            )
            .clip(pillShape)
            .background(SurfaceDark)
            .border(
                androidx.compose.foundation.BorderStroke(Card3DTokens.BorderWidth, rimBrush),
                pillShape
            )
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Icon(
            imageVector = Icons.Default.LocalFireDepartment,
            contentDescription = "Streak",
            tint = if (currentStreak > 0) HankyIconTint else HankyIconTint.copy(alpha = 0.45f),
            modifier = Modifier
                .size(17.dp)
                .graphicsLayer {
                    val s = flameScale.value
                    scaleX = s
                    scaleY = s
                }
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = "${currentStreak}d",
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            fontSize = 13.sp,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
fun TaskItemCard(
    task: ActivityEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val targetMin = task.targetSeconds / 60
    val elapsedMin = task.elapsedSeconds / 60
    val penaltyMin = task.penaltySeconds / 60
    val remainingMin = task.remainingSeconds / 60

    val isCompleted = task.isCompleted
    val isInProgress = !isCompleted && task.elapsedSeconds > 0L
    val cardColors = LocalHankyColors.current
    val completedCardSurface = remember(isCompleted, cardColors) {
        if (isCompleted) cardColors.cardSelected else cardColors.surface
    }

    HankyCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = completedCardSurface,
        elevation = if (isCompleted) 3.dp else Card3DTokens.CardElevation,
        cornerRadius = if (isCompleted) 14.dp else 16.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            if (isCompleted || isInProgress) {
                Box(
                    modifier = Modifier
                        .padding(
                            start = 8.dp,
                            top = if (isCompleted) 10.dp else 14.dp,
                            bottom = if (isCompleted) 10.dp else 14.dp
                        )
                        .width(if (isCompleted) 2.5.dp else 3.5.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .then(
                            if (isCompleted) Modifier.background(cardColors.successTone)
                            else Modifier.background(cardColors.brandGradient)
                        )
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        start = if (isCompleted || isInProgress) 11.dp else 16.dp,
                        end = if (isCompleted) 14.dp else 16.dp,
                        top = if (isCompleted) 11.dp else 16.dp,
                        bottom = if (isCompleted) 11.dp else 16.dp
                    )
            ) {
            // Title + Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = if (isCompleted) Alignment.CenterVertically else Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = task.title,
                    fontWeight = if (isCompleted) FontWeight.Medium else FontWeight.SemiBold,
                    fontSize = if (isCompleted) 14.5.sp else 16.sp,
                    color = if (isCompleted) TextPrimary.copy(alpha = 0.78f) else TextPrimary,
                    maxLines = if (isCompleted) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )

                if (isCompleted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(AccentGreen.copy(alpha = 0.16f))
                            .border(0.75.dp, AccentGreen.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = AccentGreen,
                            modifier = Modifier.size(12.5.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Done",
                            color = AccentGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "${remainingMin}m left",
                        color = AccentOrange,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isCompleted) 4.dp else 6.dp))

            // Quiet single-line metadata
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = task.category,
                        color = TextSecondary,
                        fontSize = if (isCompleted) 11.5.sp else 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text("·", color = TextMuted, fontSize = if (isCompleted) 11.5.sp else 12.5.sp)
                    Icon(
                        imageVector = if (task.requiresOffline) Icons.Default.WifiOff else Icons.Default.Wifi,
                        contentDescription = null,
                        tint = HankyIconTint,
                        modifier = Modifier.size(12.5.dp)
                    )
                    Text(
                        text = if (task.requiresOffline) "Strict Offline" else "Online",
                        color = TextSecondary,
                        fontSize = if (isCompleted) 11.5.sp else 12.5.sp
                    )
                    if (penaltyMin > 0) {
                        Text("·", color = TextMuted, fontSize = if (isCompleted) 11.5.sp else 12.5.sp)
                        Text(
                            text = "+${penaltyMin}m penalty",
                            color = AccentRed,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (isCompleted) 11.5.sp else 12.5.sp
                        )
                    }
                }

                if (isCompleted) {
                    Text(
                        text = "${elapsedMin}m done",
                        color = AccentGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            if (!isCompleted) {
                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { task.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = AccentOrange,
                    trackColor = NeoInset
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$elapsedMin / $targetMin min",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (elapsedMin > 0L) "Resume" else "Focus",
                            color = AccentOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = AccentOrange,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
fun ActivityItemCard(activity: ActivityEntity, onClick: () -> Unit) = TaskItemCard(task = activity, onClick = onClick)
