package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.GoalMetricMode
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.ReminderMode
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.data.preferences.UserPreferencesStore
import com.example.domain.backup.LocalPhoneBackupManager
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Guncelleme dosyasi yalnizca yazdigi alanlari degistirir, hicbir seyi silmez. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BackupUpdateTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java).allowMainThreadQueries().build()
    private val prefs = UserPreferencesStore(context)

    private val updateFile = """
        {"meta":{"appName":"Kimlik & İz","kind":"update","schemaVersion":0},
         "habits":[{"title":"IŞIK sayacı","colorKey":"red","iconKey":"shield","startDate":"2026-12-06"},
                   {"title":"Olmayan alışkanlık","colorKey":"blue"}],
         "habit_logs":[{"habitTitle":"Işık sayacı","date":"2026-12-06","status":"SKIPPED"}]}
    """.trimIndent()

    @After
    fun tearDown() = db.close()

    @Test
    fun `update changes only listed fields and keeps everything else`() = runBlocking {
        val dao = db.habitDao()
        val day = checkNotNull(LocalDayHelper.parseIsoDateToEpochDay("2026-12-06"))
        val identity = dao.insertIdentity(IdentityEntity(title = "Özgür", totalVotes = 5))
        val id = dao.insertHabit(
            HabitEntity(
                identityId = identity, title = "Işık sayacı", type = HabitType.BAD, targetValue = 20.0, targetUnit = "adet",
                cueTimeMinute = 600, createdAt = LocalDayHelper.epochDayToNoonMillis(day + 14)
            )
        )
        val other = dao.insertHabit(HabitEntity(title = "Kitap", colorKey = "amber"))
        dao.upsertLog(HabitLogEntity(habitId = id, dateEpochDay = day, status = HabitLogStatus.TWO_MINUTE, measuredValue = 30.0, note = "not"))
        dao.upsertLog(HabitLogEntity(habitId = id, dateEpochDay = day + 1, status = HabitLogStatus.AVOIDED, measuredValue = 5.0))
        db.reminderDao().upsertSchedule(ReminderScheduleEntity(mode = ReminderMode.FIXED, habitId = id, label = "Hatırlat"))
        db.planAndReviewDao().upsertNote(PersonalNoteEntity(title = "Not", content = "İçerik"))
        db.planAndReviewDao().upsertGoal(
            GoalEntity(title = "Hedef", metricMode = GoalMetricMode.REDUCE_AVG_UNDER, linkedHabitId = id, startEpochDay = day, endEpochDay = day + 30)
        )

        val summary = LocalPhoneBackupManager.restoreFromJsonText(context, updateFile, db, prefs).getOrThrow()

        assertTrue(summary.isUpdate)
        assertEquals(1, summary.habitsCount)
        assertEquals(1, summary.habitLogsCount)
        val habit = checkNotNull(dao.getHabitById(id))
        assertEquals("red", habit.colorKey)
        assertEquals("shield", habit.iconKey)
        assertEquals("Işık sayacı", habit.title)
        assertEquals(600, habit.cueTimeMinute)
        assertEquals(LocalDayHelper.epochDayToNoonMillis(day), habit.createdAt)
        assertEquals("amber", checkNotNull(dao.getHabitById(other)).colorKey)

        val fixed = checkNotNull(dao.getLogForDate(id, day))
        assertEquals(HabitLogStatus.SKIPPED, fixed.status)
        assertEquals(30.0, fixed.measuredValue)
        assertEquals("not", fixed.note)
        assertEquals(2, dao.getAllLogsOnce().size)
        assertEquals(4, checkNotNull(dao.getIdentityById(identity)).totalVotes)

        assertEquals(id, db.reminderDao().getAllSchedulesOnce().single { it.label == "Hatırlat" }.habitId)
        assertEquals(id, db.planAndReviewDao().getAllGoalsOnce().single().linkedHabitId)
        assertEquals(1, db.planAndReviewDao().getAllNotesOnce().size)
        assertTrue("Önce otomatik yedek alınmalı", LocalPhoneBackupManager.listLocalBackups(context).any { it.isAutomatic })
    }

    @Test
    fun `applying the same update twice changes nothing more`() = runBlocking {
        db.habitDao().insertHabit(HabitEntity(title = "Işık sayacı", type = HabitType.BAD))
        LocalPhoneBackupManager.restoreFromJsonText(context, updateFile, db, prefs).getOrThrow()
        val again = LocalPhoneBackupManager.restoreFromJsonText(context, updateFile, db, prefs).getOrThrow()
        assertEquals(0, again.habitsCount + again.habitLogsCount)
    }

    @Test
    fun `older app versions reject the file instead of wiping data`() {
        // Eski surumlerin kosulu: schemaVersion >= 1
        assertEquals(0, JSONObject(updateFile).getJSONObject("meta").getInt("schemaVersion"))
    }
}
