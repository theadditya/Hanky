package com.theadditya.hanky.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationCopyRegistryTest {

    @Test
    fun allPersonasProduceNonEmptyCopyWithContextAcrossAllCategories() {
        for (persona in NotificationPersona.entries) {
            val inactivity = NotificationCopyRegistry.getInactivityCopy(
                persona = persona,
                taskTitle = "Kernel Lab",
                unfinishedCount = 3,
                remainingDayText = "4h left",
                seed = 1L
            )
            assertTrue(inactivity.title.isNotBlank())
            assertTrue(inactivity.body.isNotBlank())

            val planningMorning = NotificationCopyRegistry.getZeroTaskPlanningCopy(
                persona = persona,
                isMorningSlot = true,
                streakDays = 5,
                seed = 1L
            )
            assertTrue(planningMorning.title.isNotBlank())
            assertTrue(planningMorning.body.isNotBlank())

            val penalty = NotificationCopyRegistry.getPenaltyCopy(
                persona = persona,
                appName = "Instagram",
                activityTitle = "Kernel Lab",
                penaltyMinutes = 30,
                seed = 1L
            )
            assertTrue(penalty.title.contains("Instagram") || penalty.body.contains("Instagram"))
            assertTrue(penalty.title.contains("30") || penalty.body.contains("30"))

            val wake = NotificationCopyRegistry.getWakeUpCopy(
                persona = persona,
                wakeTimeFormatted = "6:00 AM",
                seed = 1L
            )
            assertTrue(wake.title.contains("6:00 AM"))

            val streakRisk = NotificationCopyRegistry.getStreakAtRiskCopy(
                persona = persona,
                currentPct = 55,
                unfinishedCount = 2,
                timeUntilMidnightText = "2h 30m",
                seed = 1L
            )
            assertTrue(streakRisk.title.isNotBlank())
            assertTrue(streakRisk.body.isNotBlank())

            val goal80 = NotificationCopyRegistry.getGoal80ReachedCopy(
                persona = persona,
                completedPct = 82,
                streakDays = 5,
                seed = 1L
            )
            assertTrue(goal80.title.isNotBlank())
            assertTrue(goal80.body.isNotBlank())

            val rollover = NotificationCopyRegistry.getDayRolloverSummaryCopy(
                persona = persona,
                dateLabel = "2026-11-25",
                completionPct = 70,
                incompleteCount = 2,
                isStreakMaintained = false,
                newStreak = 0,
                seed = 1L
            )
            assertTrue(rollover.body.contains("Incomplete"))

            val windDown = NotificationCopyRegistry.getBedtimeWindDownCopy(
                persona = persona,
                bedtimeFormatted = "12:00 AM",
                unfinishedCount = 1,
                seed = 1L
            )
            assertTrue(windDown.title.contains("12:00 AM"))

            val completed = NotificationCopyRegistry.getTaskCompletedCopy(
                persona = persona,
                taskTitle = "Kernel Lab",
                elapsedMinutes = 45L,
                seed = 1L
            )
            assertTrue(completed.title.contains("Kernel Lab"))

            val samples = NotificationCopyRegistry.getSampleListForPersona(persona)
            assertEquals(NotificationCategory.entries.size, samples.size)

            fun hasEmoji(text: String): Boolean {
                return text.codePoints().anyMatch { cp ->
                    cp in 0x1F000..0x1FAFF || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF || cp == 0xFE0F
                }
            }
            assertTrue("No emojis allowed in persona name", !hasEmoji(persona.displayName))
            assertTrue("No emojis allowed in persona tagline", !hasEmoji(persona.tagline))
            samples.forEach { (_, copy) ->
                assertTrue("No emojis allowed in title", !hasEmoji(copy.title))
                assertTrue("No emojis allowed in body", !hasEmoji(copy.body))
            }
        }
    }

    @Test
    fun dynamicShuffleDiversifiesAcrossStylesWithoutConsecutiveRepeats() {
        val seenTitles = mutableSetOf<String>()
        for (i in 0L until 12L) {
            val copy = NotificationCopyRegistry.getInactivityCopy(
                persona = NotificationPersona.DYNAMIC_SHUFFLE,
                taskTitle = "System Design",
                unfinishedCount = 2,
                remainingDayText = "3h left",
                seed = i * 7L + 3L
            )
            seenTitles.add(copy.title)
        }
        assertTrue("Expected diversified titles across multiple styles", seenTitles.size >= 4)
    }

    @Test
    fun nextNonRepeatingIndexAvoidsConsecutiveRepeat() {
        for (size in 2..5) {
            for (prev in 0 until size) {
                val next = NotificationCopyRegistry.nextNonRepeatingIndex(
                    size = size,
                    lastIndex = prev,
                    seed = prev.toLong()
                )
                assertNotEquals(prev, next)
                assertTrue(next in 0 until size)
            }
        }
    }
}
