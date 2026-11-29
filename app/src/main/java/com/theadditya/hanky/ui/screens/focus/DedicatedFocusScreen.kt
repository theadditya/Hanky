package com.theadditya.hanky.ui.screens.focus

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.service.FocusForegroundService
import com.theadditya.hanky.ui.components.HankyAlertDialog
import com.theadditya.hanky.ui.components.HankyButton
import com.theadditya.hanky.ui.components.HankyCard
import com.theadditya.hanky.ui.components.HankyEaseOut
import com.theadditya.hanky.ui.components.HankyModalBottomSheet
import com.theadditya.hanky.ui.components.HankySettingRow
import com.theadditya.hanky.ui.components.HankySheetHeader
import com.theadditya.hanky.ui.components.build3DBevelBorderBrush
import com.theadditya.hanky.ui.components.hankyAmbientBackground
import com.theadditya.hanky.ui.components.hankyInteractive
import com.theadditya.hanky.ui.components.resolve3DShadowColor
import com.theadditya.hanky.ui.theme.*
import com.theadditya.hanky.util.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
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
    var showPermissionsSheet by remember { mutableStateOf(false) }

    var hasUsageAccess by remember { mutableStateOf(true) }
    var hasPhonePermission by remember { mutableStateOf(true) }

    val phonePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPhonePermission = granted
    }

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

    LaunchedEffect(Unit) {
        val (usage, phone) = withContext(Dispatchers.IO) {
            PermissionUtils.hasUsageAccess(context) to PermissionUtils.hasPhonePermission(context)
        }
        hasUsageAccess = usage
        hasPhonePermission = phone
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
        runCatching { connectivityManager?.registerNetworkCallback(request, networkCallback) }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    val (usage, phone) = withContext(Dispatchers.IO) {
                        PermissionUtils.hasUsageAccess(context) to PermissionUtils.hasPhonePermission(context)
                    }
                    hasUsageAccess = usage
                    hasPhonePermission = phone
                }
                val active = connectivityManager?.activeNetwork
                isNetworkConnected = active != null &&
                    connectivityManager.getNetworkCapabilities(active)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val activity = activityState
    if (activity == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = AccentOrange)
        }
        return
    }

    var currentTodayDate by remember {
        mutableStateOf(HankyRepository.getTodayDateString())
    }
    LaunchedEffect(activity.id) {
        while (true) {
            currentTodayDate = HankyRepository.getTodayDateString()
            delay(5_000L)
        }
    }

    val isLockedIncomplete = activity.isExpiredForDate(currentTodayDate)

    LaunchedEffect(isLockedIncomplete, activity.id) {
        if (isLockedIncomplete) {
            if (focusState is FocusForegroundService.FocusState.Running &&
                (focusState as FocusForegroundService.FocusState.Running).activityId == activityId
            ) {
                FocusForegroundService.stopFocus(context)
            }
            repo.finalizePastDaysIfNeeded()
        }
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

    LaunchedEffect(isNetworkConnected, isPaused, isRunningThisActivity) {
        if (activity.requiresOffline && isNetworkConnected && !isPaused && isRunningThisActivity) {
            FocusForegroundService.pauseFocus(context)
        }
    }

    val missingPermissionsCount = (if (!hasUsageAccess) 1 else 0) + (if (!hasPhonePermission) 1 else 0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .hankyAmbientBackground()
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Bar
        val topColors = LocalHankyColors.current
        val iconBtnShape = RoundedCornerShape(11.dp)
        val iconBtnShadow = resolve3DShadowColor(topColors)
        val iconRimBrush = remember(topColors) { build3DBevelBorderBrush(topColors) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shadow(
                        elevation = 3.dp,
                        shape = iconBtnShape,
                        clip = false,
                        ambientColor = iconBtnShadow,
                        spotColor = iconBtnShadow
                    )
                    .hankyInteractive(
                        cornerRadius = 11.dp,
                        pressScale = 0.92f,
                        onClick = onBack
                    )
                    .background(SurfaceDark)
                    .border(BorderStroke(Card3DTokens.BorderWidth, iconRimBrush), iconBtnShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = HankyIconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = activity.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(NeoInset.copy(alpha = 0.50f))
                        .border(0.75.dp, DividerColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = activity.category,
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Text("·", fontSize = 11.5.sp, color = TextMuted)
                    Icon(
                        imageVector = if (activity.requiresOffline) Icons.Default.WifiOff else Icons.Default.Wifi,
                        contentDescription = null,
                        tint = HankyIconTint,
                        modifier = Modifier.size(11.5.dp)
                    )
                    Text(
                        text = if (activity.requiresOffline) "Strict Offline" else "Online Allowed",
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (!isLockedIncomplete && !activity.isCompleted) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .shadow(
                            elevation = 3.dp,
                            shape = iconBtnShape,
                            clip = false,
                            ambientColor = iconBtnShadow,
                            spotColor = iconBtnShadow
                        )
                        .hankyInteractive(
                            cornerRadius = 11.dp,
                            pressScale = 0.92f,
                            onClick = { showSurrenderDialog = true }
                        )
                        .background(SurfaceDark)
                        .border(BorderStroke(Card3DTokens.BorderWidth, iconRimBrush), iconBtnShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Flag,
                        contentDescription = "End Session",
                        tint = AccentRed.copy(alpha = 0.85f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(38.dp))
            }
        }

        val isActivelyRunning = isStarted && !isPaused && !isFinishedEligible && !isLockedIncomplete && !activity.isCompleted
        val activePulse = if (isActivelyRunning) {
            val pulseTransition = rememberInfiniteTransition(label = "focusActivePulse")
            pulseTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "focusPulseFactor"
            ).value
        } else 0f

        // Center Workspace
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .drawBehind {
                    val center = Offset(size.width / 2f, size.height * 0.45f)
                    drawCircle(
                        color = topColors.primary.copy(alpha = if (topColors.isDark) 0.08f else 0.06f),
                        radius = 152.dp.toPx(),
                        center = center,
                        style = Stroke(width = 0.85.dp.toPx())
                    )
                    drawCircle(
                        color = topColors.secondary.copy(alpha = if (topColors.isDark) 0.05f else 0.04f),
                        radius = 186.dp.toPx(),
                        center = center,
                        style = Stroke(width = 0.75.dp.toPx())
                    )
                }
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
            // Single Compact Permissions Pill (only if missing & not started)
            if (missingPermissionsCount > 0 && !isStarted && !isLockedIncomplete && !activity.isCompleted) {
                Row(
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .hankyInteractive(cornerRadius = 20.dp) { showPermissionsSheet = true }
                        .background(AccentOrange.copy(alpha = 0.12f))
                        .border(1.dp, AccentOrange.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Security,
                        contentDescription = null,
                        tint = HankyIconTint,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$missingPermissionsCount permission${if (missingPermissionsCount > 1) "s" else ""} needed · Tap to fix",
                        color = AccentOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Strict Offline Gate Banner (when active internet blocks starting/resuming)
            if (!isLockedIncomplete && !activity.isCompleted && activity.requiresOffline && isNetworkConnected) {
                HankyCard(
                    containerColor = AccentRed.copy(alpha = 0.1f),
                    borderColor = AccentRed.copy(alpha = 0.35f),
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = AccentRed, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Turn off Wi-Fi & Data",
                                fontWeight = FontWeight.SemiBold,
                                color = AccentRed,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = if (isStarted) "Paused until internet is disconnected." else "Required before you can start.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        TextButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                        }) {
                            Text("Settings", color = AccentRed, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                        }
                    }
                }
            }

            if (penaltySec > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AccentRed.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = AccentRed, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+${penaltySec / 60}m penalty added",
                        color = AccentRed,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    )
                }
            }

            // Isolated Timer Ring & Tabular Numerals
            FocusTimerDisplay(
                progressFraction = progressFraction,
                timeFormatted = timeFormatted,
                isFinishedEligible = isFinishedEligible,
                isActivelyRunning = isActivelyRunning,
                breathFactor = activePulse
            )

            Spacer(modifier = Modifier.height(18.dp))

            val statusLabel = when {
                isLockedIncomplete -> "Day ended · Incomplete"
                activity.isCompleted -> "Completed"
                isFinishedEligible -> "Ready to finish"
                isPaused -> "Paused"
                isStarted -> "Focusing"
                isOfflineGated -> "Disconnect internet to start"
                else -> "Ready"
            }
            val statusDotColor = when {
                isLockedIncomplete || isOfflineGated -> AccentRed
                isFinishedEligible || activity.isCompleted -> AccentGreen
                isActivelyRunning -> AccentOrange
                isPaused -> TextMuted
                else -> topColors.primary.copy(alpha = 0.65f)
            }
            val statusTextColor = when {
                isLockedIncomplete -> AccentRed
                isFinishedEligible || activity.isCompleted -> AccentGreen
                else -> TextSecondary
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(NeoInset.copy(alpha = 0.55f))
                    .border(0.75.dp, DividerColor.copy(alpha = 0.60f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .graphicsLayer {
                            alpha = if (isActivelyRunning) 0.45f + 0.55f * activePulse else 1f
                        }
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AnimatedContent(
                    targetState = statusLabel,
                    transitionSpec = {
                        (slideInVertically(tween(180, easing = HankyEaseOut)) { it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(tween(130)) { -it / 3 } + fadeOut(tween(130)))
                    },
                    label = "focusStatusText"
                ) { text ->
                    Text(
                        text = text,
                        color = statusTextColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${elapsedSec / 60}m focused · ${totalRequiredSec / 60}m goal",
                color = TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        // Bottom Controls
        val controlMode = when {
            isLockedIncomplete -> 0
            activity.isCompleted -> 1
            !isStarted -> 2
            else -> 3
        }
        AnimatedContent(
            targetState = controlMode,
            transitionSpec = {
                (fadeIn(tween(220, easing = HankyEaseOut)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220, easing = HankyEaseOut))) togetherWith
                    fadeOut(tween(150))
            },
            modifier = Modifier.fillMaxWidth(),
            label = "focusBottomControls"
        ) { mode ->
            when (mode) {
                0 -> {
                    HankyCard(
                        containerColor = AccentRed.copy(alpha = 0.1f),
                        borderColor = AccentRed.copy(alpha = 0.35f),
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = AccentRed)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Incomplete · Day Closed",
                                    fontWeight = FontWeight.SemiBold,
                                    color = AccentRed,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Past-day tasks cannot be resumed or completed after 12:00 AM.",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                1 -> {
                    HankyButton(
                        onClick = onBack,
                        containerColor = AccentGreen,
                        contentColor = OnAccentGreen,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Completed · Back to Today", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
                2 -> {
                    HankyButton(
                        onClick = {
                            if (!isOfflineGated) {
                                FocusForegroundService.startFocus(context, activity.id)
                            }
                        },
                        enabled = !isOfflineGated,
                        containerColor = AccentOrange,
                        contentColor = OnNeoPrimary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isOfflineGated) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Turn Off Internet to Start", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Start Focus", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                else -> {
                    val canResume = !activity.requiresOffline || !isNetworkConnected
                    val pauseResumeEnabled = if (isPaused) canResume else true

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HankyButton(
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
                            containerColor = SurfaceDark,
                            contentColor = if (pauseResumeEnabled) TextPrimary else TextMuted,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = when {
                                    isPaused && !canResume -> Icons.Default.WifiOff
                                    isPaused -> Icons.Default.PlayArrow
                                    else -> Icons.Default.Pause
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isPaused && !canResume -> "Offline Req."
                                    isPaused -> "Resume"
                                    else -> "Pause"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp
                            )
                        }

                        HankyButton(
                            onClick = {
                                if (isFinishedEligible && !isLockedIncomplete) {
                                    scope.launch {
                                        FocusForegroundService.stopFocus(context)
                                        repo.updateProgress(activity.id, elapsedSec, penaltySec)
                                        val ok = repo.markCompleted(activity.id)
                                        if (ok) {
                                            onBack()
                                        }
                                    }
                                }
                            },
                            enabled = isFinishedEligible && !isLockedIncomplete,
                            containerColor = AccentGreen,
                            contentColor = OnAccentGreen,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (!isFinishedEligible) {
                                Icon(Icons.Default.Lock, contentDescription = "Locked", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Locked", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            } else {
                                Icon(Icons.Default.Check, contentDescription = "Finish", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Finish", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPermissionsSheet) {
        HankyModalBottomSheet(
            onDismissRequest = { showPermissionsSheet = false },
            containerColor = SurfaceDark,
            dragHandle = { BottomSheetDefaults.DragHandle(color = DividerColor) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                HankySheetHeader(
                    title = "Focus Permissions",
                    subtitle = "Enable these for distraction tracking and call auto-pause",
                    onDismiss = { showPermissionsSheet = false }
                )

                HankyCard(cornerRadius = 16.dp) {
                    if (!hasUsageAccess) {
                        HankySettingRow(
                            icon = Icons.Default.Security,
                            iconTint = HankyIconTint,
                            title = "Usage Access",
                            subtitle = "Detects distraction apps during focus",
                            trailingContent = {
                                TextButton(onClick = {
                                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                }) {
                                    Text("Grant", color = AccentOrange, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        )
                    }
                    if (!hasUsageAccess && !hasPhonePermission) {
                        HorizontalDivider(color = DividerColor)
                    }
                    if (!hasPhonePermission) {
                        HankySettingRow(
                            icon = Icons.Default.Phone,
                            iconTint = HankyIconTint,
                            title = "Phone Call Auto-Pause",
                            subtitle = "Pauses timer automatically during calls",
                            trailingContent = {
                                TextButton(onClick = {
                                    phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                }) {
                                    Text("Allow", color = AccentOrange, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSurrenderDialog) {
        HankyAlertDialog(
            onDismissRequest = { showSurrenderDialog = false },
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "End session early?",
                    fontWeight = FontWeight.Bold,
                    color = AccentRed,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Ending before completion will reset your current streak to 0. Are you sure you want to stop?",
                    color = TextSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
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
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed, contentColor = OnAccentRed)
                ) {
                    Text("End & Reset Streak", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSurrenderDialog = false }) {
                    Text("Keep Going", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun FocusTimerDisplay(
    progressFraction: Float,
    timeFormatted: String,
    isFinishedEligible: Boolean,
    isActivelyRunning: Boolean,
    breathFactor: Float
) {
    val hankyColors = LocalHankyColors.current
    val animatedSweepState = animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 450, easing = HankyEaseOut),
        label = "focusRingProgress"
    )
    val ringTrackColor = NeoInset
    val ringBorderColor = DividerColor.copy(alpha = 0.45f)
    val activeGradient = remember(isFinishedEligible, hankyColors) {
        if (isFinishedEligible) {
            Brush.sweepGradient(listOf(hankyColors.successTone, hankyColors.secondary, hankyColors.successTone))
        } else {
            val stops = hankyColors.brandGradientColors
            Brush.sweepGradient(stops + stops.first())
        }
    }
    val ambientHalo = remember(isFinishedEligible, hankyColors) {
        val glowTint = if (isFinishedEligible) hankyColors.successTone else hankyColors.primary
        val alpha = if (hankyColors.isDark) 0.22f else 0.14f
        Brush.radialGradient(
            colors = listOf(
                glowTint.copy(alpha = alpha),
                hankyColors.secondary.copy(alpha = alpha * 0.48f),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = Modifier.size(258.dp),
        contentAlignment = Alignment.Center
    ) {
        // State-gated breathing ambient halo (GPU-only graphicsLayer, zero text/ring recomposition)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (isActivelyRunning) {
                        val s = 0.97f + 0.04f * breathFactor
                        scaleX = s
                        scaleY = s
                        alpha = 0.78f + 0.22f * breathFactor
                    }
                }
                .clip(CircleShape)
                .background(ambientHalo)
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            val strokeW = 12.dp.toPx()
            val outerBorderW = 1.dp.toPx()
            val ringRadius = (size.minDimension - strokeW) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = ringBorderColor,
                radius = ringRadius + strokeW / 2f,
                style = Stroke(width = outerBorderW)
            )
            // Precision inner guide ring + 12 subtle dial ticks
            val innerGuideRadius = ringRadius - strokeW * 0.95f
            drawCircle(
                color = hankyColors.primary.copy(alpha = if (hankyColors.isDark) 0.14f else 0.10f),
                radius = innerGuideRadius,
                style = Stroke(width = 0.85.dp.toPx())
            )
            for (i in 0 until 12) {
                val angleRad = Math.toRadians((i * 30.0) - 90.0)
                val isMajor = i % 3 == 0
                val tickOuter = innerGuideRadius - 2.dp.toPx()
                val tickInner = tickOuter - (if (isMajor) 5.dp.toPx() else 2.5.dp.toPx())
                drawLine(
                    color = hankyColors.primary.copy(alpha = if (isMajor) 0.30f else 0.14f),
                    start = Offset(
                        x = center.x + tickInner * cos(angleRad).toFloat(),
                        y = center.y + tickInner * sin(angleRad).toFloat()
                    ),
                    end = Offset(
                        x = center.x + tickOuter * cos(angleRad).toFloat(),
                        y = center.y + tickOuter * sin(angleRad).toFloat()
                    ),
                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawArc(
                color = ringTrackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            val sweep = animatedSweepState.value
            if (sweep > 0f) {
                val glowTint = if (isFinishedEligible) hankyColors.successTone else hankyColors.primary
                val pulseMult = if (isActivelyRunning) 0.80f + 0.20f * breathFactor else 0.72f
                val baseGlowAlpha = (if (hankyColors.isDark) 0.22f else 0.14f) * pulseMult
                // Smooth multi-step feathered arc bloom (zero hard edges)
                drawArc(
                    color = glowTint.copy(alpha = baseGlowAlpha * 0.28f),
                    startAngle = -90f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    style = Stroke(width = strokeW * 2.1f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = glowTint.copy(alpha = baseGlowAlpha * 0.55f),
                    startAngle = -90f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    style = Stroke(width = strokeW * 1.6f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = glowTint.copy(alpha = baseGlowAlpha),
                    startAngle = -90f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    style = Stroke(width = strokeW * 1.25f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = activeGradient,
                    startAngle = -90f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                // Crisp specular highlight arc for 3D depth
                drawArc(
                    color = Color.White.copy(alpha = if (hankyColors.isDark) 0.18f else 0.32f),
                    startAngle = -90f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    style = Stroke(width = strokeW * 0.24f, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = timeFormatted,
                fontSize = 38.sp,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraBold,
                color = if (isFinishedEligible) AccentGreen else TextPrimary,
                letterSpacing = (-0.6).sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${(progressFraction * 100).toInt()}% complete",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isFinishedEligible) AccentGreen else TextSecondary
            )
        }
    }
}
