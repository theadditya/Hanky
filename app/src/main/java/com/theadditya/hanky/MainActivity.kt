package com.theadditya.hanky

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.launch
import com.theadditya.hanky.service.MidnightStreakWorker
import com.theadditya.hanky.ui.navigation.Screen
import com.theadditya.hanky.ui.screens.activities.ActivitiesScreen
import com.theadditya.hanky.ui.screens.auth.AuthScreen
import com.theadditya.hanky.ui.screens.focus.DedicatedFocusScreen
import com.theadditya.hanky.ui.screens.general.GeneralScreen
import com.theadditya.hanky.ui.screens.history.HistoryScreen
import com.theadditya.hanky.ui.screens.profile.ProfileScreen
import com.theadditya.hanky.ui.screens.splash.SplashScreen
import com.theadditya.hanky.ui.theme.*
import java.util.Calendar
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_NAVIGATE_ACTIVITY_ID = "EXTRA_NAVIGATE_ACTIVITY_ID"
        const val EXTRA_OPEN_ADD_TASK = "EXTRA_OPEN_ADD_TASK"
        const val EXTRA_DISMISS_ALARMS = "EXTRA_DISMISS_ALARMS"
    }

    private val pendingActivityIdState = mutableStateOf<Long?>(null)
    private val openAddTaskSignalState = mutableIntStateOf(0)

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
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request necessary permissions at startup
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

        scheduleMidnightStreakWorker()
        com.theadditya.hanky.service.InactivityReminderManager.ensureInactivityAlarmScheduled(this)
        com.theadditya.hanky.service.DailyPlanningReminderManager.scheduleNextPlanningReminder(this)
        com.theadditya.hanky.service.BedtimeAlarmManager.scheduleWakeAlarm(this)
        handleNotificationIntent(intent)

        setContent {
            HankyTheme {
                val repo = HankyApplication.instance.repository
                val isLoggedIn by repo.preferences.isLoggedIn.collectAsState(initial = null)
                var isSplashShowing by remember { mutableStateOf(true) }

                AnimatedContent(
                    targetState = isSplashShowing,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(400)) togetherWith fadeOut(animationSpec = tween(300))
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
                                fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(animationSpec = tween(240, easing = FastOutSlowInEasing))
                            },
                            label = "AuthStateTransition"
                        ) { loggedIn ->
                            when (loggedIn) {
                                null -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(DarkBackground),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = AccentOrange)
                                    }
                                }
                                false -> {
                                    AuthScreen(
                                        onAuthSuccess = {
                                            // Reactive state isLoggedIn will emit true from DataStore and trigger MainAppScaffold
                                        }
                                    )
                                }
                                true -> {
                                    MainAppScaffold(
                                        pendingActivityId = pendingActivityIdState.value,
                                        onConsumedActivityDeepLink = { pendingActivityIdState.value = null },
                                        openAddTaskSignal = openAddTaskSignalState.intValue,
                                        onConsumedAddTaskSignal = { openAddTaskSignalState.intValue = 0 }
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
        // Calculate delay until midnight (23:59:00)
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
}

data class BottomNavItem(
    val screen: Screen,
    val icon: ImageVector,
    val label: String
)

@Composable
fun MainAppScaffold(
    pendingActivityId: Long? = null,
    onConsumedActivityDeepLink: () -> Unit = {},
    openAddTaskSignal: Int = 0,
    onConsumedAddTaskSignal: () -> Unit = {}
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
            slideInHorizontally(
                initialOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(280))
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> -fullWidth / 4 },
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(240))
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> -fullWidth / 4 },
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(280))
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(240))
        }
    ) {
        composable("main_tabs") {
            MainTabsPagerScreen(
                openAddTaskSignal = openAddTaskSignal,
                onConsumedAddTaskSignal = onConsumedAddTaskSignal,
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

/**
 * Main Tabs Screen with finger sliding gesture (HorizontalPager) like WhatsApp.
 * Swiping left/right with your finger smoothly changes between Tasks, History, General, and Profile,
 * while the bottom tap navigation bar smoothly stays in synchronized lockstep.
 */
@Composable
fun MainTabsPagerScreen(
    openAddTaskSignal: Int = 0,
    onConsumedAddTaskSignal: () -> Unit = {},
    onNavigateToFocus: (Long) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = 0) { 4 }

    LaunchedEffect(openAddTaskSignal) {
        if (openAddTaskSignal > 0 && pagerState.currentPage != 0) {
            pagerState.animateScrollToPage(0)
        }
    }

    val bottomNavItems = remember {
        listOf(
            BottomNavItem(Screen.Tasks, Icons.Default.Checklist, "Tasks"),
            BottomNavItem(Screen.History, Icons.Default.History, "History"),
            BottomNavItem(Screen.General, Icons.Default.Settings, "General"),
            BottomNavItem(Screen.Profile, Icons.Default.Person, "Profile")
        )
    }

    Scaffold(
        containerColor = DarkBackground,
        bottomBar = {
            HankyBottomNavigationBar(
                pagerState = pagerState,
                items = bottomNavItems
            )
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Read pager offset solely in the draw/transform phase -> 0 recompositions during swipe
                        val pageOffset = kotlin.math.abs(pagerState.getOffsetDistanceInPages(page))
                        alpha = (1f - (pageOffset * 0.25f)).coerceIn(0.75f, 1f)
                        val scale = (1f - (pageOffset * 0.025f)).coerceIn(0.975f, 1f)
                        scaleX = scale
                        scaleY = scale
                    }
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
    }
}

@Composable
private fun HankyBottomNavigationBar(
    pagerState: PagerState,
    items: List<BottomNavItem>
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val selectedPage by remember { derivedStateOf { pagerState.currentPage } }

    Column {
        HorizontalDivider(thickness = 1.5.dp, color = NeoBorder.copy(alpha = 0.7f))
        NavigationBar(
            containerColor = SurfaceDark,
            contentColor = TextPrimary,
            tonalElevation = 0.dp
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = selectedPage == index
                NavigationBarItem(
                    icon = { Icon(item.icon, contentDescription = item.label) },
                    label = { Text(item.label) },
                    selected = isSelected,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AccentOrange,
                        selectedTextColor = AccentOrange,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = AccentOrange.copy(alpha = 0.14f)
                    ),
                    onClick = {
                        if (selectedPage != index) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = index,
                                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}
