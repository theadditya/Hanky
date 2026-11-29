package com.theadditya.hanky.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.util.ActiveHoursCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Handles exact 12:00 AM day-end rollover (finalizing incomplete tasks into History
 * and dispatching the Day Rollover Summary notification), plus evening streak-risk
 * and pre-bedtime wind-down checks.
 */
class MidnightRolloverReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MIDNIGHT_ROLLOVER = "com.theadditya.hanky.ACTION_MIDNIGHT_ROLLOVER"
        const val ACTION_STREAK_RISK_CHECK = "com.theadditya.hanky.ACTION_STREAK_RISK_CHECK"
        const val ACTION_WIND_DOWN_CHECK = "com.theadditya.hanky.ACTION_WIND_DOWN_CHECK"

        private const val REQ_MIDNIGHT = 3030
        private const val REQ_RISK = 3031
        private const val REQ_WIND_DOWN = 3032

        fun scheduleAll(context: Context) {
            scheduleMidnightRollover(context)
            scheduleStreakRiskCheck(context)
            scheduleWindDownCheck(context)
        }

        fun scheduleMidnightRollover(context: Context) {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 5)
                set(Calendar.MILLISECOND, 0)
            }
            scheduleAlarm(context, ACTION_MIDNIGHT_ROLLOVER, REQ_MIDNIGHT, cal.timeInMillis)
        }

        fun scheduleStreakRiskCheck(context: Context) {
            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 21)
                set(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis <= now + 60_000L) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            scheduleAlarm(context, ACTION_STREAK_RISK_CHECK, REQ_RISK, cal.timeInMillis)
        }

        fun scheduleWindDownCheck(context: Context) {
            val prefs = HankyApplication.instance.preferencesManager
            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, prefs.cachedBedtimeHour)
                set(Calendar.MINUTE, prefs.cachedBedtimeMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, -20)
            }
            if (cal.timeInMillis <= now + 60_000L) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            scheduleAlarm(context, ACTION_WIND_DOWN_CHECK, REQ_WIND_DOWN, cal.timeInMillis)
        }

        private fun scheduleAlarm(context: Context, action: String, requestCode: Int, triggerAtMillis: Long) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, MidnightRolloverReceiver::class.java).apply {
                this.action = action
            }
            val pi = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            } catch (_: Exception) {
                runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi) }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = HankyApplication.instance
                val repo = app.repository
                val prefs = app.preferencesManager

                when (intent.action) {
                    ACTION_MIDNIGHT_ROLLOVER, Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED -> {
                        scheduleMidnightRollover(context)
                        BedtimeAlarmManager.scheduleWakeAlarm(context)
                        val result = repo.finalizePastDaysIfNeeded()
                        if (result != null && prefs.cachedIsLoggedIn) {
                            NotificationDispatcher.postDayRolloverSummary(context, result)
                        }
                    }
                    ACTION_STREAK_RISK_CHECK -> {
                        scheduleStreakRiskCheck(context)
                        if (!prefs.cachedIsLoggedIn || !prefs.isInactivityReminderEnabledNow()) return@launch
                        val todayTasks = repo.getActivitiesForDateSync(HankyRepository.getTodayDateString())
                        if (todayTasks.isEmpty()) return@launch
                        val totalTarget = todayTasks.sumOf { it.totalRequiredSeconds }
                        val totalElapsed = todayTasks.sumOf { it.elapsedSeconds }
                        val pct = if (totalTarget > 0L) ((totalElapsed.toDouble() / totalTarget.toDouble()) * 100.0).toInt() else 0
                        val unfinished = todayTasks.count { !it.isCompleted && it.remainingSeconds > 0L }
                        if (pct < 80 && unfinished > 0) {
                            val nowCal = Calendar.getInstance()
                            val midnightCal = Calendar.getInstance().apply {
                                add(Calendar.DAY_OF_YEAR, 1)
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                            }
                            val minsLeft = ((midnightCal.timeInMillis - nowCal.timeInMillis) / 60_000L).coerceAtLeast(1L)
                            val hrs = minsLeft / 60L
                            val remMins = minsLeft % 60L
                            val timeText = if (hrs > 0L) "${hrs}h ${remMins}m" else "${remMins}m"
                            NotificationDispatcher.postStreakAtRisk(
                                context = context,
                                currentPct = pct,
                                unfinishedCount = unfinished,
                                timeUntilMidnightText = timeText
                            )
                        }
                    }
                    ACTION_WIND_DOWN_CHECK -> {
                        scheduleWindDownCheck(context)
                        if (!prefs.cachedIsLoggedIn || !prefs.isInactivityReminderEnabledNow()) return@launch
                        val todayTasks = repo.getActivitiesForDateSync(HankyRepository.getTodayDateString())
                        val unfinished = todayTasks.count { !it.isCompleted && it.remainingSeconds > 0L }
                        val bedtimeFormatted = ActiveHoursCalculator.formatTime(prefs.cachedBedtimeHour, prefs.cachedBedtimeMinute)
                        NotificationDispatcher.postBedtimeWindDown(
                            context = context,
                            bedtimeFormatted = bedtimeFormatted,
                            unfinishedCount = unfinished
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
