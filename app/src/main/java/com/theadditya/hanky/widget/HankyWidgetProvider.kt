package com.theadditya.hanky.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.MainActivity
import com.theadditya.hanky.R
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.service.FocusForegroundService
import com.theadditya.hanky.util.ActiveHoursCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class HankyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_WIDGET) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, HankyWidgetProvider::class.java))
            for (id in ids) {
                updateAppWidget(context, appWidgetManager, id)
            }
        }
    }

    companion object {
        const val ACTION_UPDATE_WIDGET = "com.theadditya.hanky.ACTION_UPDATE_WIDGET"

        fun updateAllWidgets(context: Context) {
            val intent = Intent(context, HankyWidgetProvider::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            context.sendBroadcast(intent)
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = HankyApplication.instance.repository
                    val today = HankyRepository.getTodayDateString()
                    val tasks = repo.getActivitiesForDateSync(today)
                    val streak = repo.preferences.currentStreak.first()
                    val focusState = FocusForegroundService.serviceState.value

                    val views = RemoteViews(context.packageName, R.layout.widget_hanky)

                    // 1. Streak & App Title
                    views.setTextViewText(R.id.tv_widget_streak, "Hanky • $streak Days Streak")

                    // 2. Active Waking Hours Remaining
                    val prefs = repo.preferences
                    val activeHours = ActiveHoursCalculator.calculate(
                        wakeHour = prefs.cachedWakeHour,
                        wakeMinute = prefs.cachedWakeMinute,
                        bedtimeHour = prefs.cachedBedtimeHour,
                        bedtimeMinute = prefs.cachedBedtimeMinute
                    )
                    views.setTextViewText(R.id.tv_widget_waking_hours, activeHours.shortDisplayText)

                    // 3. Current Focus Session Card
                    if (focusState is FocusForegroundService.FocusState.Running) {
                        views.setTextViewText(R.id.tv_widget_task_title, focusState.title)
                        val remMin = focusState.remainingSeconds / 60
                        val remSec = focusState.remainingSeconds % 60
                        val statusPrefix = if (focusState.isPaused) "PAUSED" else "FOCUSING"
                        views.setTextViewText(
                            R.id.tv_widget_task_status,
                            "● $statusPrefix: %02d:%02d remaining".format(remMin, remSec)
                        )
                        views.setTextColor(
                            R.id.tv_widget_task_status,
                            if (focusState.isPaused) ContextCompat.getColor(context, R.color.widget_accent_orange)
                            else ContextCompat.getColor(context, R.color.widget_accent_green)
                        )
                        views.setTextViewText(R.id.btn_widget_action, if (focusState.isPaused) "Resume" else "View")
                    } else if (tasks.isNotEmpty()) {
                        val pendingTask = tasks.firstOrNull { !it.isCompleted } ?: tasks.first()
                        views.setTextViewText(R.id.tv_widget_task_title, pendingTask.title)
                        val targetMin = pendingTask.targetSeconds / 60
                        views.setTextViewText(
                            R.id.tv_widget_task_status,
                            if (pendingTask.isCompleted) "Completed! (${targetMin}m goal)"
                            else "Ready: ${targetMin}m goal • Tap to start"
                        )
                        views.setTextColor(
                            R.id.tv_widget_task_status,
                            if (pendingTask.isCompleted) ContextCompat.getColor(context, R.color.widget_accent_green)
                            else ContextCompat.getColor(context, R.color.widget_text_secondary)
                        )
                        views.setTextViewText(R.id.btn_widget_action, if (pendingTask.isCompleted) "Done" else "Start")
                    } else {
                        views.setTextViewText(R.id.tv_widget_task_title, "No Tasks Added Today")
                        views.setTextViewText(R.id.tv_widget_task_status, "Tap to add your daily commitment")
                        views.setTextColor(
                            R.id.tv_widget_task_status,
                            ContextCompat.getColor(context, R.color.widget_text_secondary)
                        )
                        views.setTextViewText(R.id.btn_widget_action, "Add")
                    }

                    // 4. Daily Progress toward 80% streak threshold
                    val totalTarget = tasks.sumOf { it.totalRequiredSeconds }
                    val totalElapsed = tasks.sumOf { it.elapsedSeconds }
                    val completionPct = if (totalTarget > 0) {
                        ((totalElapsed.toDouble() / totalTarget.toDouble()) * 100).toInt()
                    } else 0

                    val targetHours = totalTarget / 3600
                    val targetMins = (totalTarget % 3600) / 60
                    val elapsedHours = totalElapsed / 3600
                    val elapsedMins = (totalElapsed % 3600) / 60

                    views.setTextViewText(
                        R.id.tv_widget_daily_progress,
                        "Today: ${elapsedHours}h %02dm / ${targetHours}h %02dm".format(elapsedMins, targetMins)
                    )

                    views.setProgressBar(R.id.pb_widget_daily, 100, completionPct.coerceIn(0, 100), false)

                    if (completionPct >= 80) {
                        views.setTextViewText(R.id.tv_widget_streak_status, "$completionPct% (Streak Maintained!)")
                        views.setTextColor(
                            R.id.tv_widget_streak_status,
                            ContextCompat.getColor(context, R.color.widget_accent_green)
                        )
                    } else {
                        views.setTextViewText(R.id.tv_widget_streak_status, "$completionPct% (80% goal)")
                        views.setTextColor(
                            R.id.tv_widget_streak_status,
                            ContextCompat.getColor(context, R.color.widget_accent_orange)
                        )
                    }

                    // 5. Open App On Click
                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val pendingIntent = PendingIntent.getActivity(
                        context,
                        appWidgetId,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                    views.setOnClickPendingIntent(R.id.btn_widget_action, pendingIntent)
                    views.setOnClickPendingIntent(R.id.layout_current_session, pendingIntent)

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
