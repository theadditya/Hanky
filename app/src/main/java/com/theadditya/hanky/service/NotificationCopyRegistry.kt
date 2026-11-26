package com.theadditya.hanky.service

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
            return entries.firstOrNull { it.id == id } ?: SHARP_PRO
        }
    }
}

data class NotificationCopy(
    val title: String,
    val body: String
)

enum class NotificationCategory(val label: String) {
    INACTIVITY("Focus Nudge"),
    ZERO_TASK_PLANNING("Daily Planning (0 Tasks)"),
    PENALTY("Distraction Guard"),
    WAKE_UP("Morning Wake-Up")
}

/**
 * Curated, non-repetitive, context-aware notification copy across selectable personas.
 */
object NotificationCopyRegistry {

    private val lastIndexByCategory = ConcurrentHashMap<String, Int>()

    private fun resolveConcretePersona(persona: NotificationPersona, seed: Long): NotificationPersona {
        if (persona != NotificationPersona.DYNAMIC_SHUFFLE) return persona
        val concrete = listOf(
            NotificationPersona.SHARP_PRO,
            NotificationPersona.WITTY_COACH,
            NotificationPersona.DRILL_SERGEANT,
            NotificationPersona.CALM_MENTOR
        )
        val idx = (abs(seed) % concrete.size).toInt()
        return concrete[idx]
    }

    internal fun nextNonRepeatingIndex(size: Int, lastIndex: Int, seed: Long = System.nanoTime()): Int {
        if (size <= 1) return 0
        val candidate = (abs(seed) % size).toInt()
        return if (candidate == lastIndex) (candidate + 1) % size else candidate
    }

    private fun <T> pickRotating(
        key: String,
        items: List<T>,
        seed: Long = System.nanoTime()
    ): T {
        val prev = lastIndexByCategory[key] ?: -1
        val next = nextNonRepeatingIndex(items.size, prev, seed)
        lastIndexByCategory[key] = next
        return items[next]
    }

    fun getFocusTitle(
        persona: NotificationPersona,
        activityTitle: String,
        isPaused: Boolean,
        isEligibleToFinish: Boolean,
        isOfflineBlocked: Boolean
    ): String {
        if (isEligibleToFinish) {
            return when (persona) {
                NotificationPersona.WITTY_COACH -> "Victory Lap · $activityTitle"
                NotificationPersona.DRILL_SERGEANT -> "Target Cleared · $activityTitle"
                NotificationPersona.CALM_MENTOR -> "Session Complete · $activityTitle"
                else -> "Goal Reached · $activityTitle"
            }
        }
        if (isPaused) {
            val reason = if (isOfflineBlocked) " (Offline Required)" else ""
            return when (persona) {
                NotificationPersona.DRILL_SERGEANT -> "Hold · $activityTitle$reason"
                NotificationPersona.CALM_MENTOR -> "Paused · $activityTitle$reason"
                else -> "Paused · $activityTitle$reason"
            }
        }
        return when (persona) {
            NotificationPersona.WITTY_COACH -> "Locked In · $activityTitle"
            NotificationPersona.DRILL_SERGEANT -> "Executing · $activityTitle"
            NotificationPersona.CALM_MENTOR -> "In Flow · $activityTitle"
            else -> "Focusing · $activityTitle"
        }
    }

    fun getInactivityCopy(
        persona: NotificationPersona,
        taskTitle: String,
        unfinishedCount: Int,
        remainingDayText: String,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, seed)
        val tasksWord = if (unfinishedCount == 1) "1 task" else "$unfinishedCount tasks"
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> listOf(
                NotificationCopy(
                    "Momentum Check · \"$taskTitle\"",
                    "$tasksWord open today ($remainingDayText). Start a focused block now."
                ),
                NotificationCopy(
                    "Focus Window Open · $tasksWord Left",
                    "\"$taskTitle\" is queued and waiting. Protect today's 80% streak."
                ),
                NotificationCopy(
                    "Resume Execution · \"$taskTitle\"",
                    "$remainingDayText — step back into deep work before the hour slips."
                )
            )
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy(
                    "Plot Twist: Your Goals Miss You",
                    "\"$taskTitle\" isn't finishing itself while your phone naps. $tasksWord left!"
                ),
                NotificationCopy(
                    "Friendly Nudge from Future You",
                    "$tasksWord still on the board. Knock out \"$taskTitle\" and thank yourself tonight."
                ),
                NotificationCopy(
                    "Idle Hands Alert · \"$taskTitle\"",
                    "Your streak called — it says $remainingDayText is plenty of time for a sprint."
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    "Clock's Ticking — Back on \"$taskTitle\"",
                    "$tasksWord unresolved. $remainingDayText. Lock in immediately."
                ),
                NotificationCopy(
                    "Zero Drift Allowed · $tasksWord Left",
                    "Every unworked hour hurts your streak. Open \"$taskTitle\" and execute."
                ),
                NotificationCopy(
                    "Stand Up & Focus · \"$taskTitle\"",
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
        persona: NotificationPersona,
        isMorningSlot: Boolean,
        streakDays: Int,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, seed)
        val streakNote = if (streakDays > 0) "Your ${streakDays}-day streak depends on today's plan." else "Start building your streak today."
        val pool = when (concrete) {
            NotificationPersona.SHARP_PRO -> if (isMorningSlot) listOf(
                NotificationCopy(
                    "Morning Brief · Set Today's Commitments",
                    "0 tasks scheduled yet. Lock in your non-negotiables now. $streakNote"
                ),
                NotificationCopy(
                    "Plan Your Day Before It Plans You",
                    "Your task board is empty. Add your first focus target to anchor the day."
                )
            ) else listOf(
                NotificationCopy(
                    "Daylight Check · 0 Tasks Logged Today",
                    "Add at least one commitment before midnight evaluation. $streakNote"
                ),
                NotificationCopy(
                    "Evening Safeguard · Board Still Empty",
                    "Plan a focused sprint before the day closes — empty days reset streaks."
                )
            )
            NotificationPersona.WITTY_COACH -> if (isMorningSlot) listOf(
                NotificationCopy(
                    "Blank Slate Alert (Literally)",
                    "0 tasks on today's board! Toss a goal in before the day runs off without you."
                ),
                NotificationCopy(
                    "Coffee's Ready — Where's the Plan?",
                    "Give Hanky at least one target to guard today. $streakNote"
                )
            ) else listOf(
                NotificationCopy(
                    "Last Call for Today's Game Plan",
                    "Still 0 tasks logged! Add one quick sprint so midnight doesn't ambush you."
                ),
                NotificationCopy(
                    "Your To-Do List Feels Lonely",
                    "Zero commitments on deck today. Drop one task in and finish strong!"
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    "No Plan = Missed Streak",
                    "0 commitments logged today. Put your targets on the board right now."
                ),
                NotificationCopy(
                    "Empty Board Warning",
                    "Midnight evaluation shows zero mercy for 0-task days. Add your mission now."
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
        persona: NotificationPersona,
        appName: String,
        activityTitle: String,
        penaltyMinutes: Int,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, seed)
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
                    "Caught Red-Handed in $appName!",
                    "Sneaky detour! \"$activityTitle\" hit pause and picked up a +${penaltyMinutes}m tab."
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
                    "Discipline Slip · $appName",
                    "+${penaltyMinutes}m added to \"$activityTitle\". Get back on station."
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
        persona: NotificationPersona,
        wakeTimeFormatted: String,
        seed: Long = System.nanoTime()
    ): NotificationCopy {
        val concrete = resolveConcretePersona(persona, seed)
        val pool = when (concrete) {
            NotificationPersona.WITTY_COACH -> listOf(
                NotificationCopy(
                    "Rise & Conquer · $wakeTimeFormatted",
                    "Sleep window complete! Time to turn caffeine and discipline into progress."
                )
            )
            NotificationPersona.DRILL_SERGEANT -> listOf(
                NotificationCopy(
                    "Lights On · $wakeTimeFormatted Wake Call",
                    "Bedtime is over. Hit the deck, set your targets, and dominate today."
                )
            )
            NotificationPersona.CALM_MENTOR -> listOf(
                NotificationCopy(
                    "Good Morning · $wakeTimeFormatted",
                    "Your rest window is complete. Begin the day with clarity and steady focus."
                )
            )
            else -> listOf(
                NotificationCopy(
                    "Good Morning · Active Day Starts ($wakeTimeFormatted)",
                    "Sleep schedule complete. Plan your priorities and lock in your streak."
                )
            )
        }
        return pickRotating("wakeup_${concrete.id}", pool, seed)
    }

    /**
     * Returns categorized preview items for the in-app "Notification Copy List" browser in GeneralScreen.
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
                unfinishedCount = 2,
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
            )
        )
    }
}
