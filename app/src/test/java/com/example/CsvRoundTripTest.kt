package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.entity.AwarenessEntryEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.domain.export.ImportMergeMode
import com.example.domain.export.UnifiedExcelManager
import com.example.domain.model.HabitMasteryEngine
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Disa aktar -> bos telefona ice aktar -> ayni veri. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CsvRoundTripTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val source = newDb()
    private val target = newDb()
    private val today = LocalDayHelper.todayEpochDay()

    private fun newDb() = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    @After
    fun tearDown() {
        source.close()
        target.close()
    }

    /** Dosyada saniye tutulmaz; dakikaya yuvarlanmis zaman kullanilir. */
    private fun at(day: Long, hour: Int) =
        LocalDayHelper.epochDayToNoonMillis(day) + (hour - 12) * 3_600_000L

    private suspend fun fillSource() {
        val dao = source.habitDao()
        val reader = dao.insertIdentity(IdentityEntity(title = "Bilinçli Okur"))
        val book = dao.insertHabit(
            HabitEntity(
                identityId = reader, title = "Kitap; \"iyi\" okuma", targetValue = 12.25, targetUnit = "sayfa",
                twoMinuteVersion = "Bir sayfa oku", createdAt = at(today - 40, 9)
            )
        )
        val smoking = dao.insertHabit(
            HabitEntity(
                type = HabitType.BAD, title = "Sigara", targetValue = 15.0, targetUnit = "dal",
                twoMinuteVersion = "Balkona çıkma", createdAt = at(today - 30, 10)
            )
        )
        val calm = dao.insertHabit(
            HabitEntity(title = "Meditasyon", twoMinuteVersion = "Üç nefes", createdAt = at(today - 20, 7))
        )
        listOf(
            HabitLogEntity(habitId = book, dateEpochDay = today - 9, status = HabitLogStatus.FULL, measuredValue = 20.125, note = "Çok iyi;\n\"ikinci satır\""),
            HabitLogEntity(habitId = book, dateEpochDay = today - 8, status = HabitLogStatus.TWO_MINUTE, measuredValue = 5.0),
            HabitLogEntity(habitId = book, dateEpochDay = today - 7, status = HabitLogStatus.TWO_MINUTE),
            HabitLogEntity(habitId = book, dateEpochDay = today - 6, status = HabitLogStatus.SKIPPED, votesEarned = 0),
            HabitLogEntity(habitId = smoking, dateEpochDay = today - 5, status = HabitLogStatus.AVOIDED, measuredValue = 0.0),
            HabitLogEntity(habitId = smoking, dateEpochDay = today - 4, status = HabitLogStatus.SKIPPED, votesEarned = 0, measuredValue = 22.0),
            HabitLogEntity(habitId = calm, dateEpochDay = today - 3, status = HabitLogStatus.TWO_MINUTE),
            HabitLogEntity(habitId = calm, dateEpochDay = today - 2, status = HabitLogStatus.FULL)
        ).forEach { dao.upsertLog(it.copy(completedAt = at(it.dateEpochDay, 20))) }

        source.planAndReviewDao().upsertNote(
            PersonalNoteEntity(title = "İlke", content = "Küçük; ama her gün", category = "Strateji", isPinned = true, updatedAt = at(today - 1, 11))
        )
        source.awarenessDao().upsertReflectionNote(
            ReflectionNoteEntity(dateEpochDay = today - 1, content = "Şükür ve ıslık", updatedAt = at(today - 1, 22))
        )
        source.awarenessDao().insertEntry(
            AwarenessEntryEntity(createdAt = at(today - 1, 15), activityCustomText = "Mola", overallIntensity = 7, isUrgeTriggered = true)
        )
    }

    private suspend fun snapshot(db: KimlikIzDatabase): List<String> {
        val identities = db.habitDao().getAllIdentitiesOnce().associate { it.id to it.title }
        val habits = db.habitDao().getAllHabitsOnce()
        val titles = habits.associate { it.id to it.title }
        val logs = db.habitDao().getAllLogsOnce()
        return buildList {
            habits.forEach { h ->
                add("H|${h.title}|${h.type}|${h.targetValue}|${h.targetUnit}|${h.identityId?.let(identities::get)}|${h.twoMinuteVersion}|${h.createdAt}")
                // Ayni veri ayni seviyeyi vermeli
                add("S|${h.title}|${HabitMasteryEngine.evaluateHistory(h, logs.filter { it.habitId == h.id }, today)}")
            }
            logs.forEach { add("L|${titles[it.habitId]}|${it.dateEpochDay}|${it.status}|${it.measuredValue}|${it.votesEarned}|${it.note}|${it.completedAt}") }
            db.planAndReviewDao().getAllNotesOnce().forEach { add("N|${it.title}|${it.content}|${it.category}|${it.isPinned}|${it.updatedAt}") }
            db.awarenessDao().getAllReflectionsOnce().forEach { add("R|${it.dateEpochDay}|${it.content}") }
            db.awarenessDao().getAllEntriesOnce().forEach { add("F|${it.createdAt}|${it.activityCustomText}|${it.overallIntensity}|${it.isUrgeTriggered}") }
        }.sorted()
    }

    @Test
    fun `export then import into an empty phone gives the same data`() = runBlocking {
        fillSource()
        val csv = UnifiedExcelManager.buildAllDataCsv(source)
        UnifiedExcelManager.importFromCsvText(target, csv)

        assertEquals(snapshot(source).joinToString("\n"), snapshot(target).joinToString("\n"))
    }

    @Test
    fun `importing the same file twice adds nothing`() = runBlocking {
        fillSource()
        val csv = UnifiedExcelManager.buildAllDataCsv(source)
        UnifiedExcelManager.importFromCsvText(target, csv)
        val once = snapshot(target)
        val second = UnifiedExcelManager.importFromCsvText(target, csv, ImportMergeMode.ADD_SKIP_EXISTING)

        assertEquals(0, second.totalImported)
        assertEquals(once, snapshot(target))
    }

    @Test
    fun `file layout stays fixed`() = runBlocking {
        fillSource()
        val header = UnifiedExcelManager.buildAllDataCsv(source).lineSequence().first()
        assertEquals(
            "\"Kayıt Türü\";\"Tarih\";\"Saat\";\"Başlık\";\"Durum / Değer\";\"Hedef / Birim\";\"Kimlik / Kategori\";\"Not / İçerik\"",
            header
        )
    }
}
