package com.theadditya.hanky.widget

import androidx.compose.ui.graphics.toArgb
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.service.FocusForegroundService
import com.theadditya.hanky.ui.theme.ColorThemePalette
import com.theadditya.hanky.ui.theme.buildNeoThemeColors
import com.theadditya.hanky.ui.theme.resolveDarkTheme

data class WidgetResolvedColors(
    val isDark: Boolean,
    val background: Int,
    val cardBackground: Int,
    val cardSelected: Int,
    val neoInset: Int,
    val neoBorder: Int,
    val divider: Int,
    val primary: Int,
    val secondary: Int,
    val tertiary: Int,
    val onPrimary: Int,
    val onGradient: Int,
    val successTone: Int,
    val onSuccessTone: Int,
    val penaltyRed: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val gradientColors: IntArray
)

object WidgetThemeResolver {
    fun resolve(
        themeModePreference: String,
        colorThemeId: String,
        systemDarkTheme: Boolean
    ): WidgetResolvedColors {
        val isDark = resolveDarkTheme(themeModePreference, systemDarkTheme)
        val palette = ColorThemePalette.fromId(colorThemeId)
        val neo = buildNeoThemeColors(isDark = isDark, palette = palette)
        return WidgetResolvedColors(
            isDark = neo.isDark,
            background = neo.background.toArgb(),
            cardBackground = neo.cardBackground.toArgb(),
            cardSelected = neo.cardSelected.toArgb(),
            neoInset = neo.neoInset.toArgb(),
            neoBorder = neo.neoBorder.toArgb(),
            divider = neo.divider.toArgb(),
            primary = neo.primary.toArgb(),
            secondary = neo.secondary.toArgb(),
            tertiary = neo.tertiary.toArgb(),
            onPrimary = neo.onPrimary.toArgb(),
            onGradient = neo.onGradient.toArgb(),
            successTone = neo.successTone.toArgb(),
            onSuccessTone = neo.onSuccessTone.toArgb(),
            penaltyRed = neo.penaltyRed.toArgb(),
            textPrimary = neo.textPrimary.toArgb(),
            textSecondary = neo.textSecondary.toArgb(),
            textMuted = neo.textMuted.toArgb(),
            gradientColors = neo.brandGradientColors.map { it.toArgb() }.toIntArray()
        )
    }
}

enum class WidgetPrimaryAction {
    SIGN_IN,
    ADD_TASK,
    START_TASK,
    PAUSE_FOCUS,
    RESUME_FOCUS,
    VIEW_FOCUS
}

data class WidgetUpNextItem(
    val id: Long,
    val title: String,
    val durationLabel: String,
    val requiresOffline: Boolean
)

data class WidgetSnapshot(
    val isLoggedIn: Boolean,
    val streakDays: Int,
    val activeHoursLabel: String,
    val primaryActivityId: Long?,
    val primaryTitle: String,
    val statusText: String,
    val isRunningLive: Boolean,
    val isPaused: Boolean,
    val isPositiveStatus: Boolean,
    val remainingSeconds: Long,
    val actionButtonLabel: String,
    val actionType: WidgetPrimaryAction,
    val dailyProgressText: String,
    val dailyPct: Int,
    val goalStatusText: String,
    val isGoalMet: Boolean,
    val upNextTasks: List<WidgetUpNextItem>
)

object WidgetSnapshotBuilder {

    fun build(
        isLoggedIn: Boolean,
        streakDays: Int,
        activeHoursLabel: String,
        tasks: List<ActivityEntity>,
        focusState: FocusForegroundService.FocusState
    ): WidgetSnapshot {
        if (!isLoggedIn) {
            return WidgetSnapshot(
                isLoggedIn = false,
                streakDays = 0,
                activeHoursLabel = activeHoursLabel,
                primaryActivityId = null,
                primaryTitle = "Sign in to Hanky",
                statusText = "Tap to open your focus dashboard",
                isRunningLive = false,
                isPaused = false,
                isPositiveStatus = false,
                remainingSeconds = 0L,
                actionButtonLabel = "Open",
                actionType = WidgetPrimaryAction.SIGN_IN,
                dailyProgressText = "Daily goal ready",
                dailyPct = 0,
                goalStatusText = "80% goal",
                isGoalMet = false,
                upNextTasks = emptyList()
            )
        }

        val running = focusState as? FocusForegroundService.FocusState.Running
        val effectiveTasks = if (running != null) {
            tasks.map { act ->
                if (act.id == running.activityId) {
                    act.copy(
                        elapsedSeconds = maxOf(act.elapsedSeconds, running.elapsedSeconds),
                        penaltySeconds = maxOf(act.penaltySeconds, running.penaltySeconds)
                    )
                } else act
            }
        } else {
            tasks
        }

        val totalTarget = effectiveTasks.sumOf { it.totalRequiredSeconds }
        val totalElapsed = effectiveTasks.sumOf { it.elapsedSeconds }
        val completionPct = if (totalTarget > 0L) {
            ((totalElapsed.toDouble() / totalTarget.toDouble()) * 100.0).toInt().coerceAtLeast(0)
        } else 0
        val isGoalMet = totalTarget > 0L && completionPct >= 80

        val targetHours = totalTarget / 3600L
        val targetMins = (totalTarget % 3600L) / 60L
        val elapsedHours = totalElapsed / 3600L
        val elapsedMins = (totalElapsed % 3600L) / 60L
        val dailyProgressText = if (totalTarget > 0L) {
            "${elapsedHours}h %02dm / ${targetHours}h %02dm".format(elapsedMins, targetMins)
        } else {
            "No goals queued yet"
        }
        val goalStatusText = when {
            totalTarget <= 0L -> "0% · 80% goal"
            isGoalMet -> "$completionPct% · Goal met"
            else -> "$completionPct% · 80% goal"
        }

        if (running != null) {
            val activeEntity = effectiveTasks.firstOrNull { it.id == running.activityId }
            val modeTag = if (activeEntity?.requiresOffline == true) "Offline" else "Focus"
            val remMin = running.remainingSeconds / 60L
            val remSec = running.remainingSeconds % 60L
            val statusLine = when {
                running.remainingSeconds <= 0L -> "Goal reached · Tap View to finish"
                running.isPaused -> "Paused · %02d:%02d left · $modeTag".format(remMin, remSec)
                else -> "$modeTag · Live countdown"
            }
            val upNext = effectiveTasks
                .filter { !it.isCompleted && it.id != running.activityId }
                .take(3)
                .map { it.toUpNextItem() }

            return WidgetSnapshot(
                isLoggedIn = true,
                streakDays = streakDays,
                activeHoursLabel = activeHoursLabel,
                primaryActivityId = running.activityId,
                primaryTitle = running.title,
                statusText = statusLine,
                isRunningLive = !running.isPaused && running.remainingSeconds > 0L,
                isPaused = running.isPaused,
                isPositiveStatus = running.remainingSeconds <= 0L,
                remainingSeconds = running.remainingSeconds,
                actionButtonLabel = when {
                    running.remainingSeconds <= 0L -> "Finish"
                    running.isPaused -> "Resume"
                    else -> "Pause"
                },
                actionType = when {
                    running.remainingSeconds <= 0L -> WidgetPrimaryAction.VIEW_FOCUS
                    running.isPaused -> WidgetPrimaryAction.RESUME_FOCUS
                    else -> WidgetPrimaryAction.PAUSE_FOCUS
                },
                dailyProgressText = dailyProgressText,
                dailyPct = completionPct.coerceIn(0, 100),
                goalStatusText = goalStatusText,
                isGoalMet = isGoalMet,
                upNextTasks = upNext
            )
        }

        val pendingTasks = effectiveTasks.filter { !it.isCompleted }
        val nextPending = pendingTasks.firstOrNull()
        if (nextPending != null) {
            val remMins = (nextPending.remainingSeconds / 60L).coerceAtLeast(1L)
            val modeLabel = if (nextPending.requiresOffline) "Offline" else "Online"
            val upNext = pendingTasks.drop(1).take(3).map { it.toUpNextItem() }

            return WidgetSnapshot(
                isLoggedIn = true,
                streakDays = streakDays,
                activeHoursLabel = activeHoursLabel,
                primaryActivityId = nextPending.id,
                primaryTitle = nextPending.title,
                statusText = "${remMins}m left · $modeLabel · ${nextPending.category}",
                isRunningLive = false,
                isPaused = false,
                isPositiveStatus = false,
                remainingSeconds = nextPending.remainingSeconds,
                actionButtonLabel = "Start",
                actionType = WidgetPrimaryAction.START_TASK,
                dailyProgressText = dailyProgressText,
                dailyPct = completionPct.coerceIn(0, 100),
                goalStatusText = goalStatusText,
                isGoalMet = isGoalMet,
                upNextTasks = upNext
            )
        }

        if (effectiveTasks.isNotEmpty()) {
            val completedCount = effectiveTasks.count { it.isCompleted }
            return WidgetSnapshot(
                isLoggedIn = true,
                streakDays = streakDays,
                activeHoursLabel = activeHoursLabel,
                primaryActivityId = effectiveTasks.first().id,
                primaryTitle = "All $completedCount tasks completed",
                statusText = "Tap + to schedule another focus block",
                isRunningLive = false,
                isPaused = false,
                isPositiveStatus = true,
                remainingSeconds = 0L,
                actionButtonLabel = "Add",
                actionType = WidgetPrimaryAction.ADD_TASK,
                dailyProgressText = dailyProgressText,
                dailyPct = completionPct.coerceIn(0, 100),
                goalStatusText = goalStatusText,
                isGoalMet = isGoalMet,
                upNextTasks = emptyList()
            )
        }

        return WidgetSnapshot(
            isLoggedIn = true,
            streakDays = streakDays,
            activeHoursLabel = activeHoursLabel,
            primaryActivityId = null,
            primaryTitle = "No tasks planned today",
            statusText = "Tap + to commit a daily block",
            isRunningLive = false,
            isPaused = false,
            isPositiveStatus = false,
            remainingSeconds = 0L,
            actionButtonLabel = "Add",
            actionType = WidgetPrimaryAction.ADD_TASK,
            dailyProgressText = dailyProgressText,
            dailyPct = 0,
            goalStatusText = goalStatusText,
            isGoalMet = false,
            upNextTasks = emptyList()
        )
    }

    private fun ActivityEntity.toUpNextItem(): WidgetUpNextItem {
        val remMins = (remainingSeconds / 60L).coerceAtLeast(1L)
        return WidgetUpNextItem(
            id = id,
            title = title,
            durationLabel = "${remMins}m",
            requiresOffline = requiresOffline
        )
    }
}
