package com.theadditya.hanky.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.MainActivity
import com.theadditya.hanky.R
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.util.ActiveHoursCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

class FocusForegroundService : Service() {

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var tickerJob: Job? = null
    private var distractionWatcherJob: Job? = null
    private var blockedPackagesJob: Job? = null

    @Volatile
    private var cachedBlockedPackages: Set<String> = emptySet()

    private var currentActivity: ActivityEntity? = null
    private var isPaused = false

    private var sessionStartRealtime: Long = 0L
    private var sessionBaseElapsedSeconds: Long = 0L

    private var telephonyCallback: Any? = null
    private var phoneStateReceiver: BroadcastReceiver? = null

    sealed class FocusState {
        object Idle : FocusState()
        data class Running(
            val activityId: Long,
            val title: String,
            val elapsedSeconds: Long,
            val remainingSeconds: Long,
            val penaltySeconds: Long,
            val isPaused: Boolean,
            val isEligibleToFinish: Boolean
        ) : FocusState()
    }

    inner class LocalBinder : Binder() {
        fun getService(): FocusForegroundService = this@FocusForegroundService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "ACTION_START"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_ACTIVITY_ID = "EXTRA_ACTIVITY_ID"

        // State flow exposed to UI
        private val _serviceState = MutableStateFlow<FocusState>(FocusState.Idle)
        val serviceState: StateFlow<FocusState> = _serviceState.asStateFlow()

        fun startFocus(context: Context, activityId: Long) {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ACTIVITY_ID, activityId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pauseFocus(context: Context) {
            if (_serviceState.value !is FocusState.Running) return
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_PAUSE
            }
            runCatching { context.startService(intent) }
        }

        fun resumeFocus(context: Context) {
            if (_serviceState.value !is FocusState.Running) return
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_RESUME
            }
            runCatching { context.startService(intent) }
        }

        fun stopFocus(context: Context) {
            if (_serviceState.value !is FocusState.Running) return
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val activityId = intent.getLongExtra(EXTRA_ACTIVITY_ID, -1L)
                if (activityId != -1L) {
                    // Satisfy Android 12+ foreground service requirement synchronously before async DB lookup
                    startForeground(NOTIFICATION_ID, buildOngoingNotification())
                    startTracking(activityId)
                } else {
                    stopSelf()
                }
            }
            ACTION_PAUSE -> {
                if (currentActivity == null) stopSelf() else pauseTracking()
            }
            ACTION_RESUME -> {
                if (currentActivity == null) stopSelf() else resumeTracking()
            }
            ACTION_STOP -> {
                if (currentActivity == null) stopSelf() else stopTracking()
            }
        }
        return START_STICKY
    }

    private fun isNetworkConnected(): Boolean {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun startTracking(activityId: Long) {
        serviceScope.launch {
            // If another activity was tracking, persist it first
            if (currentActivity != null && currentActivity!!.id != activityId) {
                if (!isPaused && sessionStartRealtime > 0L) {
                    val secondsSinceResume = (SystemClock.elapsedRealtime() - sessionStartRealtime) / 1000L
                    val finalElapsed = sessionBaseElapsedSeconds + secondsSinceResume
                    currentActivity = currentActivity!!.copy(elapsedSeconds = finalElapsed)
                }
                persistCurrentProgress()
            }

            val repo = HankyApplication.instance.repository
            val activity = repo.getActivityByIdSync(activityId)
            val today = HankyRepository.getTodayDateString()
            if (activity == null || activity.isCompleted || activity.isExpiredForDate(today)) {
                if (activity != null && activity.date < today && !activity.isCompleted) {
                    val rollover = repo.finalizePastDaysIfNeeded()
                    if (rollover != null && HankyApplication.instance.preferencesManager.cachedIsLoggedIn) {
                        NotificationDispatcher.postDayRolloverSummary(this@FocusForegroundService, rollover)
                    }
                }
                _serviceState.value = FocusState.Idle
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return@launch
            }
            currentActivity = activity
            isPaused = activity.requiresOffline && isNetworkConnected()
            sessionBaseElapsedSeconds = activity.elapsedSeconds
            sessionStartRealtime = if (isPaused) 0L else SystemClock.elapsedRealtime()

            startForeground(NOTIFICATION_ID, buildOngoingNotification())
            registerCallStateListener()
            updateUiState()
            com.theadditya.hanky.widget.HankyWidgetProvider.updateAllWidgets(this@FocusForegroundService)
            startTicker()
            startDistractionWatcher()
            InactivityReminderManager.cancelInactivityAlarm(this@FocusForegroundService)
        }
    }

    fun pauseTracking() {
        if (isPaused) return
        isPaused = true
        if (currentActivity != null && sessionStartRealtime > 0L) {
            val secondsSinceResume = (SystemClock.elapsedRealtime() - sessionStartRealtime) / 1000L
            val finalElapsed = sessionBaseElapsedSeconds + secondsSinceResume
            currentActivity = currentActivity!!.copy(elapsedSeconds = finalElapsed)
            sessionBaseElapsedSeconds = finalElapsed
        }
        persistCurrentProgress()
        updateUiState()
        updateNotification(updateWidget = true)
        InactivityReminderManager.recordActivity(this)
    }

    fun resumeTracking() {
        if (!isPaused) return
        val act = currentActivity
        val today = HankyRepository.getTodayDateString()
        if (act == null || act.isCompleted || act.isExpiredForDate(today)) {
            stopTracking()
            serviceScope.launch(Dispatchers.IO) {
                HankyApplication.instance.repository.finalizePastDaysIfNeeded()
            }
            return
        }
        if (act.requiresOffline && isNetworkConnected()) {
            // Reject resume while online for strict offline activity
            updateUiState()
            updateNotification()
            return
        }
        isPaused = false
        sessionStartRealtime = SystemClock.elapsedRealtime()
        sessionBaseElapsedSeconds = currentActivity?.elapsedSeconds ?: 0L
        updateUiState()
        updateNotification(updateWidget = true)
        InactivityReminderManager.cancelInactivityAlarm(this)
    }

    private fun stopTracking() {
        unregisterCallStateListener()
        if (!isPaused && currentActivity != null && sessionStartRealtime > 0L) {
            val secondsSinceResume = (SystemClock.elapsedRealtime() - sessionStartRealtime) / 1000L
            val finalElapsed = sessionBaseElapsedSeconds + secondsSinceResume
            currentActivity = currentActivity!!.copy(elapsedSeconds = finalElapsed)
        }
        persistCurrentProgress()
        tickerJob?.cancel()
        distractionWatcherJob?.cancel()
        currentActivity = null
        isPaused = false
        sessionStartRealtime = 0L
        sessionBaseElapsedSeconds = 0L
        _serviceState.value = FocusState.Idle
        stopForeground(STOP_FOREGROUND_REMOVE)
        InactivityReminderManager.recordActivity(this)
        com.theadditya.hanky.widget.HankyWidgetProvider.updateAllWidgets(this)
        stopSelf()
    }

    private fun persistCurrentProgress() {
        val act = currentActivity ?: return
        serviceScope.launch(Dispatchers.IO) {
            HankyApplication.instance.repository.updateProgress(
                act.id,
                act.elapsedSeconds,
                act.penaltySeconds
            )
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(500)
                val actSnapshot = currentActivity
                if (actSnapshot != null && actSnapshot.date != HankyRepository.getTodayDateString()) {
                    // Midnight passed: close out yesterday cleanly and prevent Day-2 completion.
                    stopTracking()
                    serviceScope.launch(Dispatchers.IO) {
                        val rollover = HankyApplication.instance.repository.finalizePastDaysIfNeeded()
                        if (rollover != null && HankyApplication.instance.preferencesManager.cachedIsLoggedIn) {
                            NotificationDispatcher.postDayRolloverSummary(this@FocusForegroundService, rollover)
                        }
                    }
                    break
                }
                if (!isPaused && currentActivity != null && sessionStartRealtime > 0L) {
                    // Strictly enforce offline mode: if connection appears, pause immediately
                    if (currentActivity!!.requiresOffline && isNetworkConnected()) {
                        pauseTracking()
                    } else {
                        val secondsSinceResume = (SystemClock.elapsedRealtime() - sessionStartRealtime) / 1000L
                        val newElapsed = sessionBaseElapsedSeconds + secondsSinceResume
                        val act = currentActivity!!
                        if (newElapsed != act.elapsedSeconds) {
                            currentActivity = act.copy(elapsedSeconds = newElapsed)

                            // Persist progress to DB periodically (every 5 seconds)
                            if (newElapsed % 5L == 0L) {
                                persistCurrentProgress()
                            }
                            if (newElapsed % 10L == 0L) {
                                serviceScope.launch(Dispatchers.IO) {
                                    HankyApplication.instance.repository.checkAndNotifyGoal80IfCrossed()
                                }
                            }
                            if (newElapsed % 30L == 0L) {
                                com.theadditya.hanky.widget.HankyWidgetRenderer.updateAllWidgets(this@FocusForegroundService)
                            }

                            updateUiState()
                            updateNotification(updateWidget = newElapsed % 60L == 0L)
                        }
                    }
                }
            }
        }
    }

    private fun registerCallStateListener() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        val telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) {
                        onPhoneCallState(state)
                    }
                }
                telephonyManager.registerTelephonyCallback(mainExecutor, callback)
                telephonyCallback = callback
            } else {
                @Suppress("DEPRECATION")
                val listener = object : android.telephony.PhoneStateListener() {
                    @Deprecated("Deprecated in Java")
                    override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                        onPhoneCallState(state)
                    }
                }
                @Suppress("DEPRECATION")
                telephonyManager.listen(listener, android.telephony.PhoneStateListener.LISTEN_CALL_STATE)
                telephonyCallback = listener
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.action == TelephonyManager.ACTION_PHONE_STATE_CHANGED) {
                        val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                        if (stateStr == TelephonyManager.EXTRA_STATE_RINGING ||
                            stateStr == TelephonyManager.EXTRA_STATE_OFFHOOK
                        ) {
                            pauseTracking()
                        }
                    }
                }
            }
            val filter = IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
            registerReceiver(receiver, filter)
            phoneStateReceiver = receiver
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun unregisterCallStateListener() {
        val telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        if (telephonyManager != null && telephonyCallback != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    telephonyManager.unregisterTelephonyCallback(telephonyCallback as TelephonyCallback)
                } else {
                    @Suppress("DEPRECATION")
                    telephonyManager.listen(telephonyCallback as android.telephony.PhoneStateListener, android.telephony.PhoneStateListener.LISTEN_NONE)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            telephonyCallback = null
        }

        if (phoneStateReceiver != null) {
            try {
                unregisterReceiver(phoneStateReceiver)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            phoneStateReceiver = null
        }
    }

    private fun onPhoneCallState(state: Int) {
        if (state == TelephonyManager.CALL_STATE_RINGING || state == TelephonyManager.CALL_STATE_OFFHOOK) {
            if (!isPaused && currentActivity != null) {
                pauseTracking()
            }
        }
    }

    private fun getForegroundApp(usageStatsManager: UsageStatsManager): String? {
        val endTime = System.currentTimeMillis()
        val startTime = endTime - 60_000L

        var latestEventTime = 0L
        var latestPackage: String? = null

        val events = try {
            usageStatsManager.queryEvents(startTime, endTime)
        } catch (e: Exception) {
            null
        }

        if (events != null) {
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    @Suppress("DEPRECATION")
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
                if (isResumed && event.timeStamp >= latestEventTime) {
                    latestEventTime = event.timeStamp
                    latestPackage = event.packageName
                }
            }
        }

        // Secondary fallback via queryUsageStats
        if (latestPackage == null) {
            val statsList = try {
                usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
            } catch (e: Exception) {
                null
            }
            latestPackage = statsList?.maxByOrNull { it.lastTimeUsed }?.packageName
        }

        return latestPackage
    }

    /**
     * Distraction Detector:
     * Monitors foreground app events. If a blocked package appears:
     * 1. Pauses the session immediately.
     * 2. Automatically adds +30 min (1800 sec) penalty.
     * 3. Sends heads-up alert notification.
     */
    private fun startDistractionWatcher() {
        val repo = HankyApplication.instance.repository
        if (blockedPackagesJob?.isActive != true) {
            blockedPackagesJob = serviceScope.launch(Dispatchers.IO) {
                repo.getBlockedPackageNamesFlow().collect { packages ->
                    cachedBlockedPackages = packages
                }
            }
        }
        distractionWatcherJob?.cancel()
        distractionWatcherJob = serviceScope.launch {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return@launch

            while (isActive) {
                delay(1000)
                if (isPaused || currentActivity == null) continue

                val blockedPackages = cachedBlockedPackages
                if (blockedPackages.isEmpty()) continue

                val currentForegroundPackage = getForegroundApp(usageStatsManager)

                if (currentForegroundPackage != null &&
                    currentForegroundPackage != packageName &&
                    blockedPackages.contains(currentForegroundPackage)
                ) {
                    // INFRACTION DETECTED!
                    pauseTracking()
                    val act = currentActivity!!
                    val penaltyMins = act.penaltyMinutesPerInfraction
                    repo.recordInfraction(act.id, act.title, currentForegroundPackage, penaltyMins)
                    val updatedPenalty = act.penaltySeconds + (penaltyMins.toLong() * 60L)
                    currentActivity = act.copy(penaltySeconds = updatedPenalty)

                    sendPenaltyNotification(act.id, act.title, currentForegroundPackage, penaltyMins, act.requiresOffline)
                    updateUiState()
                }
            }
        }
    }

    private fun resolveAppLabel(pkgName: String): String {
        return try {
            val appInfo = packageManager.getApplicationInfo(pkgName, 0)
            packageManager.getApplicationLabel(appInfo).toString().ifBlank { pkgName }
        } catch (_: Exception) {
            pkgName
        }
    }

    private fun sendPenaltyNotification(
        activityId: Long,
        activityTitle: String,
        packageName: String,
        penaltyMinutes: Int = 30,
        requiresOffline: Boolean = false
    ) {
        val prefs = HankyApplication.instance.preferencesManager
        val persona = prefs.getCurrentNotificationPersona()
        val appLabel = resolveAppLabel(packageName)
        val copy = NotificationCopyRegistry.getPenaltyCopy(
            persona = persona,
            appName = appLabel,
            activityTitle = activityTitle,
            penaltyMinutes = penaltyMinutes
        )

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_NAVIGATE_ACTIVITY_ID, activityId)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            2002,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, HankyApplication.PENALTY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(copy.title)
            .setContentText(copy.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy.body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setGroup("hanky_penalties")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_stat_hanky, "Back to Focus", pendingIntent)

        if (!requiresOffline || !isNetworkConnected()) {
            val resumeIntent = Intent(this, FocusForegroundService::class.java).apply {
                action = ACTION_RESUME
            }
            val resumePendingIntent = PendingIntent.getService(
                this,
                2004,
                resumeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_stat_hanky, "Resume Now", resumePendingIntent)
        }

        val notifId = 2000 + ((System.currentTimeMillis() / 100L) % 900L).toInt()
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.notify(notifId, builder.build())

        NotificationDispatcher.saveNotificationToDb(
            category = NotificationCategory.PENALTY,
            title = copy.title,
            body = copy.body,
            relatedActivityId = activityId
        )

        AlarmSoundController.playTimed(
            context = this,
            kind = AlarmSoundController.ToneKind.NOTIFICATION,
            mode = AlarmSoundController.PlaybackMode.ACTIVE_NOTIFICATION,
            customUriStr = prefs.getCustomNotificationUriNow(),
            durationMs = 5_000L,
            vibrationPattern = longArrayOf(0, 400, 200, 400)
        )
    }

    private fun updateUiState() {
        val act = currentActivity ?: return
        val remaining = act.remainingSeconds
        val eligible = remaining <= 0L

        _serviceState.value = FocusState.Running(
            activityId = act.id,
            title = act.title,
            elapsedSeconds = act.elapsedSeconds,
            remainingSeconds = remaining,
            penaltySeconds = act.penaltySeconds,
            isPaused = isPaused,
            isEligibleToFinish = eligible
        )
    }

    private fun updateNotification(updateWidget: Boolean = false) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.notify(NOTIFICATION_ID, buildOngoingNotification())
        if (updateWidget) {
            com.theadditya.hanky.widget.HankyWidgetProvider.updateAllWidgets(this)
        }
    }

    private fun formatCountdown(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val mins = (safe % 3600L) / 60L
        val secs = safe % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, mins, secs)
        } else {
            "%02d:%02d".format(mins, secs)
        }
    }

    private fun buildOngoingNotification(): Notification {
        val act = currentActivity
        val prefs = HankyApplication.instance.preferencesManager
        val persona = prefs.getCurrentNotificationPersona()
        val offlineBlocked = act != null && isPaused && act.requiresOffline && isNetworkConnected()
        val eligibleToFinish = act != null && act.remainingSeconds <= 0L

        val titleText = if (act != null) {
            NotificationCopyRegistry.getFocusTitle(
                persona = persona,
                activityTitle = act.title,
                isPaused = isPaused,
                isEligibleToFinish = eligibleToFinish,
                isOfflineBlocked = offlineBlocked
            )
        } else {
            "Preparing Focus Session…"
        }

        val activeHoursResult = ActiveHoursCalculator.calculate(
            wakeHour = prefs.cachedWakeHour,
            wakeMinute = prefs.cachedWakeMinute,
            bedtimeHour = prefs.cachedBedtimeHour,
            bedtimeMinute = prefs.cachedBedtimeMinute
        )

        val timerText = when {
            act == null -> activeHoursResult.displayText
            eligibleToFinish -> "Ready to finish! Tap to complete · ${activeHoursResult.shortDisplayText}"
            offlineBlocked -> "Turn off Wi-Fi/Data to resume · ${formatCountdown(act.remainingSeconds)} left"
            else -> "Remaining: ${formatCountdown(act.remainingSeconds)} · ${activeHoursResult.shortDisplayText}"
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (act != null) {
                putExtra(MainActivity.EXTRA_NAVIGATE_ACTIVITY_ID, act.id)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, HankyApplication.FOCUS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(titleText)
            .setContentText(timerText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (act != null) {
            val pct = (act.progressFraction * 100f).toInt().coerceIn(0, 100)
            builder.setProgress(100, pct, false)

            if (isPaused) {
                val resumeIntent = Intent(this, FocusForegroundService::class.java).apply {
                    action = ACTION_RESUME
                }
                val resumePi = PendingIntent.getService(
                    this,
                    1002,
                    resumeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(R.drawable.ic_stat_hanky, "Resume", resumePi)
            } else {
                val pauseIntent = Intent(this, FocusForegroundService::class.java).apply {
                    action = ACTION_PAUSE
                }
                val pausePi = PendingIntent.getService(
                    this,
                    1003,
                    pauseIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(R.drawable.ic_stat_hanky, "Pause", pausePi)
            }
            builder.addAction(R.drawable.ic_stat_hanky, "Open Timer", pendingIntent)
        }

        return builder.build()
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterCallStateListener()
        serviceScope.cancel()
        _serviceState.value = FocusState.Idle
    }
}
