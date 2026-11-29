package com.theadditya.hanky

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.theadditya.hanky.service.MidnightStreakWorker
import com.theadditya.hanky.ui.components.HankyEaseOut
import com.theadditya.hanky.ui.components.build3DBevelBorderBrush
import com.theadditya.hanky.ui.components.card3DSurfaceLighting
import com.theadditya.hanky.ui.components.resolve3DShadowColor
import com.theadditya.hanky.ui.navigation.Screen
import com.theadditya.hanky.ui.screens.auth.AuthScreen
import com.theadditya.hanky.ui.screens.focus.DedicatedFocusScreen
import com.theadditya.hanky.ui.screens.general.GeneralScreen
import com.theadditya.hanky.ui.screens.history.HistoryScreen
import com.theadditya.hanky.ui.screens.profile.ProfileScreen
import com.theadditya.hanky.ui.screens.splash.SplashScreen
import com.theadditya.hanky.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_NAVIGATE_ACTIVITY_ID = "EXTRA_NAVIGATE_ACTIVITY_ID"
        const val EXTRA_OPEN_ADD_TASK = "EXTRA_OPEN_ADD_TASK"
        const val EXTRA_OPEN_HISTORY = "EXTRA_OPEN_HISTORY"
        const val EXTRA_DISMISS_ALARMS = "EXTRA_DISMISS_ALARMS"
    }

    private val pendingActivityIdState = mutableStateOf<Long?>(null)
    private val openAddTaskSignalState = mutableIntStateOf(0)
    private val openHistorySignalState = mutableIntStateOf(0)

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions result handled */ }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_DISMISS_ALARMS, false)) {
            com.theadditya.hanky.service.WakeAlarmService.stop(this)
            com.theadditya.hanky.service.InactivityReceiver.stopActiveRingtone(this)
            intent.removeExtra(EXTRA_DISMISS_ALARMS)
        }
        val targetActivityId = intent.getLongExtra(EXTRA_NAVIGATE_ACTIVITY_ID, -1L)
        if (targetActivityId > 0L) {
            pendingActivityIdState.value = targetActivityId
            intent.removeExtra(EXTRA_NAVIGATE_ACTIVITY_ID)
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_ADD_TASK, false)) {
            openAddTaskSignalState.intValue += 1
            intent.removeExtra(EXTRA_OPEN_ADD_TASK)
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_HISTORY, false)) {
            openHistorySignalState.intValue += 1
            intent.removeExtra(EXTRA_OPEN_HISTORY)
        }
    }

    override fun onResume() {
        super.onResume()
        triggerMidnightCatchUp()
        com.theadditya.hanky.widget.HankyWidgetRenderer.updateAllWidgets(this)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            lifecycleScope.launch(Dispatchers.Default) {
                val prefs = HankyApplication.instance.preferencesManager
                kotlinx.coroutines.withTimeoutOrNull(150L) {
                    prefs.awaitInitialBackfill()
                }
                val activeTheme = prefs.cachedColorTheme
                if (prefs.hasPendingLauncherIconSync() ||
                    com.theadditya.hanky.ui.theme.LauncherIconManager.needsSync(applicationContext, activeTheme)
                ) {
                    prefs.clearPendingLauncherIconSync()
                    com.theadditya.hanky.ui.theme.LauncherIconManager.syncLauncherIcon(
                        applicationContext,
                        activeTheme
                    )
                }
            }
        }
    }

    private fun triggerMidnightCatchUp() {
        lifecycleScope.launch(Dispatchers.IO) {
            val app = HankyApplication.instance
            val result = app.repository.finalizePastDaysIfNeeded()
            if (result != null && app.preferencesManager.cachedIsLoggedIn) {
                com.theadditya.hanky.service.NotificationDispatcher.postDayRolloverSummary(this@MainActivity, result)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialThemeMode = HankyApplication.instance.preferencesManager.cachedThemeMode
        val osDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        applySystemBarsTheme(resolveDarkTheme(initialThemeMode, osDark))

        val permissionsToRequest = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_PHONE_STATE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionsToRequest.add(Manifest.permission.READ_PHONE_STATE)
        }
        if (permissionsToRequest.isNotEmpty()) {
            permissionsLauncher.launch(permissionsToRequest.toTypedArray())
        }

        lifecycleScope.launch(Dispatchers.Default) {
            scheduleMidnightStreakWorker()
            scheduleBadgeTargetWorker()
            com.theadditya.hanky.service.MidnightRolloverReceiver.scheduleAll(this@MainActivity)
            com.theadditya.hanky.service.InactivityReminderManager.ensureInactivityAlarmScheduled(this@MainActivity)
            com.theadditya.hanky.service.DailyPlanningReminderManager.scheduleNextPlanningReminder(this@MainActivity)
            com.theadditya.hanky.service.BedtimeAlarmManager.scheduleWakeAlarm(this@MainActivity)
            com.theadditya.hanky.service.BedtimeAlarmManager.restorePendingSnoozeIfNeeded(this@MainActivity)
        }
        handleNotificationIntent(intent)

        setContent {
            HankyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DarkBackground
                ) {
                    val repo = HankyApplication.instance.repository
                    val isLoggedIn by repo.preferences.isLoggedIn.collectAsState(initial = repo.preferences.cachedIsLoggedIn)
                    var isSplashShowing by remember { mutableStateOf(true) }

                    AnimatedContent(
                        targetState = isSplashShowing,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(280, easing = HankyEaseOut)) togetherWith
                                fadeOut(animationSpec = tween(200))
                        },
                        label = "AppStartupTransition"
                    ) { showingSplash ->
                        if (showingSplash) {
                            SplashScreen(
                                onSplashFinished = { isSplashShowing = false }
                            )
                        } else {
                            AnimatedContent(
                                targetState = isLoggedIn,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(260, easing = HankyEaseOut)) togetherWith
                                        fadeOut(animationSpec = tween(180))
                                },
                                label = "AuthStateTransition"
                            ) { loggedIn ->
                                if (loggedIn) {
                                    MainAppScaffold(
                                        pendingActivityId = pendingActivityIdState.value,
                                        onConsumedActivityDeepLink = { pendingActivityIdState.value = null },
                                        openAddTaskSignal = openAddTaskSignalState.intValue,
                                        onConsumedAddTaskSignal = { openAddTaskSignalState.intValue = 0 },
                                        openHistorySignal = openHistorySignalState.intValue,
                                        onConsumedHistorySignal = { openHistorySignalState.intValue = 0 }
                                    )
                                } else {
                                    AuthScreen(
                                        onAuthSuccess = {
                                            // Reactive state isLoggedIn will emit true and trigger MainAppScaffold
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun scheduleMidnightStreakWorker() {
        val currentDate = Calendar.getInstance()
        val dueDate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 0)
        }
        if (dueDate.before(currentDate)) {
            dueDate.add(Calendar.HOUR_OF_DAY, 24)
        }
        val initialDelay = dueDate.timeInMillis - currentDate.timeInMillis

        val midnightWorkRequest = PeriodicWorkRequestBuilder<MidnightStreakWorker>(
            24, TimeUnit.HOURS
        )
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "MidnightStreakEvaluation",
            ExistingPeriodicWorkPolicy.KEEP,
            midnightWorkRequest
        )
    }

    private fun scheduleBadgeTargetWorker() {
        val workRequest = PeriodicWorkRequestBuilder<com.theadditya.hanky.service.BadgeTargetWorker>(
            24, TimeUnit.HOURS
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "PeriodicBadgeTargetCheck",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }
}

data class BottomNavItem(
    val screen: Screen,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String
)

@Composable
fun MainAppScaffold(
    pendingActivityId: Long? = null,
    onConsumedActivityDeepLink: () -> Unit = {},
    openAddTaskSignal: Int = 0,
    onConsumedAddTaskSignal: () -> Unit = {},
    openHistorySignal: Int = 0,
    onConsumedHistorySignal: () -> Unit = {}
) {
    val navController = rememberNavController()

    LaunchedEffect(pendingActivityId) {
        val targetId = pendingActivityId ?: return@LaunchedEffect
        val currentEntry = navController.currentBackStackEntry
        val currentRoute = currentEntry?.destination?.route
        val currentActId = currentEntry?.arguments?.getLong("activityId")
        if (currentRoute != Screen.Focus.route || currentActId != targetId) {
            navController.navigate(Screen.Focus.createRoute(targetId)) {
                launchSingleTop = true
            }
        }
        onConsumedActivityDeepLink()
    }

    NavHost(
        navController = navController,
        startDestination = "main_tabs",
        enterTransition = {
            slideInVertically(
                initialOffsetY = { fullHeight -> fullHeight / 10 },
                animationSpec = tween(250, easing = HankyEaseOut)
            ) + fadeIn(animationSpec = tween(200))
        },
        exitTransition = {
            fadeOut(animationSpec = tween(160))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(200))
        },
        popExitTransition = {
            slideOutVertically(
                targetOffsetY = { fullHeight -> fullHeight / 10 },
                animationSpec = tween(220, easing = HankyEaseOut)
            ) + fadeOut(animationSpec = tween(160))
        }
    ) {
        composable("main_tabs") {
            MainTabsPagerScreen(
                openAddTaskSignal = openAddTaskSignal,
                onConsumedAddTaskSignal = onConsumedAddTaskSignal,
                openHistorySignal = openHistorySignal,
                onConsumedHistorySignal = onConsumedHistorySignal,
                onNavigateToFocus = { taskId ->
                    navController.navigate(Screen.Focus.createRoute(taskId))
                }
            )
        }
        composable(
            route = Screen.Focus.route,
            arguments = listOf(navArgument("activityId") { type = NavType.LongType })
        ) { backStackEntry ->
            val activityId = backStackEntry.arguments?.getLong("activityId") ?: 0L
            DedicatedFocusScreen(
                activityId = activityId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun MainTabsPagerScreen(
    openAddTaskSignal: Int = 0,
    onConsumedAddTaskSignal: () -> Unit = {},
    openHistorySignal: Int = 0,
    onConsumedHistorySignal: () -> Unit = {},
    onNavigateToFocus: (Long) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = 0) { 4 }
    val scope = rememberCoroutineScope()
    var pendingTabTarget by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }.collect { inProgress ->
            if (!inProgress) {
                pendingTabTarget = null
            }
        }
    }

    val activeTabIndex by remember {
        derivedStateOf { pendingTabTarget ?: pagerState.currentPage }
    }

    fun selectTab(index: Int) {
        if (activeTabIndex == index && !pagerState.isScrollInProgress) return
        pendingTabTarget = index
        scope.launch {
            try {
                pagerState.scrollToPage(index)
            } finally {
                if (pendingTabTarget == index) {
                    pendingTabTarget = null
                }
            }
        }
    }

    LaunchedEffect(openAddTaskSignal) {
        if (openAddTaskSignal > 0 && activeTabIndex != 0) {
            selectTab(0)
        }
    }

    LaunchedEffect(openHistorySignal) {
        if (openHistorySignal > 0) {
            if (activeTabIndex != 1) {
                selectTab(1)
            }
            onConsumedHistorySignal()
        }
    }

    val bottomNavItems = remember {
        listOf(
            BottomNavItem(Screen.Tasks, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle, "Today"),
            BottomNavItem(Screen.History, Icons.Filled.History, Icons.Outlined.History, "History"),
            BottomNavItem(Screen.General, Icons.Filled.Tune, Icons.Outlined.Tune, "Settings"),
            BottomNavItem(Screen.Profile, Icons.Filled.Person, Icons.Outlined.PersonOutline, "Profile")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            userScrollEnabled = true,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
            ) {
                when (page) {
                    0 -> com.theadditya.hanky.ui.screens.activities.TasksScreen(
                        onNavigateToFocus = onNavigateToFocus,
                        openAddTaskSignal = openAddTaskSignal,
                        onConsumedAddTaskSignal = onConsumedAddTaskSignal
                    )
                    1 -> HistoryScreen()
                    2 -> GeneralScreen()
                    3 -> ProfileScreen()
                }
            }
        }

        val unseenBadgeCount by HankyApplication.instance.repository.unseenBadgeCountState.collectAsState()

        HankyBottomNavigationBar(
            selectedIndex = activeTabIndex,
            onSelectTab = ::selectTab,
            items = bottomNavItems,
            showProfileDot = unseenBadgeCount > 0,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun HankyBottomNavigationBar(
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    items: List<BottomNavItem>,
    showProfileDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val colors = LocalHankyColors.current
    val dockShape = RoundedCornerShape(24.dp)
    val dockShadowColor = remember(colors) { resolve3DShadowColor(colors) }
    val dockBorderBrush = remember(colors) { build3DBevelBorderBrush(colors) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .shadow(
                elevation = 10.dp,
                shape = dockShape,
                clip = false,
                ambientColor = dockShadowColor,
                spotColor = dockShadowColor
            )
            .clip(dockShape)
            .background(colors.surface)
            .card3DSurfaceLighting(isDark = colors.isDark)
            .border(BorderStroke(1.dp, dockBorderBrush), dockShape)
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = selectedIndex == index
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pressAlpha by animateFloatAsState(
                    targetValue = if (isPressed) 0.72f else 1f,
                    animationSpec = tween(durationMillis = 80),
                    label = "tabPressAlpha"
                )
                val pillShape = RoundedCornerShape(18.dp)
                val pillBg = if (isSelected) {
                    colors.primary.copy(alpha = if (colors.isDark) 0.20f else 0.12f)
                } else {
                    Color.Transparent
                }
                val iconTint = if (isSelected) colors.primary else colors.primary.copy(alpha = 0.55f)
                val labelColor = if (isSelected) colors.textPrimary else colors.textSecondary

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer { alpha = pressAlpha }
                        .clip(pillShape)
                        .background(pillBg)
                        .then(
                            if (isSelected) {
                                Modifier.border(0.75.dp, colors.primary.copy(alpha = 0.38f), pillShape)
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (selectedIndex != index) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(index)
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                        if (showProfileDot && item.screen == Screen.Profile) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.successTone)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
