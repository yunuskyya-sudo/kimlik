package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.repository.HabitRepositoryImpl
import com.example.domain.model.CreateHabitDraft
import com.example.domain.model.LocalDayHelper
import com.example.ui.detail.InteractiveMonthlyHistoryCard
import com.example.ui.detail.PastDayEditBottomSheet
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PastDayHistoryEditorRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `InteractiveMonthlyHistoryCard selects yesterday shortcut and past calendar tile`() {
        val today = LocalDayHelper.epochDayOf(2026, 11, 15) // 15 Aralik 2026
        val yesterday = today - 1L
        val fiveDaysAgo = today - 5L
        val selectedDays = mutableListOf<Long>()

        val habit = HabitEntity(
            id = 1L,
            identityId = 1L,
            type = HabitType.GOOD,
            title = "Kitap Okumak",
            targetValue = null
        )

        composeTestRule.setContent {
            MaterialTheme {
                InteractiveMonthlyHistoryCard(
                    habit = habit,
                    logsByDay = mapOf(
                        yesterday to HabitLogEntity(
                            habitId = 1L,
                            dateEpochDay = yesterday,
                            status = HabitLogStatus.FULL,
                            votesEarned = 1
                        )
                    ),
                    isNumeric = false,
                    onSelectDay = { selectedDays.add(it) },
                    todayEpochDay = today
                )
            }
        }

        composeTestRule.onNodeWithTag("habit_detail_past_calendar_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("past_shortcut_day_1").performClick()
        composeTestRule.onNodeWithTag("history_day_cell_$fiveDaysAgo").performClick()

        assertEquals(listOf(yesterday, fiveDaysAgo), selectedDays)
    }

    @Test
    fun `PastDayEditBottomSheet saves numeric cigarette value for past day`() {
        val today = LocalDayHelper.epochDayOf(2026, 11, 15)
        val pastDay = today - 2L
        var savedValue: Double? = null
        var savedNote: String? = null

        val cigaretteHabit = HabitEntity(
            id = 2L,
            identityId = 1L,
            type = HabitType.BAD,
            title = "Sigara",
            targetValue = 20.0,
            targetUnit = "adet"
        )

        composeTestRule.setContent {
            MaterialTheme {
                PastDayEditBottomSheet(
                    habit = cigaretteHabit,
                    epochDay = pastDay,
                    existingLog = null,
                    isNumeric = true,
                    onDismiss = {},
                    onSaveStatus = { _, _ -> },
                    onSaveNumeric = { v, n ->
                        savedValue = v
                        savedNote = n
                    },
                    onClearDay = {},
                    todayEpochDay = today
                )
            }
        }

        composeTestRule.onNodeWithTag("past_day_numeric_input").performTextInput("14")
        composeTestRule.onNodeWithTag("past_day_note_input").performTextInput("Stresli akşam ama limitte kaldım")
        composeTestRule.onNodeWithTag("past_day_save_btn").performScrollTo().performClick()

        assertEquals(14.0, savedValue ?: -1.0, 0.001)
        assertEquals("Stresli akşam ama limitte kaldım", savedNote)
    }

    @Test
    fun `PastDayEditBottomSheet saves boolean status and supports clearing existing day`() {
        val today = LocalDayHelper.epochDayOf(2026, 11, 15)
        val pastDay = today - 1L
        var savedStatus: HabitLogStatus? = null
        var cleared = false

        val habit = HabitEntity(
            id = 3L,
            identityId = 1L,
            type = HabitType.GOOD,
            title = "Spor"
        )

        composeTestRule.setContent {
            MaterialTheme {
                PastDayEditBottomSheet(
                    habit = habit,
                    epochDay = pastDay,
                    existingLog = HabitLogEntity(
                        habitId = 3L,
                        dateEpochDay = pastDay,
                        status = HabitLogStatus.SKIPPED,
                        votesEarned = 0
                    ),
                    isNumeric = false,
                    onDismiss = {},
                    onSaveStatus = { status, _ -> savedStatus = status },
                    onSaveNumeric = { _, _ -> },
                    onClearDay = { cleared = true },
                    todayEpochDay = today
                )
            }
        }

        composeTestRule.onNodeWithTag("past_day_status_two_min").performClick()
        composeTestRule.onNodeWithTag("past_day_save_btn").performScrollTo().performClick()
        assertEquals(HabitLogStatus.TWO_MINUTE, savedStatus)

        composeTestRule.onNodeWithTag("past_day_clear_btn").performScrollTo().performClick()
        assertEquals(true, cleared)
    }

    @Test
    fun `HabitRepositoryImpl edits and clears past day log and recalculates detail reactively`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = HabitRepositoryImpl(
                habitDao = db.habitDao(),
                reminderDao = db.reminderDao(),
                onRescheduleRequested = {},
                onHabitsChanged = {}
            )
            val identityId = repo.addIdentity("Disiplinli")
            val habitId = db.habitDao().insertHabit(
                HabitEntity(
                    identityId = identityId,
                    type = HabitType.BAD,
                    title = "Sigara",
                    targetValue = 20.0,
                    targetUnit = "adet"
                )
            )
            val today = LocalDayHelper.todayEpochDay()
            val threeDaysAgo = today - 3L

            repo.logHabitWithValue(
                habitId = habitId,
                status = HabitLogStatus.AVOIDED,
                dateEpochDay = threeDaysAgo,
                measuredValue = 15.0,
                note = "Unutulan gün eklendi"
            )

            val detailAfterAdd = repo.observeHabitDetail(habitId).first()
            assertNotNull(detailAfterAdd)
            val pastLog = detailAfterAdd!!.allLogsByDay[threeDaysAgo]
            assertNotNull(pastLog)
            assertEquals(15.0, pastLog!!.measuredValue ?: -1.0, 0.001)
            assertEquals(HabitLogStatus.AVOIDED, pastLog.status)
            assertEquals(1, detailAfterAdd.totalCompletions)

            // Kaydi temizle -> kayit ve oy eksiksiz silinmeli
            repo.clearHabitLogForDay(habitId = habitId, dateEpochDay = threeDaysAgo)
            val detailAfterClear = repo.observeHabitDetail(habitId).first()
            assertNull(detailAfterClear!!.allLogsByDay[threeDaysAgo])
            assertEquals(0, detailAfterClear.totalCompletions)
        } finally {
            db.close()
        }
    }
}
