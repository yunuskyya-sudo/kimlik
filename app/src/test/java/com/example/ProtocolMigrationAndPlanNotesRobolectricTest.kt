package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.ProtocolMigrationSeeder
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.domain.model.LocalDayHelper
import com.example.ui.plan.DailyTimeBlocksCard
import com.example.ui.plan.PersonalNoteCard
import com.example.ui.plan.PlanNotesTab
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProtocolMigrationAndPlanNotesRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `HabitEntity weekday mask schedules Monday through Friday only`() {
        val weekdayHabit = HabitEntity(
            title = "15 dk Sirkadiyen Toparlanma",
            frequencyPerWeek = 5,
            activeDaysMask = HabitEntity.WEEKDAYS_MASK
        )
        assertTrue(weekdayHabit.isWeekdaysOnly)

        // epochDay = 4 is Monday (1970-01-05) -> Mon..Fri = 4..8, Sat = 9, Sun = 10
        for (day in 4L..8L) {
            assertEquals(true, weekdayHabit.isScheduledOnEpochDay(day))
            assertTrue(LocalDayHelper.dayOfWeekIndexFromEpochDay(day) in 0..4)
        }
        assertFalse(weekdayHabit.isScheduledOnEpochDay(9L)) // Cumartesi
        assertFalse(weekdayHabit.isScheduledOnEpochDay(10L)) // Pazar
    }

    @Test
    fun `ProtocolMigrationSeeder seeds weekday circadian habit, Monk Mode note, and 5 Crisis cards idempotently`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            ProtocolMigrationSeeder.seedIfNeeded(db)
            ProtocolMigrationSeeder.seedIfNeeded(db) // Idempotent kontrol

            val circadian = db.habitDao().findActiveHabitByTitle(ProtocolMigrationSeeder.CIRCADIAN_HABIT_TITLE)
            assertNotNull(circadian)
            assertEquals(HabitEntity.WEEKDAYS_MASK, circadian!!.activeDaysMask)
            assertEquals(5, circadian.frequencyPerWeek)
            assertTrue(circadian.isWeekdaysOnly)

            // Tum seeded loglarin sadece hafta ici (0..4) gunlere ait oldugunu dogrula
            val logs = db.habitDao().getAllLogsOnce().filter { it.habitId == circadian.id }
            assertTrue(logs.isNotEmpty())
            assertTrue(logs.all { LocalDayHelper.dayOfWeekIndexFromEpochDay(it.dateEpochDay) in 0..4 })

            val notes = db.planAndReviewDao().getAllNotesOnce()
            val crisisNotes = notes.filter { it.category == ProtocolMigrationSeeder.CATEGORY_CRISIS }
            val monkNotes = notes.filter { it.category == ProtocolMigrationSeeder.CATEGORY_MONK_MODE }

            assertEquals(5, crisisNotes.size)
            assertTrue(crisisNotes.all { it.isPinned })
            assertEquals(1, monkNotes.size)
            assertEquals(ProtocolMigrationSeeder.MONK_MODE_NOTE_TITLE, monkNotes.first().title)
            assertTrue(monkNotes.first().isPinned)
        } finally {
            db.close()
        }
    }

    @Test
    fun `PlanNotesTab contains only Plan, Hedefler, and Notlar`() {
        assertEquals(
            listOf(PlanNotesTab.DAILY_PLAN, PlanNotesTab.GOALS, PlanNotesTab.NOTES),
            PlanNotesTab.entries
        )
    }

    @Test
    fun `DailyTimeBlocksCard displays all 5 blocks and toggles on click`() {
        var toggledBit = -1
        composeTestRule.setContent {
            MaterialTheme {
                DailyTimeBlocksCard(
                    blocksMask = 0b00001,
                    completedCount = 1,
                    onToggleBlock = { toggledBit = it }
                )
            }
        }

        composeTestRule.onNodeWithText("Günlük Saatlik Blok Şablonu").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 / 5").assertIsDisplayed()
        composeTestRule.onNodeWithTag("plan_block_2").performClick()
        assertEquals(2, toggledBit)
    }

    @Test
    fun `PersonalNoteCard renders structured Kriz card with badge and immediate action strip`() {
        val crisisNote = PersonalNoteEntity(
            id = 10L,
            title = "Kriz Kartı 1 · Biyolojik Kontrol",
            category = ProtocolMigrationSeeder.CATEGORY_CRISIS,
            isPinned = true,
            content = """
                DURUM TESPİTİ
                Ani bunalma geldiğinde önce biyolojiyi kontrol et.

                KRİTİK SORU
                Gerçek bir kriz mi yoksa dopamin düşüşü mü?

                HEMEN UYGULA
                • 1 büyük bardak soğuk su iç ve yüzüne soğuk su çarp.
            """.trimIndent()
        )

        composeTestRule.setContent {
            MaterialTheme {
                PersonalNoteCard(
                    note = crisisNote,
                    updatedLabel = "12 Ara, 10:00",
                    onClick = {},
                    onTogglePin = {},
                    onDelete = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("crisis_note_card_10").assertIsDisplayed()
        composeTestRule.onNodeWithText("KRİZ 01").assertIsDisplayed()
        composeTestRule.onNodeWithText("Biyolojik Kontrol").assertIsDisplayed()
        composeTestRule.onNodeWithText("HEMEN UYGULA").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 büyük bardak soğuk su iç ve yüzüne soğuk su çarp.").assertIsDisplayed()
    }

    @Test
    fun `PersonalNoteCard renders Monk Mode note card with phase chips`() {
        val monkNote = PersonalNoteEntity(
            id = 11L,
            title = ProtocolMigrationSeeder.MONK_MODE_NOTE_TITLE,
            category = ProtocolMigrationSeeder.CATEGORY_MONK_MODE,
            isPinned = true,
            content = "AMAÇ\n21 günlük yüksek odak dönemi boyunca dikkat dağıtıcıları sadeleştirmek."
        )

        composeTestRule.setContent {
            MaterialTheme {
                PersonalNoteCard(
                    note = monkNote,
                    updatedLabel = "12 Ara, 10:00",
                    onClick = {},
                    onTogglePin = {},
                    onDelete = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("monk_mode_note_card_11").assertIsDisplayed()
        composeTestRule.onNodeWithText("RAHİP MODU").assertIsDisplayed()
        composeTestRule.onNodeWithText("Faz 1 · 1–7").assertIsDisplayed()
        composeTestRule.onNodeWithText("Faz 2 · 8–14").assertIsDisplayed()
        composeTestRule.onNodeWithText("Faz 3 · 15–21").assertIsDisplayed()
    }
}
