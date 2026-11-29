package com.theadditya.hanky.domain.badges

import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.data.model.BadgeEntity
import com.theadditya.hanky.data.model.DailyRecordEntity
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.TreeMap
import kotlin.math.max
import kotlin.math.roundToInt

data class BadgeEvaluationInput(
    val todayDate: String,
    val nowMillis: Long = System.currentTimeMillis(),
    val dailyRecords: List<DailyRecordEntity>,
    val activities: List<ActivityEntity>,
    val currentStreak: Int,
    val longestStreak: Int,
    val existingUnlocked: Map<String, BadgeEntity> = emptyMap()
)

data class BadgeStatus(
    val definition: BadgeDefinition,
    val isUnlocked: Boolean,
    val unlockedAt: Long?,
    val isSeen: Boolean,
    val progressFraction: Float,
    val progressLabel: String,
    val snapshotText: String
)

data class WeeklyImprovementSummary(
    val current7dSeconds: Long,
    val previous7dSeconds: Long,
    val deltaPercent: Int?
)

data class BadgeEvaluationResult(
    val statuses: List<BadgeStatus>,
    val newlyUnlocked: List<BadgeStatus>,
    val weeklySummary: WeeklyImprovementSummary
)

object BadgeEvaluator {

    private data class DayAggregate(
        val date: LocalDate,
        val elapsedSeconds: Long,
        val penaltySeconds: Long,
        val completedTasks: Int,
        val totalTasks: Int,
        val isStreakMaintained: Boolean,
        val isMissedOrBroken: Boolean,
        val latestClosedAt: Long?
    )

    private data class ComputedRuleResult(
        val qualifiedNowOrPast: Boolean,
        val progressFraction: Float,
        val progressLabel: String,
        val unlockSnapshot: String,
        val suggestedUnlockAtMillis: Long
    )

    fun evaluate(input: BadgeEvaluationInput): BadgeEvaluationResult {
        val today = runCatching { LocalDate.parse(input.todayDate) }.getOrElse { LocalDate.now() }
        val zone = ZoneId.systemDefault()

        val activitiesByDate = input.activities.groupByNotNullDate()
        val recordsByDate = input.dailyRecords.mapNotNull { rec ->
            runCatching { LocalDate.parse(rec.date) to rec }.getOrNull()
        }.toMap()

        val allDates = TreeMap<LocalDate, DayAggregate>()
        val combinedDates = (activitiesByDate.keys + recordsByDate.keys).toSortedSet()

        for (date in combinedDates) {
            val dayTasks = activitiesByDate[date].orEmpty()
            val record = recordsByDate[date]

            val elapsed = if (dayTasks.isNotEmpty()) {
                dayTasks.sumOf { it.elapsedSeconds }
            } else {
                record?.totalElapsedSeconds ?: 0L
            }
            val penalty = dayTasks.sumOf { it.penaltySeconds }
            val completed = dayTasks.count { it.isCompleted }
            val total = dayTasks.size
            val maintained = when {
                record != null -> record.isStreakMaintained
                date == today && total > 0 -> {
                    val req = dayTasks.sumOf { it.totalRequiredSeconds }
                    req > 0L && (elapsed.toDouble() / req.toDouble()) >= 0.80
                }
                else -> false
            }
            val missedOrBroken = when {
                record != null -> !record.isStreakMaintained
                date.isBefore(today) && dayTasks.any { !it.isCompleted } -> true
                else -> false
            }
            val latestClosed = dayTasks.mapNotNull { it.closedAt }.maxOrNull()
            allDates[date] = DayAggregate(
                date = date,
                elapsedSeconds = elapsed,
                penaltySeconds = penalty,
                completedTasks = completed,
                totalTasks = total,
                isStreakMaintained = maintained,
                isMissedOrBroken = missedOrBroken,
                latestClosedAt = latestClosed
            )
        }

        val weeklySummary = computeWeeklySummary(today, allDates)

        val statuses = ArrayList<BadgeStatus>(BadgeCatalog.allBadges.size)
        val newlyUnlocked = ArrayList<BadgeStatus>()

        for (def in BadgeCatalog.allBadges) {
            val rule = evaluateRule(
                definition = def,
                input = input,
                today = today,
                zone = zone,
                dayMap = allDates,
                weeklySummary = weeklySummary
            )

            val existing = input.existingUnlocked[def.id]
            if (existing != null) {
                statuses += BadgeStatus(
                    definition = def,
                    isUnlocked = true,
                    unlockedAt = existing.unlockedAt,
                    isSeen = existing.isSeen,
                    progressFraction = 1f,
                    progressLabel = "Unlocked",
                    snapshotText = existing.snapshotText
                )
            } else if (rule.qualifiedNowOrPast) {
                val status = BadgeStatus(
                    definition = def,
                    isUnlocked = true,
                    unlockedAt = rule.suggestedUnlockAtMillis,
                    isSeen = false,
                    progressFraction = 1f,
                    progressLabel = "Unlocked",
                    snapshotText = rule.unlockSnapshot
                )
                statuses += status
                newlyUnlocked += status
            } else {
                statuses += BadgeStatus(
                    definition = def,
                    isUnlocked = false,
                    unlockedAt = null,
                    isSeen = true,
                    progressFraction = rule.progressFraction.coerceIn(0f, 0.99f),
                    progressLabel = rule.progressLabel,
                    snapshotText = rule.progressLabel
                )
            }
        }

        return BadgeEvaluationResult(
            statuses = statuses,
            newlyUnlocked = newlyUnlocked,
            weeklySummary = weeklySummary
        )
    }

    /**
     * Sorts badges for the horizontal Profile row:
     * unlocked badges first ordered by latest unlockedAt descending, then locked closest-to-unlock.
     */
    fun sortForRecentRow(statuses: List<BadgeStatus>): List<BadgeStatus> {
        val unlocked = statuses
            .filter { it.isUnlocked }
            .sortedWith(
                compareByDescending<BadgeStatus> { it.unlockedAt ?: 0L }
                    .thenByDescending { it.definition.tier.sortWeight }
                    .thenBy { it.definition.catalogOrder }
            )
        val locked = statuses
            .filter { !it.isUnlocked }
            .sortedWith(
                compareByDescending<BadgeStatus> { it.progressFraction }
                    .thenBy { it.definition.catalogOrder }
            )
        return unlocked + locked
    }

    private fun evaluateRule(
        definition: BadgeDefinition,
        input: BadgeEvaluationInput,
        today: LocalDate,
        zone: ZoneId,
        dayMap: TreeMap<LocalDate, DayAggregate>,
        weeklySummary: WeeklyImprovementSummary
    ): ComputedRuleResult {
        val totalSeconds = dayMap.values.sumOf { it.elapsedSeconds }
        val completedTasks = input.activities.filter { it.isCompleted }
            .sortedWith(compareBy<ActivityEntity> { it.date }.thenBy { it.closedAt ?: it.createdAt })
        val completedOfflineTasks = completedTasks.filter { it.requiresOffline }
        val bestComputedStreak = maxOf(
            input.currentStreak,
            input.longestStreak,
            maxConsecutiveMaintainedStreak(dayMap).first
        )

        return when (definition.id) {
            "wow_growth_25" -> evalWeeklyGrowthRule(
                today = today,
                zone = zone,
                dayMap = dayMap,
                weeklySummary = weeklySummary,
                requiredMultiplier = 1.25,
                minCurrentSec = 3L * 3600L,
                nowMillis = input.nowMillis,
                isDouble = false
            )
            "wow_double" -> evalWeeklyGrowthRule(
                today = today,
                zone = zone,
                dayMap = dayMap,
                weeklySummary = weeklySummary,
                requiredMultiplier = 2.0,
                minCurrentSec = 5L * 3600L,
                nowMillis = input.nowMillis,
                isDouble = true
            )
            "new_peak_day" -> evalPersonalBestRule(today, zone, dayMap, input.nowMillis)
            "comeback_streak" -> evalComebackRule(today, zone, dayMap, input.nowMillis)
            "zero_penalty_week" -> evalCleanWeekRule(today, zone, dayMap, input.nowMillis)
            "rate_climb_15" -> evalRateClimbRule(today, zone, dayMap, input.nowMillis)
            "first_task" -> {
                val first = completedTasks.firstOrNull()
                val unlocked = first != null
                ComputedRuleResult(
                    qualifiedNowOrPast = unlocked,
                    progressFraction = if (unlocked) 1f else 0f,
                    progressLabel = if (unlocked) "1 / 1 task" else "0 / 1 task",
                    unlockSnapshot = "First task completed: ${first?.title.orEmpty()}".trimEnd(':', ' '),
                    suggestedUnlockAtMillis = first?.let { resolveActivityTimestamp(it, today, zone, input.nowMillis) } ?: input.nowMillis
                )
            }
            "streak_3" -> evalStreakMilestone(3, bestComputedStreak, input.currentStreak, dayMap, today, zone, input.nowMillis)
            "streak_7" -> evalStreakMilestone(7, bestComputedStreak, input.currentStreak, dayMap, today, zone, input.nowMillis)
            "streak_14" -> evalStreakMilestone(14, bestComputedStreak, input.currentStreak, dayMap, today, zone, input.nowMillis)
            "streak_30" -> evalStreakMilestone(30, bestComputedStreak, input.currentStreak, dayMap, today, zone, input.nowMillis)
            "hours_10" -> evalHoursMilestone(10, totalSeconds, dayMap, today, zone, input.nowMillis)
            "hours_50" -> evalHoursMilestone(50, totalSeconds, dayMap, today, zone, input.nowMillis)
            "hours_100" -> evalHoursMilestone(100, totalSeconds, dayMap, today, zone, input.nowMillis)
            "offline_10" -> {
                val count = completedOfflineTasks.size
                val target = 10
                val tenth = completedOfflineTasks.getOrNull(target - 1)
                ComputedRuleResult(
                    qualifiedNowOrPast = count >= target,
                    progressFraction = (count.toFloat() / target.toFloat()).coerceIn(0f, 1f),
                    progressLabel = "$count / $target offline",
                    unlockSnapshot = "10 strict-offline tasks done",
                    suggestedUnlockAtMillis = tenth?.let { resolveActivityTimestamp(it, today, zone, input.nowMillis) } ?: input.nowMillis
                )
            }
            "tasks_50" -> {
                val count = completedTasks.size
                val target = 50
                val fiftieth = completedTasks.getOrNull(target - 1)
                ComputedRuleResult(
                    qualifiedNowOrPast = count >= target,
                    progressFraction = (count.toFloat() / target.toFloat()).coerceIn(0f, 1f),
                    progressLabel = "$count / $target tasks",
                    unlockSnapshot = "50 focus tasks finished",
                    suggestedUnlockAtMillis = fiftieth?.let { resolveActivityTimestamp(it, today, zone, input.nowMillis) } ?: input.nowMillis
                )
            }
            else -> ComputedRuleResult(false, 0f, "0%", "", input.nowMillis)
        }
    }

    private fun evalWeeklyGrowthRule(
        today: LocalDate,
        zone: ZoneId,
        dayMap: TreeMap<LocalDate, DayAggregate>,
        weeklySummary: WeeklyImprovementSummary,
        requiredMultiplier: Double,
        minCurrentSec: Long,
        nowMillis: Long,
        isDouble: Boolean
    ): ComputedRuleResult {
        val minPrevSec = 2L * 3600L
        if (dayMap.isNotEmpty()) {
            val minDate = dayMap.firstKey()
            var cursor = minDate.plusDays(13)
            while (!cursor.isAfter(today)) {
                val curr = sumElapsedRange(dayMap, cursor.minusDays(6), cursor)
                val prev = sumElapsedRange(dayMap, cursor.minusDays(13), cursor.minusDays(7))
                if (prev >= minPrevSec && curr >= minCurrentSec && curr.toDouble() >= prev.toDouble() * requiredMultiplier) {
                    val ratio = curr.toDouble() / prev.toDouble()
                    val snap = if (isDouble) {
                        String.format("%.1fx focus vs prior 7d", ratio)
                    } else {
                        val pct = ((ratio - 1.0) * 100.0).roundToInt()
                        "+${pct}% focus vs prior 7d"
                    }
                    return ComputedRuleResult(
                        qualifiedNowOrPast = true,
                        progressFraction = 1f,
                        progressLabel = "Unlocked",
                        unlockSnapshot = snap,
                        suggestedUnlockAtMillis = dateToMillis(cursor, today, zone, nowMillis)
                    )
                }
                cursor = cursor.plusDays(1)
            }
        }

        val curr = weeklySummary.current7dSeconds
        val prev = weeklySummary.previous7dSeconds
        val label: String
        val fraction: Float
        if (prev < minPrevSec) {
            fraction = (minOf(prev.toFloat() / minPrevSec.toFloat(), curr.toFloat() / minCurrentSec.toFloat()) * 0.6f)
                .coerceIn(0f, 0.6f)
            label = String.format("%.1fh / %.0fh 7d", curr / 3600f, minCurrentSec / 3600f)
        } else {
            val ratio = curr.toDouble() / prev.toDouble()
            val targetPct = ((requiredMultiplier - 1.0) * 100.0).roundToInt()
            val currentPct = ((ratio - 1.0) * 100.0).roundToInt()
            val ratioProgress = (ratio / requiredMultiplier).toFloat()
            val minVolProgress = (curr.toFloat() / minCurrentSec.toFloat())
            fraction = minOf(ratioProgress, minVolProgress).coerceIn(0f, 0.99f)
            label = if (isDouble) {
                String.format("%.1fx / 2.0x 7d", ratio)
            } else {
                val sign = if (currentPct >= 0) "+" else ""
                "${sign}${currentPct}% / +${targetPct}% 7d"
            }
        }
        return ComputedRuleResult(false, fraction, label, "", nowMillis)
    }

    private fun evalPersonalBestRule(
        today: LocalDate,
        zone: ZoneId,
        dayMap: TreeMap<LocalDate, DayAggregate>,
        nowMillis: Long
    ): ComputedRuleResult {
        val minPeakSec = 2L * 3600L
        val minMarginSec = 30L * 60L
        var priorActiveDays = 0
        var priorRecordSec = 0L

        for ((date, agg) in dayMap) {
            if (agg.elapsedSeconds <= 0L) continue
            if (priorActiveDays >= 3 &&
                agg.elapsedSeconds >= minPeakSec &&
                agg.elapsedSeconds >= priorRecordSec + minMarginSec
            ) {
                val hrs = agg.elapsedSeconds / 3600.0
                return ComputedRuleResult(
                    qualifiedNowOrPast = true,
                    progressFraction = 1f,
                    progressLabel = "Unlocked",
                    unlockSnapshot = String.format("New day record: %.1fh", hrs),
                    suggestedUnlockAtMillis = dateToMillis(date, today, zone, nowMillis)
                )
            }
            priorActiveDays++
            if (agg.elapsedSeconds > priorRecordSec) {
                priorRecordSec = agg.elapsedSeconds
            }
        }

        val todaySec = dayMap[today]?.elapsedSeconds ?: 0L
        val neededSec = maxOf(minPeakSec, priorRecordSec + minMarginSec)
        val fraction = if (priorActiveDays < 3) {
            (priorActiveDays / 3f) * 0.5f
        } else {
            (todaySec.toFloat() / neededSec.toFloat()).coerceIn(0f, 0.99f)
        }
        val label = if (priorActiveDays < 3) {
            "$priorActiveDays / 3 days logged"
        } else {
            String.format("%.1fh / %.1fh target", todaySec / 3600f, neededSec / 3600f)
        }
        return ComputedRuleResult(false, fraction, label, "", nowMillis)
    }

    private fun evalComebackRule(
        today: LocalDate,
        zone: ZoneId,
        dayMap: TreeMap<LocalDate, DayAggregate>,
        nowMillis: Long
    ): ComputedRuleResult {
        if (dayMap.isEmpty()) {
            return ComputedRuleResult(false, 0f, "0 / 3 comeback days", "", nowMillis)
        }
        val minDate = dayMap.firstKey()
        var sawBreak = false
        var comebackRun = 0
        var lastDateHadActivity = false
        var cursor = minDate

        while (!cursor.isAfter(today)) {
            val agg = dayMap[cursor]
            val maintained = agg?.isStreakMaintained == true
            val isExplicitBreak = agg?.isMissedOrBroken == true || (agg == null && lastDateHadActivity && cursor.isBefore(today))

            if (maintained) {
                if (sawBreak) {
                    comebackRun++
                    if (comebackRun >= 3) {
                        return ComputedRuleResult(
                            qualifiedNowOrPast = true,
                            progressFraction = 1f,
                            progressLabel = "Unlocked",
                            unlockSnapshot = "Rebuilt 3-day streak after miss",
                            suggestedUnlockAtMillis = dateToMillis(cursor, today, zone, nowMillis)
                        )
                    }
                }
                lastDateHadActivity = true
            } else {
                if (isExplicitBreak || lastDateHadActivity) {
                    sawBreak = true
                    comebackRun = 0
                }
            }
            cursor = cursor.plusDays(1)
        }

        val progress = if (!sawBreak) 0f else (comebackRun.toFloat() / 3f).coerceIn(0f, 0.99f)
        val label = if (!sawBreak) "Streak unbroken so far" else "$comebackRun / 3 comeback days"
        return ComputedRuleResult(false, progress, label, "", nowMillis)
    }

    private fun evalCleanWeekRule(
        today: LocalDate,
        zone: ZoneId,
        dayMap: TreeMap<LocalDate, DayAggregate>,
        nowMillis: Long
    ): ComputedRuleResult {
        if (dayMap.isNotEmpty()) {
            val minDate = dayMap.firstKey()
            var cursor = minDate
            while (!cursor.isAfter(today)) {
                val windowStart = cursor.minusDays(6)
                var activeDays = 0
                var completedInWindow = 0
                var penaltyInWindow = 0L
                for (entry in dayMap.subMap(windowStart, true, cursor, true).values) {
                    if (entry.elapsedSeconds > 0L) activeDays++
                    completedInWindow += entry.completedTasks
                    penaltyInWindow += entry.penaltySeconds
                }
                if (activeDays >= 5 && completedInWindow >= 5 && penaltyInWindow == 0L) {
                    return ComputedRuleResult(
                        qualifiedNowOrPast = true,
                        progressFraction = 1f,
                        progressLabel = "Unlocked",
                        unlockSnapshot = "$activeDays clean days • $completedInWindow tasks, 0 penalties",
                        suggestedUnlockAtMillis = dateToMillis(cursor, today, zone, nowMillis)
                    )
                }
                cursor = cursor.plusDays(1)
            }
        }

        val windowStart = today.minusDays(6)
        val recent = dayMap.subMap(windowStart, true, today, true).values
        val penalties = recent.sumOf { it.penaltySeconds }
        val activeDays = recent.count { it.elapsedSeconds > 0L }
        val completed = recent.sumOf { it.completedTasks }
        return if (penalties > 0L) {
            ComputedRuleResult(false, 0.1f, "Penalty in last 7d", "", nowMillis)
        } else {
            val frac = minOf(activeDays / 5f, completed / 5f).coerceIn(0f, 0.99f)
            ComputedRuleResult(false, frac, "${minOf(activeDays, completed)} / 5 clean days", "", nowMillis)
        }
    }

    private fun evalRateClimbRule(
        today: LocalDate,
        zone: ZoneId,
        dayMap: TreeMap<LocalDate, DayAggregate>,
        nowMillis: Long
    ): ComputedRuleResult {
        if (dayMap.isNotEmpty()) {
            val minDate = dayMap.firstKey()
            var cursor = minDate.plusDays(27)
            while (!cursor.isAfter(today)) {
                val currRange = dayMap.subMap(cursor.minusDays(13), true, cursor, true).values
                val prevRange = dayMap.subMap(cursor.minusDays(27), true, cursor.minusDays(14), true).values
                val currTotal = currRange.sumOf { it.totalTasks }
                val prevTotal = prevRange.sumOf { it.totalTasks }
                if (currTotal >= 5 && prevTotal >= 5) {
                    val currRate = currRange.sumOf { it.completedTasks }.toDouble() / currTotal.toDouble()
                    val prevRate = prevRange.sumOf { it.completedTasks }.toDouble() / prevTotal.toDouble()
                    val diffPct = ((currRate - prevRate) * 100.0).roundToInt()
                    if (diffPct >= 15) {
                        return ComputedRuleResult(
                            qualifiedNowOrPast = true,
                            progressFraction = 1f,
                            progressLabel = "Unlocked",
                            unlockSnapshot = "+$diffPct% 14d completion climb",
                            suggestedUnlockAtMillis = dateToMillis(cursor, today, zone, nowMillis)
                        )
                    }
                }
                cursor = cursor.plusDays(1)
            }
        }

        val currRange = dayMap.subMap(today.minusDays(13), true, today, true).values
        val prevRange = dayMap.subMap(today.minusDays(27), true, today.minusDays(14), true).values
        val currTotal = currRange.sumOf { it.totalTasks }
        val prevTotal = prevRange.sumOf { it.totalTasks }
        if (currTotal < 5 || prevTotal < 5) {
            val tasksProgress = ((minOf(currTotal, 5) + minOf(prevTotal, 5)) / 10f).coerceIn(0f, 0.6f)
            return ComputedRuleResult(false, tasksProgress, "Need 5 tasks/14d", "", nowMillis)
        }
        val currRate = currRange.sumOf { it.completedTasks }.toDouble() / currTotal.toDouble()
        val prevRate = prevRange.sumOf { it.completedTasks }.toDouble() / prevTotal.toDouble()
        val diffPct = ((currRate - prevRate) * 100.0).roundToInt()
        val frac = (diffPct.coerceAtLeast(0) / 15f).coerceIn(0f, 0.99f)
        val sign = if (diffPct >= 0) "+" else ""
        return ComputedRuleResult(false, frac, "${sign}$diffPct% / +15% 14d", "", nowMillis)
    }

    private fun evalStreakMilestone(
        targetDays: Int,
        bestStreak: Int,
        currentStreak: Int,
        dayMap: TreeMap<LocalDate, DayAggregate>,
        today: LocalDate,
        zone: ZoneId,
        nowMillis: Long
    ): ComputedRuleResult {
        val unlocked = bestStreak >= targetDays
        val unlockDate = findFirstStreakDate(dayMap, targetDays)
        val frac = (max(currentStreak, bestStreak).toFloat() / targetDays.toFloat()).coerceIn(0f, 1f)
        return ComputedRuleResult(
            qualifiedNowOrPast = unlocked,
            progressFraction = frac,
            progressLabel = "${minOf(max(currentStreak, bestStreak), targetDays)} / $targetDays days",
            unlockSnapshot = "$targetDays-day focus streak reached",
            suggestedUnlockAtMillis = unlockDate?.let { dateToMillis(it, today, zone, nowMillis) } ?: nowMillis
        )
    }

    private fun evalHoursMilestone(
        targetHours: Int,
        totalSeconds: Long,
        dayMap: TreeMap<LocalDate, DayAggregate>,
        today: LocalDate,
        zone: ZoneId,
        nowMillis: Long
    ): ComputedRuleResult {
        val targetSec = targetHours.toLong() * 3600L
        val unlocked = totalSeconds >= targetSec
        var running = 0L
        var unlockDate: LocalDate? = null
        for ((date, agg) in dayMap) {
            running += agg.elapsedSeconds
            if (running >= targetSec) {
                unlockDate = date
                break
            }
        }
        val currentHours = totalSeconds / 3600.0
        val frac = (totalSeconds.toFloat() / targetSec.toFloat()).coerceIn(0f, 1f)
        return ComputedRuleResult(
            qualifiedNowOrPast = unlocked,
            progressFraction = frac,
            progressLabel = String.format("%.1fh / %dh", currentHours.coerceAtMost(targetHours.toDouble()), targetHours),
            unlockSnapshot = String.format("%d+ hours of deep focus logged", targetHours),
            suggestedUnlockAtMillis = unlockDate?.let { dateToMillis(it, today, zone, nowMillis) } ?: nowMillis
        )
    }

    private fun computeWeeklySummary(
        today: LocalDate,
        dayMap: TreeMap<LocalDate, DayAggregate>
    ): WeeklyImprovementSummary {
        val curr = sumElapsedRange(dayMap, today.minusDays(6), today)
        val prev = sumElapsedRange(dayMap, today.minusDays(13), today.minusDays(7))
        val delta = if (prev >= 1800L) {
            (((curr.toDouble() - prev.toDouble()) / prev.toDouble()) * 100.0).roundToInt()
        } else null
        return WeeklyImprovementSummary(curr, prev, delta)
    }

    private fun sumElapsedRange(
        dayMap: TreeMap<LocalDate, DayAggregate>,
        start: LocalDate,
        end: LocalDate
    ): Long = dayMap.subMap(start, true, end, true).values.sumOf { it.elapsedSeconds }

    private fun maxConsecutiveMaintainedStreak(dayMap: TreeMap<LocalDate, DayAggregate>): Pair<Int, LocalDate?> {
        var best = 0
        var run = 0
        var prevMaintainedDate: LocalDate? = null
        var bestEndDate: LocalDate? = null

        for ((date, agg) in dayMap) {
            if (agg.isStreakMaintained) {
                run = if (prevMaintainedDate != null && prevMaintainedDate.plusDays(1) == date) {
                    run + 1
                } else {
                    1
                }
                prevMaintainedDate = date
                if (run > best) {
                    best = run
                    bestEndDate = date
                }
            } else {
                run = 0
                prevMaintainedDate = null
            }
        }
        return best to bestEndDate
    }

    private fun findFirstStreakDate(dayMap: TreeMap<LocalDate, DayAggregate>, targetDays: Int): LocalDate? {
        var run = 0
        var prevMaintainedDate: LocalDate? = null
        for ((date, agg) in dayMap) {
            if (agg.isStreakMaintained) {
                run = if (prevMaintainedDate != null && prevMaintainedDate.plusDays(1) == date) {
                    run + 1
                } else {
                    1
                }
                prevMaintainedDate = date
                if (run >= targetDays) return date
            } else {
                run = 0
                prevMaintainedDate = null
            }
        }
        return null
    }

    private fun List<ActivityEntity>.groupByNotNullDate(): Map<LocalDate, List<ActivityEntity>> {
        val result = HashMap<LocalDate, MutableList<ActivityEntity>>()
        for (act in this) {
            val d = runCatching { LocalDate.parse(act.date) }.getOrNull() ?: continue
            result.getOrPut(d) { ArrayList() }.add(act)
        }
        return result
    }

    private fun resolveActivityTimestamp(
        activity: ActivityEntity,
        today: LocalDate,
        zone: ZoneId,
        nowMillis: Long
    ): Long {
        if (activity.closedAt != null) return activity.closedAt
        val parsed = runCatching { LocalDate.parse(activity.date) }.getOrNull() ?: return nowMillis
        return dateToMillis(parsed, today, zone, nowMillis)
    }

    private fun dateToMillis(date: LocalDate, today: LocalDate, zone: ZoneId, nowMillis: Long): Long {
        if (date >= today) return nowMillis
        return date.atTime(LocalTime.of(20, 0)).atZone(zone).toInstant().toEpochMilli()
    }
}
