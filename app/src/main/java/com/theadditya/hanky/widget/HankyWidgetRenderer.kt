package com.theadditya.hanky.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.ColorUtils
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.MainActivity
import com.theadditya.hanky.R
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.service.FocusForegroundService
import com.theadditya.hanky.util.ActiveHoursCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object HankyWidgetRenderer {

    const val ACTION_UPDATE_WIDGET = "com.theadditya.hanky.ACTION_UPDATE_WIDGET"
    const val ACTION_WIDGET_START_TASK = "com.theadditya.hanky.ACTION_WIDGET_START_TASK"
    const val ACTION_WIDGET_PAUSE_FOCUS = "com.theadditya.hanky.ACTION_WIDGET_PAUSE_FOCUS"
    const val ACTION_WIDGET_RESUME_FOCUS = "com.theadditya.hanky.ACTION_WIDGET_RESUME_FOCUS"
    const val EXTRA_WIDGET_ACTIVITY_ID = "EXTRA_WIDGET_ACTIVITY_ID"

    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val intent = Intent(appContext, HankyWidgetProvider::class.java).apply {
            action = ACTION_UPDATE_WIDGET
        }
        appContext.sendBroadcast(intent)

        val compactIntent = Intent(appContext, HankyCompactWidgetProvider::class.java).apply {
            action = ACTION_UPDATE_WIDGET
        }
        appContext.sendBroadcast(compactIntent)
    }

    fun handleIncomingAction(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_UPDATE_WIDGET -> refreshBothProviders(context)
            ACTION_WIDGET_START_TASK -> {
                val activityId = intent.getLongExtra(EXTRA_WIDGET_ACTIVITY_ID, -1L)
                if (activityId > 0L) {
                    FocusForegroundService.startFocus(context.applicationContext, activityId)
                }
            }
            ACTION_WIDGET_PAUSE_FOCUS -> {
                FocusForegroundService.pauseFocus(context.applicationContext)
            }
            ACTION_WIDGET_RESUME_FOCUS -> {
                FocusForegroundService.resumeFocus(context.applicationContext)
            }
        }
    }

    fun refreshBothProviders(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val mainIds = manager.getAppWidgetIds(ComponentName(context, HankyWidgetProvider::class.java))
        val compactIds = manager.getAppWidgetIds(ComponentName(context, HankyCompactWidgetProvider::class.java))
        if (mainIds.isNotEmpty()) {
            updateWidgets(context, manager, mainIds, isCompact = false)
        }
        if (compactIds.isNotEmpty()) {
            updateWidgets(context, manager, compactIds, isCompact = true)
        }
    }

    fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        isCompact: Boolean
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext
        widgetScope.launch {
            runCatching {
                val app = HankyApplication.instance
                val repo = app.repository
                val prefs = app.preferencesManager

                val osNight = (appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
                val colors = WidgetThemeResolver.resolve(
                    themeModePreference = prefs.themeModeState.value,
                    colorThemeId = prefs.colorThemeState.value,
                    systemDarkTheme = osNight
                )

                val today = HankyRepository.getTodayDateString()
                val isLoggedIn = prefs.cachedIsLoggedIn
                val tasks = if (isLoggedIn) repo.getActivitiesForDateSync(today) else emptyList()
                val streak = if (isLoggedIn) repo.preferences.currentStreak.first() else 0
                val activeHours = ActiveHoursCalculator.calculate(
                    wakeHour = prefs.cachedWakeHour,
                    wakeMinute = prefs.cachedWakeMinute,
                    bedtimeHour = prefs.cachedBedtimeHour,
                    bedtimeMinute = prefs.cachedBedtimeMinute
                )
                val snapshot = WidgetSnapshotBuilder.build(
                    isLoggedIn = isLoggedIn,
                    streakDays = streak,
                    activeHoursLabel = activeHours.shortDisplayText,
                    tasks = tasks,
                    focusState = FocusForegroundService.serviceState.value
                )

                val topAccentBmp = renderAccentStripBitmap(colors)
                val progressBmp = renderGoalProgressBitmap(
                    pct = snapshot.dailyPct,
                    isGoalMet = snapshot.isGoalMet,
                    colors = colors
                )

                for (widgetId in appWidgetIds) {
                    val views = if (isCompact) {
                        buildCompactRemoteViews(appContext, widgetId, snapshot, colors, topAccentBmp, progressBmp)
                    } else {
                        val minHeightDp = appWidgetManager.getAppWidgetOptions(widgetId)
                            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                        buildStandardRemoteViews(
                            context = appContext,
                            widgetId = widgetId,
                            minHeightDp = minHeightDp,
                            snapshot = snapshot,
                            colors = colors,
                            topAccentBmp = topAccentBmp,
                            progressBmp = progressBmp
                        )
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            }.onFailure { it.printStackTrace() }
        }
    }

    private fun buildStandardRemoteViews(
        context: Context,
        widgetId: Int,
        minHeightDp: Int,
        snapshot: WidgetSnapshot,
        colors: WidgetResolvedColors,
        topAccentBmp: Bitmap,
        progressBmp: Bitmap
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_hanky)

        // Dynamic outer & inner surfaces matching active ColorThemePalette + Light/Dark mode
        views.setInt(R.id.iv_widget_bg_fill, "setColorFilter", colors.background)
        views.setInt(
            R.id.iv_widget_bg_stroke,
            "setColorFilter",
            ColorUtils.setAlphaComponent(colors.primary, if (colors.isDark) 72 else 54)
        )
        views.setImageViewBitmap(R.id.iv_widget_top_bar, topAccentBmp)

        // Header strip
        views.setInt(
            R.id.iv_widget_streak_bg,
            "setColorFilter",
            ColorUtils.setAlphaComponent(colors.primary, if (colors.isDark) 42 else 28)
        )
        views.setTextViewText(R.id.tv_widget_streak, "${snapshot.streakDays}d streak")
        views.setTextColor(R.id.tv_widget_streak, colors.primary)

        views.setTextViewText(R.id.tv_widget_waking_hours, snapshot.activeHoursLabel)
        views.setTextColor(R.id.tv_widget_waking_hours, colors.textSecondary)

        views.setInt(R.id.iv_widget_quick_add_bg, "setColorFilter", colors.neoInset)
        views.setTextColor(R.id.tv_widget_quick_add, colors.primary)

        // Hero task card
        views.setInt(R.id.iv_widget_card_fill, "setColorFilter", colors.cardBackground)
        val cardBorderTint = if (snapshot.isRunningLive) colors.successTone else colors.divider
        views.setInt(
            R.id.iv_widget_card_stroke,
            "setColorFilter",
            ColorUtils.setAlphaComponent(cardBorderTint, if (snapshot.isRunningLive) 160 else 140)
        )

        views.setTextViewText(R.id.tv_widget_task_title, snapshot.primaryTitle)
        views.setTextColor(R.id.tv_widget_task_title, colors.textPrimary)

        val statusColor = when {
            snapshot.isRunningLive || snapshot.isPositiveStatus -> colors.successTone
            snapshot.isPaused -> colors.primary
            else -> colors.textSecondary
        }
        views.setTextViewText(R.id.tv_widget_task_status, snapshot.statusText)
        views.setTextColor(R.id.tv_widget_task_status, statusColor)

        configureCountdown(
            views = views,
            chronometerId = R.id.chr_widget_countdown,
            isRunningLive = snapshot.isRunningLive,
            remainingSeconds = snapshot.remainingSeconds,
            textColor = colors.successTone
        )

        // Action button
        val useSuccessBtn = snapshot.isPositiveStatus || snapshot.actionType == WidgetPrimaryAction.RESUME_FOCUS
        val btnFill = if (useSuccessBtn) colors.successTone else colors.primary
        val btnText = if (useSuccessBtn) colors.onSuccessTone else colors.onPrimary
        views.setInt(R.id.iv_widget_btn_fill, "setColorFilter", btnFill)
        views.setTextViewText(R.id.tv_widget_action_label, snapshot.actionButtonLabel)
        views.setTextColor(R.id.tv_widget_action_label, btnText)

        // Expanded "Up Next Today" section (shown when widget height >= 185dp)
        val showExpanded = minHeightDp >= 185 && snapshot.isLoggedIn && snapshot.upNextTasks.isNotEmpty()
        views.setViewVisibility(R.id.layout_widget_up_next, if (showExpanded) View.VISIBLE else View.GONE)
        views.setTextColor(R.id.tv_widget_up_next_header, colors.textMuted)

        val rowConfigs = listOf(
            Triple(R.id.row_up_next_1, R.id.iv_up_next_bg_1, R.id.tv_up_next_title_1 to R.id.tv_up_next_meta_1),
            Triple(R.id.row_up_next_2, R.id.iv_up_next_bg_2, R.id.tv_up_next_title_2 to R.id.tv_up_next_meta_2),
            Triple(R.id.row_up_next_3, R.id.iv_up_next_bg_3, R.id.tv_up_next_title_3 to R.id.tv_up_next_meta_3)
        )
        rowConfigs.forEachIndexed { idx, (rowId, bgId, textIds) ->
            val item = if (showExpanded) snapshot.upNextTasks.getOrNull(idx) else null
            if (item != null) {
                views.setViewVisibility(rowId, View.VISIBLE)
                views.setInt(bgId, "setColorFilter", colors.neoInset)
                views.setTextViewText(textIds.first, item.title)
                views.setTextColor(textIds.first, colors.textPrimary)
                val meta = if (item.requiresOffline) "${item.durationLabel} · Offline" else item.durationLabel
                views.setTextViewText(textIds.second, meta)
                views.setTextColor(textIds.second, colors.textSecondary)

                val rowIntent = buildMainActivityPendingIntent(
                    context = context,
                    requestCode = widgetId * 20 + 10 + idx,
                    activityId = item.id
                )
                views.setOnClickPendingIntent(rowId, rowIntent)
            } else {
                views.setViewVisibility(rowId, View.GONE)
            }
        }

        // Daily progress footer
        views.setTextViewText(R.id.tv_widget_daily_progress, snapshot.dailyProgressText)
        views.setTextColor(R.id.tv_widget_daily_progress, colors.textSecondary)
        views.setTextViewText(R.id.tv_widget_streak_status, snapshot.goalStatusText)
        views.setTextColor(
            R.id.tv_widget_streak_status,
            if (snapshot.isGoalMet) colors.successTone else colors.primary
        )
        views.setImageViewBitmap(R.id.iv_widget_progress_bar, progressBmp)

        // Tap actions
        val openHomeIntent = buildMainActivityPendingIntent(context, requestCode = widgetId * 20 + 1)
        val openAddIntent = buildMainActivityPendingIntent(context, requestCode = widgetId * 20 + 2, openAddTask = true)
        val openHeroTaskIntent = buildMainActivityPendingIntent(
            context = context,
            requestCode = widgetId * 20 + 3,
            activityId = snapshot.primaryActivityId,
            openAddTask = (snapshot.primaryActivityId == null && snapshot.isLoggedIn)
        )
        val primaryActionIntent = buildActionButtonPendingIntent(
            context = context,
            requestCode = widgetId * 20 + 4,
            action = snapshot.actionType,
            activityId = snapshot.primaryActivityId
        )

        views.setOnClickPendingIntent(R.id.widget_root, openHomeIntent)
        views.setOnClickPendingIntent(R.id.btn_widget_quick_add, openAddIntent)
        views.setOnClickPendingIntent(R.id.layout_current_session, openHeroTaskIntent)
        views.setOnClickPendingIntent(R.id.btn_widget_action_box, primaryActionIntent)

        return views
    }

    private fun buildCompactRemoteViews(
        context: Context,
        widgetId: Int,
        snapshot: WidgetSnapshot,
        colors: WidgetResolvedColors,
        topAccentBmp: Bitmap,
        progressBmp: Bitmap
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_hanky_compact)

        views.setInt(R.id.iv_compact_bg_fill, "setColorFilter", colors.background)
        views.setInt(
            R.id.iv_compact_bg_stroke,
            "setColorFilter",
            ColorUtils.setAlphaComponent(colors.primary, if (colors.isDark) 72 else 54)
        )
        views.setImageViewBitmap(R.id.iv_compact_top_bar, topAccentBmp)

        views.setTextViewText(R.id.tv_compact_streak, "${snapshot.streakDays}d")
        views.setTextColor(R.id.tv_compact_streak, colors.primary)

        views.setTextViewText(R.id.tv_compact_pct, "${snapshot.dailyPct}%")
        views.setTextColor(
            R.id.tv_compact_pct,
            if (snapshot.isGoalMet) colors.successTone else colors.textSecondary
        )

        views.setInt(R.id.iv_compact_quick_add_bg, "setColorFilter", colors.neoInset)
        views.setTextColor(R.id.tv_compact_quick_add, colors.primary)

        views.setTextViewText(R.id.tv_compact_task_title, snapshot.primaryTitle)
        views.setTextColor(R.id.tv_compact_task_title, colors.textPrimary)

        configureCountdown(
            views = views,
            chronometerId = R.id.chr_compact_countdown,
            isRunningLive = snapshot.isRunningLive,
            remainingSeconds = snapshot.remainingSeconds,
            textColor = colors.successTone
        )

        views.setViewVisibility(R.id.tv_compact_status, if (snapshot.isRunningLive) View.GONE else View.VISIBLE)
        views.setTextViewText(R.id.tv_compact_status, snapshot.statusText)
        views.setTextColor(
            R.id.tv_compact_status,
            if (snapshot.isPaused) colors.primary else colors.textSecondary
        )

        views.setImageViewBitmap(R.id.iv_compact_progress_bar, progressBmp)

        val useSuccessBtn = snapshot.isPositiveStatus || snapshot.actionType == WidgetPrimaryAction.RESUME_FOCUS
        views.setInt(R.id.iv_compact_btn_fill, "setColorFilter", if (useSuccessBtn) colors.successTone else colors.primary)
        views.setTextViewText(R.id.tv_compact_action_label, snapshot.actionButtonLabel)
        views.setTextColor(R.id.tv_compact_action_label, if (useSuccessBtn) colors.onSuccessTone else colors.onPrimary)

        val openHomeIntent = buildMainActivityPendingIntent(context, requestCode = 50_000 + widgetId * 10 + 1)
        val openAddIntent = buildMainActivityPendingIntent(context, requestCode = 50_000 + widgetId * 10 + 2, openAddTask = true)
        val openTaskIntent = buildMainActivityPendingIntent(
            context = context,
            requestCode = 50_000 + widgetId * 10 + 3,
            activityId = snapshot.primaryActivityId,
            openAddTask = (snapshot.primaryActivityId == null && snapshot.isLoggedIn)
        )
        val actionIntent = buildActionButtonPendingIntent(
            context = context,
            requestCode = 50_000 + widgetId * 10 + 4,
            action = snapshot.actionType,
            activityId = snapshot.primaryActivityId
        )

        views.setOnClickPendingIntent(R.id.compact_widget_root, openHomeIntent)
        views.setOnClickPendingIntent(R.id.btn_compact_quick_add, openAddIntent)
        views.setOnClickPendingIntent(R.id.layout_compact_task, openTaskIntent)
        views.setOnClickPendingIntent(R.id.btn_compact_action_box, actionIntent)

        return views
    }

    private fun configureCountdown(
        views: RemoteViews,
        chronometerId: Int,
        isRunningLive: Boolean,
        remainingSeconds: Long,
        textColor: Int
    ) {
        if (isRunningLive && remainingSeconds > 0L) {
            views.setViewVisibility(chronometerId, View.VISIBLE)
            views.setTextColor(chronometerId, textColor)
            views.setChronometerCountDown(chronometerId, true)
            views.setChronometer(
                chronometerId,
                SystemClock.elapsedRealtime() + remainingSeconds * 1000L,
                null,
                true
            )
        } else {
            views.setChronometer(chronometerId, SystemClock.elapsedRealtime(), null, false)
            views.setViewVisibility(chronometerId, View.GONE)
        }
    }

    private fun buildMainActivityPendingIntent(
        context: Context,
        requestCode: Int,
        activityId: Long? = null,
        openAddTask: Boolean = false
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (activityId != null && activityId > 0L) {
                putExtra(MainActivity.EXTRA_NAVIGATE_ACTIVITY_ID, activityId)
            }
            if (openAddTask) {
                putExtra(MainActivity.EXTRA_OPEN_ADD_TASK, true)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildActionButtonPendingIntent(
        context: Context,
        requestCode: Int,
        action: WidgetPrimaryAction,
        activityId: Long?
    ): PendingIntent {
        return when (action) {
            WidgetPrimaryAction.START_TASK -> {
                if (activityId != null && activityId > 0L) {
                    val intent = Intent(context, HankyWidgetProvider::class.java).apply {
                        this.action = ACTION_WIDGET_START_TASK
                        putExtra(EXTRA_WIDGET_ACTIVITY_ID, activityId)
                    }
                    PendingIntent.getBroadcast(
                        context,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                } else {
                    buildMainActivityPendingIntent(context, requestCode, openAddTask = true)
                }
            }
            WidgetPrimaryAction.PAUSE_FOCUS -> {
                val intent = Intent(context, HankyWidgetProvider::class.java).apply {
                    this.action = ACTION_WIDGET_PAUSE_FOCUS
                }
                PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
            WidgetPrimaryAction.RESUME_FOCUS -> {
                val intent = Intent(context, HankyWidgetProvider::class.java).apply {
                    this.action = ACTION_WIDGET_RESUME_FOCUS
                }
                PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
            WidgetPrimaryAction.VIEW_FOCUS -> {
                buildMainActivityPendingIntent(context, requestCode, activityId = activityId)
            }
            WidgetPrimaryAction.ADD_TASK -> {
                buildMainActivityPendingIntent(context, requestCode, openAddTask = true)
            }
            WidgetPrimaryAction.SIGN_IN -> {
                buildMainActivityPendingIntent(context, requestCode)
            }
        }
    }

    private fun renderAccentStripBitmap(colors: WidgetResolvedColors): Bitmap {
        val width = 360
        val height = 8
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stops = if (colors.gradientColors.size >= 2) colors.gradientColors else intArrayOf(colors.primary, colors.secondary)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), 0f, stops, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), height / 2f, height / 2f, paint)
        return bmp
    }

    private fun renderGoalProgressBitmap(
        pct: Int,
        isGoalMet: Boolean,
        colors: WidgetResolvedColors
    ): Bitmap {
        val width = 520
        val height = 16
        val radius = height / 2f
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())

        // Track background
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.neoInset
        }
        canvas.drawRoundRect(rect, radius, radius, trackPaint)

        // Progress fill
        val clampedPct = pct.coerceIn(0, 100)
        if (clampedPct > 0) {
            val fillRight = (width * (clampedPct / 100f)).coerceAtLeast(height.toFloat())
            val fillRect = RectF(0f, 0f, fillRight, height.toFloat())
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                if (isGoalMet) {
                    color = colors.successTone
                } else {
                    val stops = if (colors.gradientColors.size >= 2) colors.gradientColors else intArrayOf(colors.primary, colors.secondary)
                    shader = LinearGradient(0f, 0f, width.toFloat(), 0f, stops, null, Shader.TileMode.CLAMP)
                }
            }
            canvas.drawRoundRect(fillRect, radius, radius, fillPaint)
        }

        // Crisp 80% threshold marker tick
        val thresholdX = width * 0.80f
        val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isGoalMet) {
                ColorUtils.setAlphaComponent(colors.onSuccessTone, 175)
            } else {
                ColorUtils.setAlphaComponent(colors.textPrimary, if (colors.isDark) 135 else 110)
            }
            strokeWidth = 3f
        }
        canvas.drawLine(thresholdX, 2f, thresholdX, height - 2f, notchPaint)

        return bmp
    }
}
