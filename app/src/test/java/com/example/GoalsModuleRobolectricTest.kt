package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.GoalMetricMode
import com.example.data.local.GoalTimeframe
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.PlanAndInsightsRepository
import com.example.domain.model.GoalProgressEngine
import com.example.domain.model.LocalDayHelper
import com.example.ui.plan.GoalEditorBottomSheet
import com.example.ui.plan.GoalTimeframeFilter
import com.example.ui.plan.GoalsTabContent
import com.example.ui.plan.PlanNotesTab
import com.example.ui.plan.PlanNotesUiState
import com.example.ui.plan.QuickGoalTemplate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GoalsModuleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `GoalProgressEngine evaluates all 5 metric modes accurately`() {
        val today = 20_500L
        val start = today - 9L
        val end = today + 20L

        val gameHabit = HabitEntity(
            id = 1L,
            title = "Oyun Oynamak",
            type = HabitType.BAD
        )
        val smokeHabit = HabitEntity(
            id = 2L,
            title = "Sigara",
            type = HabitType.BAD,
            targetValue = 10.0,
            targetUnit = "adet"
        )
        val bookHabit = HabitEntity(
            id = 3L,
            title = "Kitap Oku",
            type = HabitType.GOOD,
            targetValue = 20.0,
            targetUnit = "sayfa"
        )

        val logs = listOf(
            // Game habit: 3 avoided days inside window, 1 outside window
            HabitLogEntity(habitId = 1L, dateEpochDay = start, status = HabitLogStatus.AVOIDED),
            HabitLogEntity(habitId = 1L, dateEpochDay = start + 1, status = HabitLogStatus.AVOIDED),
            HabitLogEntity(habitId = 1L, dateEpochDay = start + 2, status = HabitLogStatus.AVOIDED),
            HabitLogEntity(habitId = 1L, dateEpochDay = start + 3, status = HabitLogStatus.SKIPPED),
            HabitLogEntity(habitId = 1L, dateEpochDay = start - 5, status = HabitLogStatus.AVOIDED),
            // Smoke habit: 8, 10, 6 -> avg 8.0 <= 10.0
            HabitLogEntity(habitId = 2L, dateEpochDay = start, status = HabitLogStatus.AVOIDED, measuredValue = 8.0),
            HabitLogEntity(habitId = 2L, dateEpochDay = start + 1, status = HabitLogStatus.AVOIDED, measuredValue = 10.0),
            HabitLogEntity(habitId = 2L, dateEpochDay = start + 2, status = HabitLogStatus.AVOIDED, measuredValue = 6.0),
            // Book habit: 25 + 35 + 40 = 100 pages over 3 days
            HabitLogEntity(habitId = 3L, dateEpochDay = start, status = HabitLogStatus.FULL, measuredValue = 25.0),
            HabitLogEntity(habitId = 3L, dateEpochDay = start + 1, status = HabitLogStatus.FULL, measuredValue = 35.0),
            HabitLogEntity(habitId = 3L, dateEpochDay = start + 2, status = HabitLogStatus.TWO_MINUTE, measuredValue = 40.0)
        )

        // 1. QUIT_CLEAN_DAYS
        val quitGoal = GoalEntity(
            id = 10L,
            title = "Bu ay oyunu bırak",
            timeframe = GoalTimeframe.MONTHLY,
            metricMode = GoalMetricMode.QUIT_CLEAN_DAYS,
            linkedHabitId = 1L,
            targetValue = 30.0,
            unit = "temiz gün",
            startEpochDay = start,
            endEpochDay = end
        )
        val quitEval = GoalProgressEngine.evaluate(quitGoal, gameHabit, logs, todayEpochDay = today)
        assertEquals(3.0, quitEval.currentDisplayValue, 0.001)
        assertEquals(10, quitEval.progressPercent)
        assertEquals(20, quitEval.daysRemaining)
        assertFalse(quitEval.isAutoAchieved)

        // 2. REDUCE_AVG_UNDER
        val reduceGoal = GoalEntity(
            id = 11L,
            title = "Sigarayı 10 altına düşür",
            timeframe = GoalTimeframe.MONTHLY,
            metricMode = GoalMetricMode.REDUCE_AVG_UNDER,
            linkedHabitId = 2L,
            targetValue = 10.0,
            unit = "adet",
            startEpochDay = start,
            endEpochDay = end
        )
        val reduceEval = GoalProgressEngine.evaluate(reduceGoal, smokeHabit, logs, todayEpochDay = today)
        assertEquals(8.0, reduceEval.currentDisplayValue, 0.001)
        assertTrue(reduceEval.progressPercent >= 60)
        assertTrue(reduceEval.metricSummaryText.contains("3/3g hedefte"))

        // 3. HABIT_TOTAL_SUM
        val sumGoal = GoalEntity(
            id = 12L,
            title = "100 sayfa oku",
            timeframe = GoalTimeframe.WEEKLY,
            metricMode = GoalMetricMode.HABIT_TOTAL_SUM,
            linkedHabitId = 3L,
            targetValue = 100.0,
            unit = "sayfa",
            startEpochDay = start,
            endEpochDay = end
        )
        val sumEval = GoalProgressEngine.evaluate(sumGoal, bookHabit, logs, todayEpochDay = today)
        assertEquals(100.0, sumEval.currentDisplayValue, 0.001)
        assertEquals(100, sumEval.progressPercent)
        assertTrue(sumEval.isAutoAchieved)

        // 4. HABIT_COMPLETION_DAYS
        val daysGoal = GoalEntity(
            id = 13L,
            title = "6 gün kitap oku",
            timeframe = GoalTimeframe.WEEKLY,
            metricMode = GoalMetricMode.HABIT_COMPLETION_DAYS,
            linkedHabitId = 3L,
            targetValue = 6.0,
            unit = "gün",
            startEpochDay = start,
            endEpochDay = end
        )
        val daysEval = GoalProgressEngine.evaluate(daysGoal, bookHabit, logs, todayEpochDay = today)
        assertEquals(3.0, daysEval.currentDisplayValue, 0.001)
        assertEquals(50, daysEval.progressPercent)

        // 5. MANUAL_PROGRESS (numeric)
        val manualGoal = GoalEntity(
            id = 14L,
            title = "Yılda 12 kitap bitir",
            timeframe = GoalTimeframe.YEARLY,
            metricMode = GoalMetricMode.MANUAL_PROGRESS,
            linkedHabitId = null,
            targetValue = 12.0,
            currentManualValue = 6.0,
            unit = "kitap",
            startEpochDay = start,
            endEpochDay = end
        )
        val manualEval = GoalProgressEngine.evaluate(manualGoal, null, logs, todayEpochDay = today)
        assertEquals(6.0, manualEval.currentDisplayValue, 0.001)
        assertEquals(50, manualEval.progressPercent)
    }

    @Test
    fun `Room repository updates habit-linked goal live and auto-completes manual goal at target`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = UserPreferencesStore(context)
        val repo = PlanAndInsightsRepository(
            planAndReviewDao = db.planAndReviewDao(),
            habitDao = db.habitDao(),
            awarenessDao = db.awarenessDao(),
            preferencesStore = prefs
        )

        val today = LocalDayHelper.todayEpochDay()
        val habitId = db.habitDao().insertHabit(
            HabitEntity(
                title = "Oyun Oynamak",
                type = HabitType.BAD
            )
        )

        val (startDay, endDay) = GoalProgressEngine.defaultPeriodBounds(GoalTimeframe.MONTHLY, today)
        val linkedGoalId = repo.saveGoal(
            existing = null,
            title = "Bu ay oyunu bırak",
            motivationNote = "Zamanımı geri alıyorum",
            timeframe = GoalTimeframe.MONTHLY,
            metricMode = GoalMetricMode.QUIT_CLEAN_DAYS,
            linkedHabitId = habitId,
            targetValue = 30.0,
            unit = "temiz gün",
            startEpochDay = startDay,
            endEpochDay = endDay
        )

        val initialItems = repo.observeGoalProgressItems().first()
        val initialLinked = initialItems.first { it.goal.id == linkedGoalId }
        assertEquals(0.0, initialLinked.currentDisplayValue, 0.001)

        // Log 2 avoided days in the goal window
        db.habitDao().upsertLog(
            HabitLogEntity(habitId = habitId, dateEpochDay = today, status = HabitLogStatus.AVOIDED)
        )
        db.habitDao().upsertLog(
            HabitLogEntity(habitId = habitId, dateEpochDay = today + 1, status = HabitLogStatus.AVOIDED)
        )

        val updatedItems = repo.observeGoalProgressItems().first()
        val updatedLinked = updatedItems.first { it.goal.id == linkedGoalId }
        assertEquals(2.0, updatedLinked.currentDisplayValue, 0.001)

        // Create a manual goal with target 2 and increment twice -> auto-completes
        val manualGoalId = repo.saveGoal(
            existing = null,
            title = "2 proje teslim et",
            motivationNote = "",
            timeframe = GoalTimeframe.WEEKLY,
            metricMode = GoalMetricMode.MANUAL_PROGRESS,
            linkedHabitId = null,
            targetValue = 2.0,
            unit = "proje",
            startEpochDay = today,
            endEpochDay = today + 6
        )
        val savedManual = db.planAndReviewDao().getAllGoalsOnce().first { it.id == manualGoalId }
        repo.updateManualGoalProgress(savedManual, 2.0)

        val afterManual = db.planAndReviewDao().getAllGoalsOnce().first { it.id == manualGoalId }
        assertEquals(2.0, afterManual.currentManualValue, 0.001)
        assertTrue(afterManual.isCompleted)

        db.close()
    }

    @Test
    fun `GoalsTabContent renders hero, timeframe filters, and instant manual progress controls`() {
        val today = LocalDayHelper.todayEpochDay()
        val manualGoal = GoalEntity(
            id = 42L,
            title = "Yılda 12 kitap bitir",
            motivationNote = "Zihnimi besliyorum",
            timeframe = GoalTimeframe.YEARLY,
            metricMode = GoalMetricMode.MANUAL_PROGRESS,
            linkedHabitId = null,
            targetValue = 12.0,
            currentManualValue = 3.0,
            unit = "kitap",
            startEpochDay = today,
            endEpochDay = today + 364
        )
        val progressItem = GoalProgressEngine.evaluate(manualGoal, null, emptyList(), todayEpochDay = today)

        var lastDelta: Double? = null
        var selectedFilter: GoalTimeframeFilter? = null
        var toggledGoalId: Long? = null

        val uiState = PlanNotesUiState(
            activeTab = PlanNotesTab.GOALS,
            allGoals = listOf(progressItem),
            filteredGoals = listOf(progressItem)
        )

        composeTestRule.setContent {
            MaterialTheme {
                GoalsTabContent(
                    state = uiState,
                    onSelectTimeframeFilter = { selectedFilter = it },
                    onSetShowCompleted = {},
                    onOpenNewGoal = {},
                    onEditGoal = {},
                    onApplyQuickTemplate = {},
                    onAdjustManualProgress = { _, delta -> lastDelta = delta },
                    onToggleGoalCompleted = { toggledGoalId = it.id }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("goals_overview_hero").assertIsDisplayed()
        composeTestRule.onNodeWithTag("goal_card_42").assertIsDisplayed()
        composeTestRule.onNodeWithText("Yılda 12 kitap bitir").assertIsDisplayed()

        // Tap timeframe filter chip
        composeTestRule.onNodeWithTag("goals_tf_filter_yearly").performClick()
        assertEquals(GoalTimeframeFilter.YEARLY, selectedFilter)

        // Scroll card fully into view and tap instant +1 manual progress button
        composeTestRule.onNodeWithTag("goals_list").performScrollToNode(hasTestTag("goal_card_42"))
        composeTestRule.onNodeWithTag("goal_plus_42").performClick()
        assertEquals(1.0, lastDelta ?: 0.0, 0.001)

        // Tap complete toggle
        composeTestRule.onNodeWithTag("goal_complete_42").performClick()
        assertEquals(42L, toggledGoalId)
    }

    @Test
    fun `GoalsTabContent empty state offers 1-tap quick templates`() {
        var appliedTemplate: QuickGoalTemplate? = null
        val smokeHabit = HabitEntity(
            id = 5L,
            title = "Sigara",
            type = HabitType.BAD,
            targetValue = 10.0,
            targetUnit = "adet"
        )
        val emptyState = PlanNotesUiState(
            activeTab = PlanNotesTab.GOALS,
            allGoals = emptyList(),
            filteredGoals = emptyList(),
            activeHabitsForGoals = listOf(smokeHabit)
        )

        composeTestRule.setContent {
            MaterialTheme {
                GoalsTabContent(
                    state = emptyState,
                    onSelectTimeframeFilter = {},
                    onSetShowCompleted = {},
                    onOpenNewGoal = {},
                    onEditGoal = {},
                    onApplyQuickTemplate = { appliedTemplate = it },
                    onAdjustManualProgress = { _, _ -> },
                    onToggleGoalCompleted = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("goals_empty_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("goal_quick_template_0").performClick()
        assertTrue(appliedTemplate != null)
    }

    @Test
    fun `GoalEditorBottomSheet creates free 90-day goal cleanly`() {
        var savedTitle: String? = null
        var savedTimeframe: GoalTimeframe? = null
        var savedMode: GoalMetricMode? = null

        composeTestRule.setContent {
            MaterialTheme {
                GoalEditorBottomSheet(
                    existing = null,
                    activeHabits = emptyList(),
                    onDismiss = {},
                    onSave = { title, _, tf, mode, _, _, _, _, _ ->
                        savedTitle = title
                        savedTimeframe = tf
                        savedMode = mode
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("goal_tf_quarter_90").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("goal_title_input").performScrollTo().performTextInput("90 günde 5 kg ver")
        composeTestRule.onNodeWithTag("goal_save_btn").performScrollTo().performClick()

        assertEquals("90 günde 5 kg ver", savedTitle)
        assertEquals(GoalTimeframe.QUARTER_90, savedTimeframe)
        assertEquals(GoalMetricMode.MANUAL_PROGRESS, savedMode)
    }

    @Test
    fun `SampleGoalsSeeder seeds all 4 timeframes, links existing habits, and stays idempotent`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val gameId = db.habitDao().insertHabit(HabitEntity(title = "Oyun Oynamak", type = HabitType.BAD))
        val smokeId = db.habitDao().insertHabit(
            HabitEntity(title = "Sigara", type = HabitType.BAD, targetValue = 10.0, targetUnit = "adet")
        )
        val bookId = db.habitDao().insertHabit(
            HabitEntity(title = "Kitap Oku", type = HabitType.GOOD, targetValue = 20.0, targetUnit = "sayfa")
        )

        val insertedFirst = com.example.data.local.SampleGoalsSeeder.seedIfNeeded(db)
        assertEquals(7, insertedFirst)

        val goals = db.planAndReviewDao().getAllGoalsOnce()
        assertEquals(7, goals.size)
        // Covers all 4 timeframes
        assertEquals(GoalTimeframe.entries.toSet(), goals.map { it.timeframe }.toSet())
        // Has both active and completed examples
        assertTrue(goals.any { !it.isCompleted })
        assertTrue(goals.any { it.isCompleted })
        // Auto-links matching habits
        assertTrue(goals.any { it.linkedHabitId == gameId && it.metricMode == GoalMetricMode.QUIT_CLEAN_DAYS })
        assertTrue(goals.any { it.linkedHabitId == smokeId && it.metricMode == GoalMetricMode.REDUCE_AVG_UNDER })
        assertTrue(goals.any { it.linkedHabitId == bookId && it.metricMode == GoalMetricMode.HABIT_TOTAL_SUM })

        // Calling again does not duplicate
        val insertedSecond = com.example.data.local.SampleGoalsSeeder.seedIfNeeded(db)
        assertEquals(0, insertedSecond)
        assertEquals(7, db.planAndReviewDao().getAllGoalsOnce().size)

        db.close()
    }
}
