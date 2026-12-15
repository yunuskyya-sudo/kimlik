package com.example.ui.navigation

object NavRoutes {
    const val ONBOARDING = "onboarding"
    const val TODAY = "today"
    const val PLAN_NOTES = "plan_notes"
    const val ME = "me"
    const val INSIGHTS = "insights"
    const val AWARENESS = "awareness"
    const val HABIT_WIZARD = "habit_wizard"
    const val HABIT_DETAIL = "habit_detail/{habitId}"
    const val SETTINGS = "settings"
    const val WEEKLY_SUMMARY = "weekly_summary"

    fun habitDetail(habitId: Long): String = "habit_detail/$habitId"
}

data class DeepLinkPayload(
    val destination: String,
    val habitId: Long? = null,
    val isUrge: Boolean = false,
    val nonce: Long = System.currentTimeMillis()
)
