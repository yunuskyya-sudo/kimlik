package com.example

import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.domain.model.HabitMasteryEngine
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.LocalDayHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScheduleAndPauseProtectionTest {

    @Test
    fun customWeekdayMaskSchedulesOnlySelectedDays() {
        // 2026-06-01 is a Monday
        val monday = LocalDate.of(2026, 6, 1).toEpochDay()
        val habit = HabitEntity(
            id = 1L,
            identityId = 1L,
            title = "Spor",
            type = HabitType.GOOD,
            activeDaysMask = HabitEntity.MON_WED_FRI_MASK,
            frequencyPerWeek = 3,
            createdAt = LocalDayHelper.epochDayToNoonMillis(monday)
        )

        assertTrue(habit.isScheduledOnEpochDay(monday))       // Pzt
        assertFalse(habit.isScheduledOnEpochDay(monday + 1))  // Sal
        assertTrue(habit.isScheduledOnEpochDay(monday + 2))   // Car
        assertFalse(habit.isScheduledOnEpochDay(monday + 3))  // Per
        assertTrue(habit.isScheduledOnEpochDay(monday + 4))   // Cum
        assertFalse(habit.isScheduledOnEpochDay(monday + 5))  // Cmt
        assertFalse(habit.isScheduledOnEpochDay(monday + 6))  // Paz
        assertEquals("Pzt, Çar, Cum", habit.formattedScheduleLabel())
    }

    @Test
    fun pauseRangeProtectsDaysWithoutScoringPenalty() {
        val startDay = LocalDate.of(2026, 6, 1).toEpochDay()
        val pauseStart = startDay + 5L
        val pauseEnd = startDay + 9L // 5 gunluk tatil/ara
        val today = pauseEnd

        val habit = HabitEntity(
            id = 10L,
            identityId = 1L,
            title = "Kitap Okumak",
            type = HabitType.GOOD,
            activeDaysMask = HabitEntity.ALL_DAYS_MASK,
            frequencyPerWeek = 7,
            pauseStartEpochDay = pauseStart,
            pauseEndEpochDay = pauseEnd,
            createdAt = LocalDayHelper.epochDayToNoonMillis(startDay)
        )

        // Ilk 5 gun eksiksiz tamamlandi, sonraki 5 gun ara modunda kayit girilmedi
        val logs = (0L until 5L).map { offset ->
            HabitLogEntity(
                habitId = 10L,
                dateEpochDay = startDay + offset,
                status = HabitLogStatus.FULL,
                votesEarned = 1
            )
        }

        // Ara gunleri program disi gorunmeli, ara sonrasi tekrar aktiflesmeli
        assertTrue(habit.isPausedOnEpochDay(pauseStart))
        assertFalse(habit.isScheduledOnEpochDay(pauseStart))
        assertTrue(habit.isPausedOnEpochDay(pauseEnd))
        assertFalse(habit.isPausedOnEpochDay(pauseEnd + 1L))
        assertTrue(habit.isScheduledOnEpochDay(pauseEnd + 1L))

        // Mastery & Identity puanlari ara modunda dusmemeli (5 basarili gun korunmali)
        val mastery = HabitMasteryEngine.evaluateHistory(
            habit = habit,
            logs = logs,
            todayEpochDay = today
        )
        assertEquals(5, mastery.accumulatedDaysRounded)
        assertEquals(5, mastery.activeStreakDays)
        assertEquals(100, mastery.recent28RatePercent)

        val snapshot = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = listOf(habit),
            logsByHabitId = mapOf(10L to logs),
            todayEpochDay = today
        )
        assertEquals(5, snapshot.accumulationDaysRounded)
        assertTrue(snapshot.consistencyPercent >= 95)
    }

    @Test
    fun indefinitePauseKeepsHabitPausedForFutureDays() {
        val startDay = LocalDate.of(2026, 6, 1).toEpochDay()
        val habit = HabitEntity(
            id = 11L,
            identityId = 1L,
            title = "Koşu",
            type = HabitType.GOOD,
            pauseStartEpochDay = startDay + 2L,
            pauseEndEpochDay = null,
            createdAt = LocalDayHelper.epochDayToNoonMillis(startDay)
        )

        assertFalse(habit.isPausedOnEpochDay(startDay + 1L))
        assertTrue(habit.isPausedOnEpochDay(startDay + 2L))
        assertTrue(habit.isPausedOnEpochDay(startDay + 100L))
        assertFalse(habit.isScheduledOnEpochDay(startDay + 100L))
    }
}
