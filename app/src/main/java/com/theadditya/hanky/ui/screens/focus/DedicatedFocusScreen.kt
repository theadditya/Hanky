package com.theadditya.hanky.ui.screens.focus

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.ui.components.neoBrutalShadow
import androidx.core.content.ContextCompat
import com.theadditya.hanky.util.PermissionUtils
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.service.FocusForegroundService
import com.theadditya.hanky.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun DedicatedFocusScreen(
    activityId: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repo = HankyApplication.instance.repository
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val activityState by repo.getActivityById(activityId).collectAsState(initial = null)
    val focusState by FocusForegroundService.serviceState.collectAsState()
    var showSurrenderDialog by remember { mutableStateOf(false) }

    var hasUsageAccess by remember { mutableStateOf(PermissionUtils.hasUsageAccess(context)) }
    var hasPhonePermission by remember { mutableStateOf(PermissionUtils.hasPhonePermission(context)) }

    val phonePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPhonePermission = granted
    }

    // Dynamic Network connectivity monitoring
    val connectivityManager = remember {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    var isNetworkConnected by remember {
        mutableStateOf(
            connectivityManager?.activeNetwork?.let { net ->
                connectivityManager.getNetworkCapabilities(net)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } == true
        )
    }

    DisposableEffect(lifecycleOwner) {
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                isNetworkConnected = true
            }
            override fun onLost(network: android.net.Network) {
                val active = connectivityManager?.activeNetwork
                isNetworkConnected = active != null &&
                        connectivityManager.getNetworkCapabilities(active)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            }
            override fun onCapabilitiesChanged(network: android.net.Network, capabilities: NetworkCapabilities) {
                isNetworkConnected = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        val request = android.net.NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = PermissionUtils.hasUsageAccess(context)
                hasPhonePermission = PermissionUtils.hasPhonePermission(context)

                val active = connectivityManager?.activeNetwork
                isNetworkConnected = active != null &&
                        connectivityManager.getNetworkCapabilities(active)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            try {
                connectivityManager?.unregisterNetworkCallback(networkCallback)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val activity = activityState
    if (activity == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AccentOrange)
        }
        return
    }

    val isRunningThisActivity = focusState is FocusForegroundService.FocusState.Running &&
            (focusState as FocusForegroundService.FocusState.Running).activityId == activityId

    val runningState = if (isRunningThisActivity) {
        focusState as FocusForegroundService.FocusState.Running
    } else null

    val isStarted = isRunningThisActivity
    val isPaused = runningState?.isPaused ?: false
    val penaltySec = runningState?.penaltySeconds ?: activity.penaltySeconds
    val remainingSec = runningState?.remainingSeconds ?: activity.remainingSeconds
    val elapsedSec = runningState?.elapsedSeconds ?: activity.elapsedSeconds

    val totalRequiredSec = activity.targetSeconds + penaltySec
    val progressFraction = if (totalRequiredSec > 0) {
        (elapsedSec.toFloat() / totalRequiredSec.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val hours = remainingSec / 3600
    val minutes = (remainingSec % 3600) / 60
    val seconds = remainingSec % 60
    val timeFormatted = "%02d:%02d:%02d".format(hours, minutes, seconds)

    val isFinishedEligible = remainingSec <= 0L
    val isOfflineGated = activity.requiresOffline && isNetworkConnected

    // Strict Offline enforcement: auto-pause if network connects while active
    LaunchedEffect(isNetworkConnected, isPaused, isRunningThisActivity) {
        if (activity.requiresOffline && isNetworkConnected && !isPaused && isRunningThisActivity) {
            FocusForegroundService.pauseFocus(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = activity.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(CardBackground)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(activity.category, fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (activity.requiresOffline) AccentOrange.copy(alpha = 0.15f)
                                else AccentBlue.copy(alpha = 0.15f)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (activity.requiresOffline) "Strict Offline" else "Online Allowed",
                            fontSize = 10.sp,
                            color = if (activity.requiresOffline) AccentOrange else AccentBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            // Emergency Give Up Button
            IconButton(onClick = { showSurrenderDialog = true }) {
                Icon(Icons.Default.Flag, contentDescription = "Surrender", tint = AccentRed)
            }
        }

        // Center Clock & Status (scrollable so banners + large font never clip bottom controls)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
                .animateContentSize()
        ) {
            // Data Mode Banner (before session starts)
            if (!isStarted) {
                if (activity.requiresOffline) {
                    if (isNetworkConnected) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = AccentRed.copy(alpha = 0.18f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WifiOff, contentDescription = null, tint = AccentRed)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Strict Offline Required",
                                        fontWeight = FontWeight.Bold,
                                        color = AccentRed,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        "You committed to offline mode for this task. Turn off Mobile Data & Wi-Fi to unlock the Start button.",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                TextButton(onClick = {
                                    context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                                }) {
                                    Text("Settings", color = AccentRed, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = AccentGreen.copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Offline Verified: Internet disconnected. Ready to start!",
                                    color = AccentGreen,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Online Allowed: Internet is enabled for this task.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // Usage Access Warning Banner (if not granted & session not started)
            if (!hasUsageAccess && !isStarted) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentRed.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = AccentRed)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Usage Access Needed",
                                fontWeight = FontWeight.SemiBold,
                                color = AccentRed,
                                fontSize = 14.sp
                            )
                            Text(
                                "Required to detect distraction apps and apply +30m penalties.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        TextButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        }) {
                            Text("Grant", color = AccentRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Phone Call Permission Banner (if not granted & session not started)
            if (!hasPhonePermission && !isStarted) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentOrange.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = AccentOrange)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Phone Call Auto-Pause",
                                fontWeight = FontWeight.SemiBold,
                                color = AccentOrange,
                                fontSize = 14.sp
                            )
                            Text(
                                "Allow phone state access to pause sessions during incoming calls.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        TextButton(onClick = {
                            phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                        }) {
                            Text("Allow", color = AccentOrange, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Penalty Tag if present
            if (penaltySec > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(AccentRed.copy(alpha = 0.15f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = AccentRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+${penaltySec / 60}m Distraction Punishment",
                        color = AccentRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Circular Neo-Brutalist Countdown Ring + Tabular Clock
            val animatedSweep by animateFloatAsState(
                targetValue = progressFraction,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                label = "focusRingProgress"
            )
            val ringTrackColor = NeoInset
            val ringBorderColor = NeoBorder
            val ringActiveColor = if (isFinishedEligible) AccentGreen else AccentOrange

            Box(
                modifier = Modifier
                    .size(236.dp)
                    .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 4.dp, offsetY = 4.dp, cornerRadius = 118.dp)
                    .clip(CircleShape)
                    .background(SurfaceDark)
                    .border(BorderStroke(2.dp, ringBorderColor), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    val strokeW = 10.dp.toPx()
                    drawArc(
                        color = ringTrackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    if (animatedSweep > 0f) {
                        drawArc(
                            color = ringActiveColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedSweep,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = timeFormatted,
                        fontSize = 36.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        color = if (isFinishedEligible) AccentGreen else TextPrimary,
                        letterSpacing = 1.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${(progressFraction * 100).toInt()}% Complete",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFinishedEligible) AccentGreen else TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = when {
                    isFinishedEligible -> "Goal Duration Fulfilled! You may finish."
                    isPaused -> "Paused (Timer Halted)"
                    isStarted -> "Focusing... (Distractions add +${activity.penaltyMinutesPerInfraction} min)"
                    isOfflineGated -> "Strict offline required: Turn off internet to begin"
                    else -> "Ready to begin"
                },
                color = if (isFinishedEligible) AccentGreen else TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }

        // Action Buttons
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!isStarted) {
                // START BUTTON (Gated if strict offline mode is active and internet is connected)
                Button(
                    onClick = {
                        if (!isOfflineGated) {
                            FocusForegroundService.startFocus(context, activity.id)
                        }
                    },
                    enabled = !isOfflineGated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentOrange,
                        disabledContainerColor = CardBackground
                    )
                ) {
                    if (isOfflineGated) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Turn Off Internet to Start", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Task", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                val canResume = !activity.requiresOffline || !isNetworkConnected
                val pauseResumeEnabled = if (isPaused) canResume else true

                // Strict Offline banner if paused and internet is reconnected
                if (isPaused && activity.requiresOffline && isNetworkConnected) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AccentRed.copy(alpha = 0.18f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.WifiOff, contentDescription = null, tint = AccentRed)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Internet Connected",
                                    fontWeight = FontWeight.Bold,
                                    color = AccentRed,
                                    fontSize = 13.sp
                                )
                                Text(
                                    "Turn off Wi-Fi & Mobile Data to resume this task.",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            TextButton(onClick = {
                                context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                            }) {
                                Text("Settings", color = AccentRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // PAUSE / RESUME BUTTON (Gated by offline requirement)
                    OutlinedButton(
                        onClick = {
                            if (isPaused) {
                                if (canResume) {
                                    FocusForegroundService.resumeFocus(context)
                                }
                            } else {
                                FocusForegroundService.pauseFocus(context)
                            }
                        },
                        enabled = pauseResumeEnabled,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (pauseResumeEnabled) TextPrimary else TextSecondary
                        )
                    ) {
                        Icon(
                            if (isPaused && !canResume) Icons.Default.WifiOff
                            else if (isPaused) Icons.Default.PlayArrow
                            else Icons.Default.Pause,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isPaused && !canResume) "Offline Req."
                            else if (isPaused) "Resume"
                            else "Pause",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // FINISH BUTTON (DISABLED until completed!)
                    Button(
                        onClick = {
                            if (isFinishedEligible) {
                                scope.launch {
                                    FocusForegroundService.stopFocus(context)
                                    repo.updateProgress(activity.id, elapsedSec, penaltySec)
                                    repo.markCompleted(activity.id)
                                    onBack()
                                }
                            }
                        },
                        enabled = isFinishedEligible,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentGreen,
                            disabledContainerColor = CardBackground
                        )
                    ) {
                        if (!isFinishedEligible) {
                            Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Locked", color = TextSecondary, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Check, contentDescription = "Finish")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Finish", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Emergency Give Up / Surrender Confirmation Modal
    if (showSurrenderDialog) {
        AlertDialog(
            onDismissRequest = { showSurrenderDialog = false },
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Surrender Focus Session?",
                    fontWeight = FontWeight.Bold,
                    color = AccentRed
                )
            },
            text = {
                Text(
                    text = "Giving up prematurely will immediately break your day's streak and reset your streak counter to 0.\n\nAre you sure you want to surrender?",
                    color = TextPrimary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            FocusForegroundService.stopFocus(context)
                            repo.updateProgress(activity.id, elapsedSec, penaltySec)
                            repo.preferences.updateStreak(0)
                            showSurrenderDialog = false
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                ) {
                    Text("Yes, Surrender Streak")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSurrenderDialog = false }) {
                    Text("Keep Fighting", color = TextSecondary)
                }
            }
        )
    }
}
