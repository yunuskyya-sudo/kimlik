package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.IdentityEvolutionEngine
import com.example.ui.today.DirectInputHabitRow
import com.example.ui.today.IdentityRankHeroCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DirectInputAndCollapsibleRankRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleDashboardItem(
        id: Long,
        title: String,
        type: HabitType = HabitType.GOOD,
        targetValue: Double? = null,
        targetUnit: String = "",
        todayStatus: HabitLogStatus? = null,
        todayMeasuredValue: Double? = null
    ): HabitDashboardItem = HabitDashboardItem(
        habit = HabitEntity(
            id = id,
            title = title,
            type = type,
            targetValue = targetValue,
            targetUnit = targetUnit
        ),
        identity = null,
        stack = null,
        stages = emptyList(),
        todayStatus = todayStatus,
        todayMeasuredValue = todayMeasuredValue,
        todayNote = "",
        activeStreakDays = 5,
        isInRecoveryMode = false,
        goldilocksSuggestion = com.example.domain.model.GoldilocksSuggestion.NONE,
        chainCells = emptyList(),
        totalAvoidanceDays = 7
    )

    @Test
    fun `IdentityRankHeroCard starts collapsed and toggles expanded details smoothly`() {
        val evolution = IdentityEvolutionEngine.evaluate(
            habits = emptyList(),
            awarenessByDay = emptyMap(),
            restDayEpochDays = emptySet()
        )
        var roadmapOpened = false

        composeTestRule.setContent {
            var expanded by remember { mutableStateOf(false) }
            MaterialTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    IdentityRankHeroCard(
                        evolution = evolution,
                        completedToday = 3,
                        totalHabits = 6,
                        bestActiveStreak = 5,
                        monkModeStartEpochDay = 0L,
                        customNextReward = "",
                        cardStyle = CardDesignStyle.SOFT_ELEVATED,
                        isExpanded = expanded,
                        onToggleExpanded = { expanded = !expanded },
                        onOpenRoadmap = { roadmapOpened = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Collapsed by default: header visible, expanded content absent
        composeTestRule.onNodeWithTag("rank_card_expand_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rank_card_expanded_content").assertDoesNotExist()

        // Tap to expand -> reveals 4 pillars & roadmap button
        composeTestRule.onNodeWithTag("rank_card_expand_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rank_card_expanded_content").assertIsDisplayed()
        composeTestRule.onNodeWithText("4 Sütunlu Karakter Dengesi").performScrollTo().assertIsDisplayed()

        // Tap roadmap inside expanded body
        composeTestRule.onNodeWithTag("rank_card_open_roadmap").performScrollTo().performClick()
        assertTrue(roadmapOpened)

        // Tap header again to collapse
        composeTestRule.onNodeWithTag("rank_card_expand_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rank_card_expanded_content").assertDoesNotExist()
    }

    @Test
    fun `DirectInputHabitRow shows inline auto-saving numeric field without Yes or No buttons`() {
        val savedValues = mutableListOf<Double>()
        val item = sampleDashboardItem(
            id = 7L,
            title = "Sigara",
            type = HabitType.BAD,
            targetValue = 10.0,
            targetUnit = "adet",
            todayMeasuredValue = null
        )

        composeTestRule.setContent {
            MaterialTheme {
                DirectInputHabitRow(
                    item = item,
                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                    isHighlighted = false,
                    onOpenQuickModal = {},
                    onCompletePrimary = {},
                    onMarkNo = {},
                    onAutoSaveNumericValue = { savedValues.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sigara").assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_num_input_7").assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_yes_7").assertDoesNotExist()
        composeTestRule.onNodeWithTag("direct_no_7").assertDoesNotExist()

        // Type directly into inline numeric field -> auto-saves after debounce
        composeTestRule.onNodeWithTag("direct_num_input_7").performTextInput("8")
        composeTestRule.mainClock.advanceTimeBy(450)
        composeTestRule.waitForIdle()
        assertTrue(savedValues.contains(8.0))

        // Tap + button -> immediately saves 9.0
        composeTestRule.onNodeWithTag("direct_num_plus_7").performClick()
        assertEquals(9.0, savedValues.last(), 0.001)
    }

    @Test
    fun `DirectInputHabitRow shows clean Yes and No inline toggle for non-numeric habit`() {
        var yesClicked = false
        var noClicked = false
        val item = sampleDashboardItem(
            id = 9L,
            title = "Sabah Yürüyüşü",
            type = HabitType.GOOD,
            targetValue = null
        )

        composeTestRule.setContent {
            MaterialTheme {
                DirectInputHabitRow(
                    item = item,
                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                    isHighlighted = false,
                    onOpenQuickModal = {},
                    onCompletePrimary = { yesClicked = true },
                    onMarkNo = { noClicked = true },
                    onAutoSaveNumericValue = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sabah Yürüyüşü").assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_yes_9").performClick()
        assertTrue(yesClicked)

        composeTestRule.onNodeWithTag("direct_no_9").performClick()
        assertTrue(noClicked)
    }
}
