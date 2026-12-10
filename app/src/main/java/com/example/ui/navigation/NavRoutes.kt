package com.example.ui.navigation

object NavRoutes {
    const val ONBOARDING = "onboarding"
    const val TODAY = "today"
    const val AWARENESS = "awareness"
    const val HABIT_WIZARD = "habit_wizard"
    const val SETTINGS = "settings"
}

data class DeepLinkPayload(
    val destination: String,
    val habitId: Long? = null,
    val isUrge: Boolean = false,
    val nonce: Long = System.currentTimeMillis()
)
