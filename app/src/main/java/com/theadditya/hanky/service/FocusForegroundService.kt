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
import com.theadditya.hanky.data.model.ActivityEntity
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
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_PAUSE
            }
            context.startService(intent)
        }

        fun resumeFocus(context: Context) {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_RESUME
            }
            context.startService(intent)
        }

        fun stopFocus(context: Context) {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val activityId = intent.getLongExtra(EXTRA_ACTIVITY_ID, -1L)
                if (activityId != -1L) {
                    startTracking(activityId)
                }
            }
            ACTION_PAUSE -> pauseTracking()
            ACTION_RESUME -> resumeTracking()
            ACTION_STOP -> stopTracking()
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
            val activity = repo.getActivityByIdSync(activityId) ?: return@launch
            currentActivity = activity
            isPaused = activity.requiresOffline && isNetworkConnected()
            sessionBaseElapsedSeconds = activity.elapsedSeconds
            sessionStartRealtime = if (isPaused) 0L else SystemClock.elapsedRealtime()

            startForeground(NOTIFICATION_ID, buildOngoingNotification())
            registerCallStateListener()
            updateUiState()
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
        updateNotification()
        InactivityReminderManager.recordActivity(this)
    }

    fun resumeTracking() {
        if (!isPaused) return
        if (currentActivity?.requiresOffline == true && isNetworkConnected()) {
            // Reject resume while online for strict offline activity
            updateUiState()
            updateNotification()
            return
        }
        isPaused = false
        sessionStartRealtime = SystemClock.elapsedRealtime()
        sessionBaseElapsedSeconds = currentActivity?.elapsedSeconds ?: 0L
        updateUiState()
        updateNotification()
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

                            updateUiState()
                            updateNotification()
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
        distractionWatcherJob?.cancel()
        distractionWatcherJob = serviceScope.launch {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return@launch
            val repo = HankyApplication.instance.repository

            while (isActive) {
                delay(1000)
                if (isPaused || currentActivity == null) continue

                val blockedPackages = repo.getBlockedPackageNames().toSet()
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

                    sendPenaltyNotification(act.title, currentForegroundPackage, penaltyMins)
                    updateUiState()
                }
            }
        }
    }

    private fun sendPenaltyNotification(activityTitle: String, packageName: String, penaltyMinutes: Int = 30) {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            2002,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, HankyApplication.PENALTY_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Distraction Detected! (+${penaltyMinutes}m Penalty)")
            .setContentText("You opened $packageName during '$activityTitle'. Task paused and $penaltyMinutes minutes added.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.notify(2002, notification)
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

    private fun updateNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.notify(NOTIFICATION_ID, buildOngoingNotification())
        com.theadditya.hanky.widget.HankyWidgetProvider.updateAllWidgets(this)
    }

    private fun buildOngoingNotification(): Notification {
        val act = currentActivity
        val titleText = if (act != null) {
            if (isPaused) "PAUSED: ${act.title}" else "FOCUSING: ${act.title}"
        } else {
            "Hanky Accountability"
        }

        // Calculate accurate remaining active waking hours
        val prefs = HankyApplication.instance.preferencesManager
        val wakeHour = runCatching { kotlinx.coroutines.runBlocking { prefs.wakeHour.first() } }.getOrDefault(7)
        val bedtimeHour = runCatching { kotlinx.coroutines.runBlocking { prefs.bedtimeHour.first() } }.getOrDefault(23)
        val activeHoursResult = ActiveHoursCalculator.calculate(wakeHour, bedtimeHour)

        val timerText = if (act != null) {
            val remMin = act.remainingSeconds / 60
            val remSec = act.remainingSeconds % 60
            "Session Left: %02d:%02d | %s".format(remMin, remSec, activeHoursResult.displayText)
        } else {
            activeHoursResult.displayText
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, HankyApplication.FOCUS_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(titleText)
            .setContentText(timerText)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterCallStateListener()
        serviceScope.cancel()
        _serviceState.value = FocusState.Idle
    }
}
