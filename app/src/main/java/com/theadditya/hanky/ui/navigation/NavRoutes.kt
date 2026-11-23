package com.theadditya.hanky.ui.navigation

sealed class Screen(val route: String, val title: String) {
    object Tasks : Screen("tasks", "Tasks")
    val Activities get() = Tasks

    object History : Screen("history", "History")
    object General : Screen("general", "General")
    object Profile : Screen("profile", "Profile")
    object Auth : Screen("auth", "Authentication")
    object Focus : Screen("focus/{activityId}", "Focus") {
        fun createRoute(activityId: Long): String = "focus/$activityId"
    }
}
