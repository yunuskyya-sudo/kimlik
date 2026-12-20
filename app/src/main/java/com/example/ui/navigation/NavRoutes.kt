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
    const val SETTINGS_WITH_TAB = "settings?tab={tab}"
    const val WEEKLY_SUMMARY = "weekly_summary"
    const val LEVEL_SHOWCASE = "level_showcase"
    const val APPEARANCE = "appearance"
    const val PROFILE = "profile"

    fun habitDetail(habitId: Long): String = "habit_detail/$habitId"
    fun settings(tab: String = ""): String = if (tab.isBlank()) SETTINGS else "settings?tab=$tab"
}

data class DeepLinkPayload(
    val destination: String,
    val habitId: Long? = null,
    val isUrge: Boolean = false,
    val nonce: Long = System.currentTimeMillis()
)
