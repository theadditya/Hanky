package com.theadditya.hanky.domain.badges

enum class BadgeCategory(val label: String) {
    IMPROVEMENT("Improvement"),
    MILESTONE("Milestones")
}

enum class BadgeTier(val label: String, val sortWeight: Int) {
    BRONZE("Bronze", 1),
    SILVER("Silver", 2),
    GOLD("Gold", 3),
    APEX("Apex", 4)
}

enum class BadgeIconKey {
    TREND_UP,
    DOUBLE_BOLT,
    PEAK_STAR,
    COMEBACK_SHIELD,
    CLEAN_HALO,
    CONSISTENCY_CROWN,
    SPARK,
    FLAME_3,
    FLAME_7,
    FLAME_14,
    FLAME_30,
    HOURS_10,
    HOURS_50,
    HOURS_100,
    OFFLINE_MONK,
    TASKS_CENTURION
}

data class BadgeDefinition(
    val id: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val criteriaText: String,
    val category: BadgeCategory,
    val tier: BadgeTier,
    val iconKey: BadgeIconKey,
    val catalogOrder: Int
)

object BadgeCatalog {

    val allBadges: List<BadgeDefinition> = listOf(
        // --- IMPROVEMENT OVER TIME (6) ---
        BadgeDefinition(
            id = "wow_growth_25",
            title = "Upward Shift",
            shortTitle = "Upward",
            subtitle = "+25% focus vs prior 7 days",
            criteriaText = "Log at least 3h across a 7-day window and grow +25% or more over the preceding 7 days (min 2h baseline).",
            category = BadgeCategory.IMPROVEMENT,
            tier = BadgeTier.SILVER,
            iconKey = BadgeIconKey.TREND_UP,
            catalogOrder = 1
        ),
        BadgeDefinition(
            id = "wow_double",
            title = "Double Momentum",
            shortTitle = "2x Focus",
            subtitle = "2x weekly focus hours",
            criteriaText = "Double your focus volume (5h+ in 7 days vs 2h+ in the preceding 7 days).",
            category = BadgeCategory.IMPROVEMENT,
            tier = BadgeTier.GOLD,
            iconKey = BadgeIconKey.DOUBLE_BOLT,
            catalogOrder = 2
        ),
        BadgeDefinition(
            id = "new_peak_day",
            title = "Personal Best",
            shortTitle = "Peak Day",
            subtitle = "Surpass best day by 30m+",
            criteriaText = "After at least 3 active days, log 2h+ in a day and beat your previous record by 30+ minutes.",
            category = BadgeCategory.IMPROVEMENT,
            tier = BadgeTier.SILVER,
            iconKey = BadgeIconKey.PEAK_STAR,
            catalogOrder = 3
        ),
        BadgeDefinition(
            id = "comeback_streak",
            title = "Comeback Kid",
            shortTitle = "Comeback",
            subtitle = "3-day streak after a miss",
            criteriaText = "Bounce back from a broken streak or missed day with 3 consecutive streak-maintained days.",
            category = BadgeCategory.IMPROVEMENT,
            tier = BadgeTier.BRONZE,
            iconKey = BadgeIconKey.COMEBACK_SHIELD,
            catalogOrder = 4
        ),
        BadgeDefinition(
            id = "zero_penalty_week",
            title = "Clean Week",
            shortTitle = "Clean 7d",
            subtitle = "5+ clean days, zero penalties",
            criteriaText = "Complete at least 5 tasks across 5+ active days within 7 days with 0 distraction penalties.",
            category = BadgeCategory.IMPROVEMENT,
            tier = BadgeTier.GOLD,
            iconKey = BadgeIconKey.CLEAN_HALO,
            catalogOrder = 5
        ),
        BadgeDefinition(
            id = "rate_climb_15",
            title = "Consistency Climb",
            shortTitle = "14d Climb",
            subtitle = "+15% 14-day completion rate",
            criteriaText = "Raise your 14-day task completion rate by 15+ percentage points over the prior 14-day window (min 5 tasks each).",
            category = BadgeCategory.IMPROVEMENT,
            tier = BadgeTier.APEX,
            iconKey = BadgeIconKey.CONSISTENCY_CROWN,
            catalogOrder = 6
        ),

        // --- ACHIEVEMENT MILESTONES (10) ---
        BadgeDefinition(
            id = "first_task",
            title = "First Spark",
            shortTitle = "First Task",
            subtitle = "Finish your first task",
            criteriaText = "Complete your very first focus task from start to finish.",
            category = BadgeCategory.MILESTONE,
            tier = BadgeTier.BRONZE,
            iconKey = BadgeIconKey.SPARK,
            catalogOrder = 7
        ),
        BadgeDefinition(
            id = "streak_3",
            title = "Three-Day Groove",
            shortTitle = "3d Streak",
            subtitle = "Maintain a 3-day streak",
            criteriaText = "Hit 80%+ daily focus targets for 3 consecutive days.",
            category = BadgeCategory.MILESTONE,
            tier = BadgeTier.BRONZE,
            iconKey = BadgeIconKey.FLAME_3,
            catalogOrder = 8
        ),
        BadgeDefinition(
            id = "streak_7",
            title = "Weekly Lock-In",
            shortTitle = "7d Streak",
            subtitle = "Maintain a 7-day streak",
            criteriaText = "Protect your streak for 7 consecutive days.",
            category = BadgeCategory.MILESTONE,
            tier = BadgeTier.SILVER,
            iconKey = BadgeIconKey.FLAME_7,
            catalogOrder = 9
        ),
        BadgeDefinition(
            id = "streak_14",
            title = "Fortnight Force",
            shortTitle = "14d Streak",
            subtitle = "Maintain a 14-day streak",
            criteriaText = "Protect your streak for 14 consecutive days.",
            category = BadgeCategory.MILESTONE,
            tier = BadgeTier.GOLD,
            iconKey = BadgeIconKey.FLAME_14,
            catalogOrder = 10
        ),
        BadgeDefinition(
            id = "streak_30",
            title = "Iron Month",
            shortTitle = "30d Streak",
            subtitle = "Maintain a 30-day streak",
            criteriaText = "Sustain disciplined daily focus for 30 consecutive days.",
            category = BadgeCategory.MILESTONE,
            tier = BadgeTier.APEX,
            iconKey = BadgeIconKey.FLAME_30,
            catalogOrder = 11
        ),
        BadgeDefinition(
            id = "hours_10",
            title = "10-Hour Block",
            shortTitle = "10 Hours",
            subtitle = "Log 10 hours of deep focus",
            criteriaText = "Accumulate 10 total hours of logged focus across all tasks.",
            category = BadgeCategory.MILESTONE,
            tier = BadgeTier.BRONZE,
            iconKey = BadgeIconKey.HOURS_10,
            catalogOrder = 12
        ),
        BadgeDefinition(
            id = "hours_50",
            title = "50-Hour Vault",
            shortTitle = "50 Hours",
            subtitle = "Log 50 hours of deep focus",
            criteriaText = "Accumulate 50 total hours of logged focus across all tasks.",
            category = BadgeCategory.MILESTONE,
            tier = BadgeTier.GOLD,
            iconKey = BadgeIconKey.HOURS_50,
            catalogOrder = 13
        ),
        BadgeDefinition(
            id = "hours_100",
            title = "100-Hour Mastery",
            shortTitle = "100 Hours",
            subtitle = "Log 100 hours of deep focus",
            criteriaText = "Accumulate 100 total hours of logged focus across all tasks.",
            category = BadgeCategory.MILESTONE,
            tier = BadgeTier.APEX,
            iconKey = BadgeIconKey.HOURS_100,
            catalogOrder = 14
        ),
        BadgeDefinition(
            id = "offline_10",
            title = "Monk Mode",
            shortTitle = "Offline x10",
            subtitle = "Complete 10 offline tasks",
            criteriaText = "Complete 10 strict-offline deep focus tasks with zero connectivity.",
            category = BadgeCategory.MILESTONE,
            tier = BadgeTier.GOLD,
            iconKey = BadgeIconKey.OFFLINE_MONK,
            catalogOrder = 15
        ),
        BadgeDefinition(
            id = "tasks_50",
            title = "Finisher Fifty",
            shortTitle = "50 Tasks",
            subtitle = "Complete 50 focus tasks",
            criteriaText = "Finish 50 scheduled focus tasks cleanly.",
            category = BadgeCategory.MILESTONE,
            tier = BadgeTier.APEX,
            iconKey = BadgeIconKey.TASKS_CENTURION,
            catalogOrder = 16
        )
    )
}
