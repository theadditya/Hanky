package com.theadditya.hanky.service

import android.content.Context
import android.content.SharedPreferences
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

enum class NotificationPersona(
    val id: String,
    val displayName: String,
    val tagline: String
) {
    SHARP_PRO(
        id = "SHARP_PRO",
        displayName = "Sharp Executive",
        tagline = "Crisp, high-agency accountability"
    ),
    WITTY_COACH(
        id = "WITTY_COACH",
        displayName = "Witty Coach",
        tagline = "Clever nudges that keep discipline fun"
    ),
    DRILL_SERGEANT(
        id = "DRILL_SERGEANT",
        displayName = "Zero Excuses",
        tagline = "Direct, high-intensity focus pressure"
    ),
    CALM_MENTOR(
        id = "CALM_MENTOR",
        displayName = "Calm Mentor",
        tagline = "Grounded, mindful momentum check-ins"
    ),
    DYNAMIC_SHUFFLE(
        id = "DYNAMIC_SHUFFLE",
        displayName = "Dynamic Mix",
        tagline = "Rotates freshly across every style"
    );

    companion object {
        fun fromId(id: String?): NotificationPersona {
            return entries.firstOrNull { it.id == id } ?: DYNAMIC_SHUFFLE
        }

        val concreteStyles: List<NotificationPersona> = listOf(
            SHARP_PRO,
            WITTY_COACH,
            DRILL_SERGEANT,
            CALM_MENTOR
        )
    }
}

data class NotificationCopy(
    val title: String,
    val body: String
)

enum class NotificationCategory(val label: String) {
    INACTIVITY("Focus Nudge"),
    ZERO_TASK_PLANNING("Daily Planning"),
    PENALTY("Distraction Guard"),
    WAKE_UP("Morning Wake-Up"),
    STREAK_AT_RISK("Streak Risk"),
    GOAL_80_REACHED("80% Milestone"),
    DAY_ROLLOVER_SUMMARY("Day Rollover"),
    BEDTIME_WIND_DOWN("Wind Down"),
    TASK_COMPLETED("Task Completed"),
    BADGE_UNLOCKED("Badge Unlocked"),
    BADGE_TARGET("Badge Target")
}

/**
 * Curated, non-repetitive, context-aware notification copy.
 * Automatically diversifies across all internal communication styles with persistent
 * rotation tracking so consecutive alerts never lock onto a single style or phrase.
 */
object NotificationCopyRegistry {

    private const val PREFS_NAME = "hanky_notif_rotation"
    private const val KEY_LAST_GLOBAL_PERSONA = "last_global_persona"

    private val inMemoryLastIndex = ConcurrentHashMap<String, Int>()

    @Volatile
    private var persistentPrefs: SharedPreferences? = null

    fun init(context: Context) {
        if (persistentPrefs == null) {
            persistentPrefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun readLastIndex(key: String): Int {
        val prefs = persistentPrefs
        return if (prefs != null) {
            prefs.getInt(key, -1)
        } else {
            inMemoryLastIndex[key] ?: -1
        }
    }

    private fun writeLastIndex(key: String, value: Int) {
        inMemoryLastIndex[key] = value
        persistentPrefs?.edit()?.putInt(key, value)?.apply()
    }

    internal fun nextNonRepeatingIndex(size: Int, lastIndex: Int, seed: Long = System.nanoTime()): Int {
        if (size <= 1) return 0
        val candidate = (abs(seed) % size).toInt()
        return if (candidate == lastIndex) (candidate + 1) % size else candidate
    }

    private fun resolveConcretePersona(
        persona: NotificationPersona,
        categoryKey: String,
        seed: Long
    ): NotificationPersona {
        if (persona != NotificationPersona.DYNAMIC_SHUFFLE) return persona
        val styles = NotificationPersona.concreteStyles
        val catPersonaKey = "persona_$categoryKey"
        val prevCat = readLastIndex(catPersonaKey)
        val prevGlobal = readLastIndex(KEY_LAST_GLOBAL_PERSONA)

        var nextIdx = nextNonRepeatingIndex(styles.size, prevCat, seed)
        if (styles.size > 2 && nextIdx == prevGlobal) {
            nextIdx = (nextIdx + 1) % styles.size
        }
        writeLastIndex(catPersonaKey, nextIdx)
        writeLastIndex(KEY_LAST_GLOBAL_PERSONA, nextIdx)
        return styles[nextIdx]
    }

    private fun <T> pickRotating(
        key: String,
        items: List<T>,
        seed: Long = System.nanoTime()
    ): T {
        val prev = readLastIndex("tpl_$key")
        val next = nextNonRepeatingIndex(items.size, prev, seed)
        writeLastIndex("tpl_$key", next)
        return items[next]
    }

    fun getFocusTitle(
        persona: NotificationPersona = NotificationPersona.DYNAMIC_SHUFFLE,
        activityTitle: String,
        isPaused: Boolean,
        isEligibleToFinish: Boolean,
        isOfflineBlocked: Boolean
    ): String {
        val resolved = if (persona == NotificationPersona.DYNAMIC_SHUFFLE) {
            NotificationPersona.SHARP_PRO
        } else {
            persona
        }
        if (isEligibleToFinish) {
            return when (resolved) {
                NotificationPersona.WITTY_COACH -> "Victory Lap · $activityTitle"
                NotificationPersona.DRILL_SERGEANT -> "Target Cleared · $activityTitle"
                NotificationPersona.CALM_MENTOR -> "Session Complete · $activityTitle"
                else -> "Goal Reached · $activityTitle"
            }
        }
        if (isPaused) {
            val reason = if (isOfflineBlocked) " (Offline Required)" else ""
            return when (resolved) {
                NotificationPersona.DRILL_SERGEANT -> "Hold · $activityTitle$reason"
                else -> "Paused · $activityTitle$reason"
            }
        }
        return when (resolved) {
            NotificationPersona.WITTY_COACH -> "Locked In · $activityTitle"
            NotificationPersona.DRILL_SERGEANT -> "Executing · $activityTitle"
            NotificationPersona.CALM_MENTOR -> "In Flow · $activityTitle"
            else -> "Focusing · $activityTitle"
        }
    }

    fun getInactivityCopy(
        persona: NotificationPersona = NotificationPersona.DYNAMIC_SHUFFLE,
        taskTitle: String,
        unfinishedCount: Int,
        remainingDayText: String,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, NotificationCategory.INACTIVITY.name, seed)
        val tasksWord = if (unfinishedCount == 1) "1 task" else "$unfinishedCount tasks"
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy(
                    "Momentum Check · \"$taskTitle\"",
                    "$tasksWord open today ($remainingDayText). Start a focused block now."
                ),
                NotificationCopy(
                    "Focus Window Open · $tasksWord Left",
                    "\"$taskTitle\" is queued and waiting. Protect today's 80% target."
                ),
                NotificationCopy(
                    "Resume Execution · \"$taskTitle\"",
                    "$remainingDayText — step back into deep work before the hour slips."
                )
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy(
                    "Plot Twist: Your Goals Miss You",
                    "\"$taskTitle\" isn't finishing itself while your phone naps. $tasksWord left."
                ),
                NotificationCopy(
                    "Note From Future You",
                    "$tasksWord still on the board. Knock out \"$taskTitle\" and thank yourself tonight."
                ),
                NotificationCopy(
                    "Idle Hands Alert · \"$taskTitle\"",
                    "Your streak says $remainingDayText is plenty of time for a sprint."
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    "Clock's Ticking — Back on \"$taskTitle\"",
                    "$tasksWord unresolved. $remainingDayText. Lock in immediately."
                ),
                NotificationCopy(
                    "Zero Drift Allowed · $tasksWord Left",
                    "Unworked hours expire at midnight. Open \"$taskTitle\" and execute."
                ),
                NotificationCopy(
                    "Back to Work · \"$taskTitle\"",
                    "No excuses left on the table. $tasksWord waiting — start the timer."
                )
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy(
                    "A Quiet Return to \"$taskTitle\"",
                    "$tasksWord remaining today. Even 15 calm minutes restarts your momentum."
                ),
                NotificationCopy(
                    "Check-In · $remainingDayText",
                    "Ready for a steady focus block on \"$taskTitle\"? One step at a time."
                ),
                NotificationCopy(
                    "Protect Your Day · \"$taskTitle\"",
                    "Step away from distractions for one deliberate session ($tasksWord open)."
                )
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("inactivity_${concrete.id}", pool, seed)
    }

    fun getZeroTaskPlanningCopy(
        persona: NotificationPersona = NotificationPersona.DYNAMIC_SHUFFLE,
        isMorningSlot: Boolean,
        streakDays: Int,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, NotificationCategory.ZERO_TASK_PLANNING.name, seed)
        val streakNote = if (streakDays > 0) "Your ${streakDays}-day streak depends on today's plan." else "Start building your streak today."
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> if (isMorningSlot) listOf(
                NotificationCopy(
                    "Morning Brief · Set Today's Targets",
                    "0 tasks scheduled yet. Lock in your priorities now. $streakNote"
                ),
                NotificationCopy(
                    "Plan Your Day Before It Plans You",
                    "Your task board is empty. Add your first focus target to anchor the day."
                )
            ) else listOf(
                NotificationCopy(
                    "Daylight Check · 0 Tasks Logged",
                    "Add at least one commitment before midnight evaluation. $streakNote"
                ),
                NotificationCopy(
                    "Evening Safeguard · Board Empty",
                    "Plan a focused sprint before day end — empty days reset streaks."
                )
            )
            NotificationPersona.WITTY_COACH -> if (isMorningSlot) listOf(
                NotificationCopy(
                    "Blank Slate Alert",
                    "0 tasks on today's board. Toss a goal in before the day runs off without you."
                ),
                NotificationCopy(
                    "Coffee's Ready — Where's the Plan?",
                    "Give Hanky at least one target to guard today. $streakNote"
                )
            ) else listOf(
                NotificationCopy(
                    "Last Call for Today's Game Plan",
                    "Still 0 tasks logged. Add one quick sprint so midnight doesn't ambush you."
                ),
                NotificationCopy(
                    "Your Task List Looks Lonely",
                    "Zero commitments on deck today. Drop one task in and finish strong."
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    "No Plan = Missed Streak",
                    "0 commitments logged today. Put your targets on the board right now."
                ),
                NotificationCopy(
                    "Empty Board Warning",
                    "Midnight evaluation shows zero mercy for 0-task days. Add your task now."
                )
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy(
                    "Set Your Intention for Today",
                    "Your task list is still open. Choose one meaningful block to focus on. $streakNote"
                ),
                NotificationCopy(
                    "A Moment to Plan",
                    "Even one clear commitment gives your day structure. Ready to add it?"
                )
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("planning_${concrete.id}_$isMorningSlot", pool, seed)
    }

    fun getPenaltyCopy(
        persona: NotificationPersona = NotificationPersona.DYNAMIC_SHUFFLE,
        appName: String,
        activityTitle: String,
        penaltyMinutes: Int,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, NotificationCategory.PENALTY.name, seed)
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy(
                    "Distraction Guard · $appName (+${penaltyMinutes}m)",
                    "\"$activityTitle\" paused. ${penaltyMinutes}m added to your target — return to focus."
                ),
                NotificationCopy(
                    "Session Interrupted by $appName",
                    "+${penaltyMinutes}m accountability penalty applied to \"$activityTitle\"."
                )
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy(
                    "Caught in $appName",
                    "Sneaky detour. \"$activityTitle\" hit pause and picked up a +${penaltyMinutes}m tab."
                ),
                NotificationCopy(
                    "$appName Tax Applied (+${penaltyMinutes}m)",
                    "That scroll just cost ${penaltyMinutes} extra minutes on \"$activityTitle\". Back in?"
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    "Breach Detected: $appName (+${penaltyMinutes}m)",
                    "\"$activityTitle\" halted. +${penaltyMinutes}m penalty locked. Close $appName now."
                ),
                NotificationCopy(
                    "Focus Slip · $appName",
                    "+${penaltyMinutes}m added to \"$activityTitle\". Get back on task."
                )
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy(
                    "Stepped into $appName (+${penaltyMinutes}m)",
                    "\"$activityTitle\" is paused with ${penaltyMinutes}m added. Close the detour and return."
                ),
                NotificationCopy(
                    "Focus Guard · Return When Ready",
                    "$appName paused \"$activityTitle\" (+${penaltyMinutes}m). Take a breath and refocus."
                )
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("penalty_${concrete.id}", pool, seed)
    }

    fun getWakeUpCopy(
        persona: NotificationPersona = NotificationPersona.DYNAMIC_SHUFFLE,
        wakeTimeFormatted: String,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, NotificationCategory.WAKE_UP.name, seed)
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy(
                    "Good Morning · Active Day Starts ($wakeTimeFormatted)",
                    "Sleep schedule complete. Plan your priorities and lock in your streak."
                ),
                NotificationCopy(
                    "Morning Start · $wakeTimeFormatted",
                    "New day, clean slate. Set today's focus blocks early."
                )
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy(
                    "Rise & Conquer · $wakeTimeFormatted",
                    "Sleep window complete. Time to turn focus and discipline into progress."
                ),
                NotificationCopy(
                    "Daylight Calling · $wakeTimeFormatted",
                    "Alarm's up — beat yesterday's score while the morning is still quiet."
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    "Lights On · $wakeTimeFormatted Wake Call",
                    "Rest window is over. Hit the deck, set your targets, and execute today."
                ),
                NotificationCopy(
                    "Wake Call · $wakeTimeFormatted",
                    "Up and moving. Today's clock is running — claim your first block."
                )
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy(
                    "Good Morning · $wakeTimeFormatted",
                    "Your rest window is complete. Begin the day with clarity and steady focus."
                ),
                NotificationCopy(
                    "Fresh Start · $wakeTimeFormatted",
                    "Step into the morning calmly and choose what matters most today."
                )
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("wakeup_${concrete.id}", pool, seed)
    }

    fun getStreakAtRiskCopy(
        persona: NotificationPersona = NotificationPersona.DYNAMIC_SHUFFLE,
        currentPct: Int,
        unfinishedCount: Int,
        timeUntilMidnightText: String,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, NotificationCategory.STREAK_AT_RISK.name, seed)
        val needed = (80 - currentPct).coerceAtLeast(1)
        val tasksWord = if (unfinishedCount == 1) "1 open task" else "$unfinishedCount open tasks"
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy(
                    "Streak at Risk · $currentPct% Done",
                    "You need $needed% more before 12:00 AM ($timeUntilMidnightText left). Unfinished tasks lock at midnight."
                ),
                NotificationCopy(
                    "Midnight Lock Approaching",
                    "$tasksWord remaining ($currentPct% complete). Clear 80% before day end."
                )
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy(
                    "Midnight Pumpkins Incoming ($currentPct%)",
                    "$timeUntilMidnightText until 12 AM locks today's board. Grab $needed% more to keep your streak."
                ),
                NotificationCopy(
                    "Two-Minute Warning for Today",
                    "$tasksWord left and you're at $currentPct%. One late sprint saves the streak."
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    "Streak Danger · $currentPct% Complete",
                    "$timeUntilMidnightText until midnight locks incomplete tasks forever. Close the $needed% gap now."
                ),
                NotificationCopy(
                    "Hold the Line Before 12:00 AM",
                    "$tasksWord unfinished. Below 80% resets your streak to zero. Move."
                )
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy(
                    "Evening Check · $currentPct% Complete",
                    "You have $timeUntilMidnightText before midnight closes today's tasks. A short session reaches 80%."
                ),
                NotificationCopy(
                    "Finish Steady Before Midnight",
                    "$tasksWord open today ($needed% left for your 80% goal). Take one focused block."
                )
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("risk_${concrete.id}", pool, seed)
    }

    fun getGoal80ReachedCopy(
        persona: NotificationPersona = NotificationPersona.DYNAMIC_SHUFFLE,
        completedPct: Int,
        streakDays: Int,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, NotificationCategory.GOAL_80_REACHED.name, seed)
        val streakText = if (streakDays > 0) "${streakDays}-day streak protected." else "Streak milestone unlocked."
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy(
                    "80% Target Cleared ($completedPct%)",
                    "Daily threshold met. $streakText Finish any remaining tasks to close at 100%."
                ),
                NotificationCopy(
                    "Daily Goal Secured · $completedPct%",
                    "You crossed the 80% mark for today. Keep pushing or wrap up cleanly."
                )
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy(
                    "80% Club Unlocked ($completedPct%)",
                    "Midnight can't touch your streak tonight. $streakText"
                ),
                NotificationCopy(
                    "Streak Shield Activated · $completedPct%",
                    "Threshold cleared with authority. Extra minutes from here are pure bonus."
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    "80% Threshold Cleared",
                    "$completedPct% logged. Streak secured — now finish the rest of the board."
                ),
                NotificationCopy(
                    "Standard Met · $completedPct%",
                    "$streakText Don't coast — close out your remaining commitments."
                )
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy(
                    "Daily Goal Met · $completedPct%",
                    "Steady work paid off — your 80% threshold is complete. $streakText"
                ),
                NotificationCopy(
                    "Well Executed Today ($completedPct%)",
                    "You've reached today's 80% benchmark. Carry this calm pace to the finish."
                )
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("goal80_${concrete.id}", pool, seed)
    }

    fun getDayRolloverSummaryCopy(
        persona: NotificationPersona = NotificationPersona.DYNAMIC_SHUFFLE,
        dateLabel: String,
        completionPct: Int,
        incompleteCount: Int,
        isStreakMaintained: Boolean,
        newStreak: Int,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, NotificationCategory.DAY_ROLLOVER_SUMMARY.name, seed)
        val incompleteNote = when (incompleteCount) {
            0 -> "All tasks completed."
            1 -> "1 unfinished task moved to History as Incomplete."
            else -> "$incompleteCount unfinished tasks moved to History as Incomplete."
        }
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy(
                    if (isStreakMaintained) "Day Closed · Streak ${newStreak}d" else "Day Closed · Streak Reset",
                    "$dateLabel ended at $completionPct%. $incompleteNote"
                )
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy(
                    if (isStreakMaintained) "Midnight Verdict: Streak Alive (${newStreak}d)" else "Midnight Verdict: Fresh Reset",
                    "$dateLabel wrapped at $completionPct%. $incompleteNote"
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    if (isStreakMaintained) "Day Finalized · ${newStreak}-Day Streak" else "Day Finalized · Streak Lost",
                    "$dateLabel closed at $completionPct%. $incompleteNote"
                )
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy(
                    if (isStreakMaintained) "Yesterday's Recap · ${newStreak}d Streak" else "Yesterday's Recap · New Day Ahead",
                    "$dateLabel finished at $completionPct%. $incompleteNote"
                )
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("rollover_${concrete.id}_$isStreakMaintained", pool, seed)
    }

    fun getBedtimeWindDownCopy(
        persona: NotificationPersona = NotificationPersona.DYNAMIC_SHUFFLE,
        bedtimeFormatted: String,
        unfinishedCount: Int,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, NotificationCategory.BEDTIME_WIND_DOWN.name, seed)
        val openNote = if (unfinishedCount > 0) "$unfinishedCount task(s) still open before midnight lock." else "Your board is clear for tonight."
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy(
                    "Sleep Window in 20m · $bedtimeFormatted",
                    "Wrap up active focus work soon. $openNote"
                )
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy(
                    "Curfew Alert · $bedtimeFormatted",
                    "Bedtime is 20 minutes out. $openNote"
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    "20m to Lights Out ($bedtimeFormatted)",
                    "Close out or wrap up before sleep window begins. $openNote"
                )
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy(
                    "Winding Down · Bedtime at $bedtimeFormatted",
                    "Prepare to rest in 20 minutes. $openNote"
                )
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("winddown_${concrete.id}", pool, seed)
    }

    fun getTaskCompletedCopy(
        persona: NotificationPersona = NotificationPersona.DYNAMIC_SHUFFLE,
        taskTitle: String,
        elapsedMinutes: Long,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, NotificationCategory.TASK_COMPLETED.name, seed)
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy("Completed · \"$taskTitle\"", "Logged ${elapsedMinutes}m of focused work.")
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy("Checked Off · \"$taskTitle\"", "${elapsedMinutes}m in the bank. Nice work.")
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy("Target Done · \"$taskTitle\"", "${elapsedMinutes}m executed and logged.")
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy("Finished · \"$taskTitle\"", "${elapsedMinutes}m of steady focus completed.")
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("completed_${concrete.id}", pool, seed)
    }

    fun getBadgeUnlockedCopy(
        persona: NotificationPersona,
        badgeTitle: String,
        snapshotText: String,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, "badge_unlocked", seed)
        val detail = if (snapshotText.isNotBlank()) snapshotText else "New milestone archived on your profile."
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy("Badge Unlocked: $badgeTitle", detail),
                NotificationCopy("Earned · $badgeTitle", "$detail Open Profile to inspect it.")
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy("New Trophy · $badgeTitle", "$detail Your focus ledger just leveled up.")
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy("$badgeTitle Secured", "$detail Keep stacking proof, not excuses.")
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy("Milestone Reached · $badgeTitle", "$detail Steady discipline compounds quietly.")
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("badge_unlocked_${concrete.id}", pool, seed)
    }

    fun getBadgeTargetCopy(
        persona: NotificationPersona,
        badgeTitle: String,
        progressLabel: String,
        criteriaHint: String,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, "badge_target", seed)
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy("Next Badge Target: $badgeTitle", "Progress: $progressLabel. $criteriaHint"),
                NotificationCopy("$badgeTitle Within Reach", "Current pace: $progressLabel. Stay locked in.")
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy("Target in Sight: $badgeTitle", "$progressLabel logged so far. $criteriaHint")
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy("Finish $badgeTitle", "Standing at $progressLabel. $criteriaHint")
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy("Badge Check-In · $badgeTitle", "You are at $progressLabel. $criteriaHint")
            )
            NotificationPersona.DYNAMIC_SHUFFLE -> emptyList()
        }
        return pickRotating("badge_target_${concrete.id}", pool, seed)
    }

    /**
     * Returns sample items across all notification types (used for unit verification).
     */
    fun getSampleListForPersona(persona: NotificationPersona): List<Pair<NotificationCategory, NotificationCopy>> {
        val samplePersona = if (persona == NotificationPersona.DYNAMIC_SHUFFLE) {
            NotificationPersona.WITTY_COACH
        } else {
            persona
        }
        return listOf(
            NotificationCategory.INACTIVITY to getInactivityCopy(
                samplePersona,
                taskTitle = "System Architecture",
                unfinishedCount = 3 - 1,
                remainingDayText = "5h 20m left",
                seed = 0L
            ),
            NotificationCategory.ZERO_TASK_PLANNING to getZeroTaskPlanningCopy(
                samplePersona,
                isMorningSlot = true,
                streakDays = 7,
                seed = 0L
            ),
            NotificationCategory.PENALTY to getPenaltyCopy(
                samplePersona,
                appName = "Instagram",
                activityTitle = "System Architecture",
                penaltyMinutes = 30,
                seed = 0L
            ),
            NotificationCategory.WAKE_UP to getWakeUpCopy(
                samplePersona,
                wakeTimeFormatted = "6:00 AM",
                seed = 0L
            ),
            NotificationCategory.STREAK_AT_RISK to getStreakAtRiskCopy(
                samplePersona,
                currentPct = 52,
                unfinishedCount = 2,
                timeUntilMidnightText = "2h 15m",
                seed = 0L
            ),
            NotificationCategory.GOAL_80_REACHED to getGoal80ReachedCopy(
                samplePersona,
                completedPct = 82,
                streakDays = 7,
                seed = 0L
            ),
            NotificationCategory.DAY_ROLLOVER_SUMMARY to getDayRolloverSummaryCopy(
                samplePersona,
                dateLabel = "Yesterday",
                completionPct = 70,
                incompleteCount = 1,
                isStreakMaintained = false,
                newStreak = 0,
                seed = 0L
            ),
            NotificationCategory.BEDTIME_WIND_DOWN to getBedtimeWindDownCopy(
                samplePersona,
                bedtimeFormatted = "12:00 AM",
                unfinishedCount = 1,
                seed = 0L
            ),
            NotificationCategory.TASK_COMPLETED to getTaskCompletedCopy(
                samplePersona,
                taskTitle = "System Architecture",
                elapsedMinutes = 60,
                seed = 0L
            ),
            NotificationCategory.BADGE_UNLOCKED to getBadgeUnlockedCopy(
                samplePersona,
                badgeTitle = "Weekly Lock-In",
                snapshotText = "7-day focus streak reached",
                seed = 0L
            ),
            NotificationCategory.BADGE_TARGET to getBadgeTargetCopy(
                samplePersona,
                badgeTitle = "10-Hour Block",
                progressLabel = "8.2h / 10h",
                criteriaHint = "Accumulate 10 total hours of logged focus across all tasks.",
                seed = 0L
            )
        )
    }
}
