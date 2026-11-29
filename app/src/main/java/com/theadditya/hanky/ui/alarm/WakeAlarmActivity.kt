package com.theadditya.hanky.ui.alarm

import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.service.AlarmMathChallenge
import com.theadditya.hanky.service.AlarmScheduleCalculator
import com.theadditya.hanky.service.WakeAlarmService
import com.theadditya.hanky.ui.components.HankyButton
import com.theadditya.hanky.ui.components.HankyCard
import com.theadditya.hanky.ui.components.hankyAmbientBackground
import com.theadditya.hanky.ui.theme.HankyTheme
import com.theadditya.hanky.ui.theme.LocalHankyColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full-screen, lockscreen-capable morning alarm interface.
 * Renders over the keyguard, keeps the screen illuminated, intercepts hardware volume keys,
 * and offers Tap-to-Snooze plus Slide / Hold / Math Stop controls.
 */
class WakeAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            HankyTheme {
                WakeAlarmScreen(
                    onSnooze = {
                        WakeAlarmService.snooze(this)
                        finish()
                    },
                    onStop = {
                        WakeAlarmService.stop(this)
                        finish()
                    },
                    onAutoClose = {
                        finish()
                    }
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            val behavior = HankyApplication.instance.preferencesManager.cachedAlarmVolumeButtonBehavior
            when (behavior) {
                "SNOOZE" -> {
                    val state = WakeAlarmService.alarmState.value
                    if (state is WakeAlarmService.WakeAlarmState.Ringing &&
                        AlarmScheduleCalculator.canSnooze(state.snoozeCount, state.maxSnoozes)
                    ) {
                        WakeAlarmService.snooze(this)
                        finish()
                    } else {
                        WakeAlarmService.silence(this)
                    }
                    return true
                }
                "SILENCE" -> {
                    WakeAlarmService.silence(this)
                    return true
                }
                else -> return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}

@Composable
private fun WakeAlarmScreen(
    onSnooze: () -> Unit,
    onStop: () -> Unit,
    onAutoClose: () -> Unit
) {
    val colors = LocalHankyColors.current
    val prefs = HankyApplication.instance.preferencesManager
    val repo = HankyApplication.instance.repository

    val alarmState by WakeAlarmService.alarmState.collectAsState()
    val streak by prefs.currentStreak.collectAsState(initial = prefs.cachedCurrentStreak)

    var sawRinging by remember { mutableStateOf(alarmState is WakeAlarmService.WakeAlarmState.Ringing) }
    LaunchedEffect(alarmState) {
        if (alarmState is WakeAlarmService.WakeAlarmState.Ringing) {
            sawRinging = true
        } else if (sawRinging) {
            onAutoClose()
        } else {
            delay(1_200L)
            if (WakeAlarmService.alarmState.value is WakeAlarmService.WakeAlarmState.Idle) {
                onAutoClose()
            }
        }
    }

    // Prevent hardware/gesture back press from dismissing a ringing morning alarm
    BackHandler(enabled = true) { /* Intentionally blocked */ }

    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    var todayTaskSummary by remember { mutableStateOf("Loading today's targets...") }
    LaunchedEffect(Unit) {
        todayTaskSummary = withContext(Dispatchers.IO) {
            runCatching {
                val tasks = repo.getActivitiesForDateSync(HankyRepository.getTodayDateString())
                val pending = tasks.filter { !it.isCompleted && it.remainingSeconds > 0L }
                when {
                    tasks.isEmpty() -> "No tasks planned yet · Lock in your targets today"
                    pending.isEmpty() -> "All ${tasks.size} planned task(s) completed!"
                    else -> {
                        val mins = (pending.sumOf { it.remainingSeconds } / 60L).coerceAtLeast(1L)
                        val hrs = mins / 60L
                        val rem = mins % 60L
                        val timeStr = if (hrs > 0L) "${hrs}h ${rem}m" else "${rem}m"
                        "${pending.size} task${if (pending.size == 1) "" else "s"} queued · $timeStr planned"
                    }
                }
            }.getOrDefault("Start today with intentional deep work")
        }
    }

    val timeFmt = remember { SimpleDateFormat("h:mm", Locale.getDefault()) }
    val amPmFmt = remember { SimpleDateFormat("a", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()) }
    val dateObj = remember(nowMillis) { Date(nowMillis) }

    val ringing = alarmState as? WakeAlarmService.WakeAlarmState.Ringing
    val statusBadgeText = when {
        ringing == null -> "MORNING ALARM"
        ringing.isTest -> "TEST PREVIEW"
        ringing.snoozeCount > 0 -> "SNOOZE #${ringing.snoozeCount}"
        else -> "MORNING ALARM"
    }

    val pulseTransition = rememberInfiniteTransition(label = "alarmHaloPulse")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hankyAmbientBackground()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Header: Status Pill + Streak Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.primary.copy(alpha = 0.14f))
                        .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = statusBadgeText,
                        color = colors.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                if (streak > 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.surface)
                            .border(1.dp, colors.neoBorder.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${streak}d",
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Center Hero: Pulsing Clock, Prompt & Today's Queue
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(214.dp)
                            .scale(if (ringing?.isSilenced == true) 1f else haloScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        colors.primary.copy(alpha = 0.22f),
                                        colors.secondary.copy(alpha = 0.08f),
                                        colors.background.copy(alpha = 0f)
                                    )
                                )
                            )
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = timeFmt.format(dateObj),
                                color = colors.textPrimary,
                                fontSize = 70.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-2).sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = amPmFmt.format(dateObj).uppercase(),
                                color = colors.primary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                        Text(
                            text = dateFmt.format(dateObj),
                            color = colors.textSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (ringing?.isSilenced == true) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.neoInset)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsOff,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Audio silenced · Tap Snooze or Stop",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = ringing?.title ?: "Good Morning",
                    color = colors.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = ringing?.body ?: "Your rest window is complete.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                HankyCard(
                    cornerRadius = 14.dp,
                    containerColor = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = todayTaskSummary,
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Bottom Action Zone: Snooze + Stop (Slide / Hold / Math)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val canSnooze = ringing == null ||
                    AlarmScheduleCalculator.canSnooze(ringing.snoozeCount, ringing.maxSnoozes)

                if (canSnooze) {
                    val snoozeMin = ringing?.snoozeMinutes ?: prefs.cachedAlarmSnoozeMinutes
                    val remainingLabel = if (ringing != null && ringing.maxSnoozes > 0) {
                        val left = (ringing.maxSnoozes - ringing.snoozeCount).coerceAtLeast(1)
                        " · $left left"
                    } else ""

                    HankyButton(
                        onClick = onSnooze,
                        containerColor = colors.surface,
                        contentColor = colors.textPrimary,
                        borderColor = colors.neoBorder,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Snooze,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Snooze · $snoozeMin min$remainingLabel",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "Final alarm · No snoozes remaining",
                        color = colors.penaltyRed,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                when (ringing?.dismissChallenge ?: WakeAlarmService.DismissChallenge.SLIDE) {
                    WakeAlarmService.DismissChallenge.SLIDE -> {
                        SlideToStopTrack(onStop = onStop)
                    }
                    WakeAlarmService.DismissChallenge.HOLD -> {
                        HoldToStopButton(onStop = onStop)
                    }
                    WakeAlarmService.DismissChallenge.MATH -> {
                        MathChallengeStopCard(onStop = onStop)
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideToStopTrack(onStop: () -> Unit) {
    val colors = LocalHankyColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val trackHeight = 66.dp
    val thumbSize = 54.dp
    val paddingPx = with(density) { 6.dp.toPx() }
    val thumbPx = with(density) { thumbSize.toPx() }

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val maxOffsetPx = (trackWidthPx - thumbPx - paddingPx * 2f).coerceAtLeast(1f)
    val latestMaxOffsetPx by rememberUpdatedState(maxOffsetPx)
    val dragOffset = remember { Animatable(0f) }
    var triggered by remember { mutableStateOf(false) }

    val progress = (dragOffset.value / maxOffsetPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(trackHeight)
            .clip(RoundedCornerShape(34.dp))
            .background(colors.primary.copy(alpha = 0.14f))
            .border(1.5.dp, colors.primary.copy(alpha = 0.48f), RoundedCornerShape(34.dp))
            .onSizeChanged { trackWidthPx = it.width.toFloat() },
        contentAlignment = Alignment.CenterStart
    ) {
        // Progress fill behind thumb
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction = (0.18f + progress * 0.82f).coerceIn(0f, 1f))
                .background(colors.primary.copy(alpha = 0.16f + progress * 0.28f))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.width(34.dp))
            Text(
                text = if (progress > 0.72f) "Release to stop" else "Slide to stop alarm",
                color = colors.textPrimary.copy(alpha = (1f - progress * 0.45f).coerceIn(0.4f, 1f)),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        Box(
            modifier = Modifier
                .padding(start = 6.dp)
                .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(colors.primary)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (triggered) return@detectHorizontalDragGestures
                            val bound = latestMaxOffsetPx
                            scope.launch {
                                if (dragOffset.value >= bound * 0.82f) {
                                    triggered = true
                                    dragOffset.animateTo(bound, tween(100))
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStop()
                                } else {
                                    dragOffset.animateTo(0f, spring())
                                }
                            }
                        },
                        onDragCancel = {
                            if (!triggered) {
                                scope.launch { dragOffset.animateTo(0f, spring()) }
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (triggered) return@detectHorizontalDragGestures
                            change.consume()
                            val bound = latestMaxOffsetPx
                            val next = (dragOffset.value + dragAmount).coerceIn(0f, bound)
                            scope.launch {
                                dragOffset.snapTo(next)
                                if (next >= bound * 0.96f && !triggered) {
                                    triggered = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStop()
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AlarmOff,
                contentDescription = "Stop Alarm",
                tint = colors.onPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun HoldToStopButton(onStop: () -> Unit) {
    val colors = LocalHankyColors.current
    val haptic = LocalHapticFeedback.current
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var triggered by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.primary.copy(alpha = 0.14f))
            .border(1.5.dp, colors.primary.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        if (triggered) return@detectTapGestures
                        val animJob = scope.launch {
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 2_000)
                            )
                            if (!triggered) {
                                triggered = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStop()
                            }
                        }
                        tryAwaitRelease()
                        animJob.cancel()
                        if (!triggered) {
                            scope.launch { progress.animateTo(0f, tween(220)) }
                        }
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction = progress.value.coerceIn(0f, 1f))
                .background(colors.primary)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AlarmOff,
                contentDescription = null,
                tint = if (progress.value > 0.5f) colors.onPrimary else colors.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (progress.value > 0.02f) "Keep holding to stop..." else "Hold 2s to stop alarm",
                color = if (progress.value > 0.5f) colors.onPrimary else colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MathChallengeStopCard(onStop: () -> Unit) {
    val colors = LocalHankyColors.current
    val haptic = LocalHapticFeedback.current
    var promptSeed by remember { mutableIntStateOf(0) }
    val prompt = remember(promptSeed) {
        AlarmMathChallenge.generate(System.nanoTime() + promptSeed)
    }
    var input by remember { mutableStateOf("") }
    var errorShake by remember { mutableStateOf(false) }

    HankyCard(
        cornerRadius = 18.dp,
        containerColor = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SOLVE TO STOP",
                    color = colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                IconButton(
                    onClick = {
                        promptSeed += 1
                        input = ""
                        errorShake = false
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "New Problem",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = prompt.displayText,
                    color = colors.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.neoInset)
                        .border(
                            1.dp,
                            if (errorShake) colors.penaltyRed else colors.neoBorder.copy(alpha = 0.45f),
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = input.ifEmpty { "?" },
                        color = if (input.isEmpty()) colors.textMuted else colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("DEL", "0", "OK")
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (key in row) {
                            val isSubmit = key == "OK"
                            val isDel = key == "DEL"
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSubmit) colors.primary else colors.neoInset
                                    )
                                    .clickable {
                                        errorShake = false
                                        when (key) {
                                            "DEL" -> if (input.isNotEmpty()) input = input.dropLast(1)
                                            "OK" -> {
                                                if (AlarmMathChallenge.isCorrect(prompt, input)) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onStop()
                                                } else {
                                                    errorShake = true
                                                    input = ""
                                                }
                                            }
                                            else -> if (input.length < 4) input += key
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isDel -> Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Backspace",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    isSubmit -> Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Submit",
                                        tint = colors.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    else -> Text(
                                        text = key,
                                        color = colors.textPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
