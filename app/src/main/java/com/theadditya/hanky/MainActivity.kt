package com.theadditya.hanky

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions result handled */ }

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
        com.theadditya.hanky.service.InactivityReminderManager.scheduleInactivityAlarm(this)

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
                        when (isLoggedIn) {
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
                                MainAppScaffold()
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
fun MainAppScaffold() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "main_tabs"
    ) {
        composable("main_tabs") {
            MainTabsPagerScreen(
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
    onNavigateToFocus: (Long) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = 0) { 4 }
    val scope = rememberCoroutineScope()

    val bottomNavItems = listOf(
        BottomNavItem(Screen.Tasks, Icons.Default.Checklist, "Tasks"),
        BottomNavItem(Screen.History, Icons.Default.History, "History"),
        BottomNavItem(Screen.General, Icons.Default.Settings, "General"),
        BottomNavItem(Screen.Profile, Icons.Default.Person, "Profile")
    )

    Scaffold(
        containerColor = DarkBackground,
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceDark,
                contentColor = TextPrimary
            ) {
                bottomNavItems.forEachIndexed { index, item ->
                    val isSelected = pagerState.currentPage == index
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = isSelected,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentOrange,
                            selectedTextColor = AccentOrange,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = CardBackground
                        ),
                        onClick = {
                            if (pagerState.currentPage != index) {
                                scope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 3,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { page ->
            when (page) {
                0 -> com.theadditya.hanky.ui.screens.activities.TasksScreen(
                    onNavigateToFocus = onNavigateToFocus
                )
                1 -> HistoryScreen()
                2 -> GeneralScreen()
                3 -> ProfileScreen()
            }
        }
    }
}
