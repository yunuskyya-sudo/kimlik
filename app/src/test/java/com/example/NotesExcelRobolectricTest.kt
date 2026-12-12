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
import com.example.data.local.entity.PersonalNoteEntity
import com.example.domain.export.NotesExcelManager
import com.example.domain.export.UnifiedExcelManager
import com.example.ui.plan.NotesExcelActionBar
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
class NotesExcelRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `NotesExcelManager exports only notes and round-trips multiline cards additively`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            ProtocolMigrationSeeder.seedIfNeeded(db)
            val initialNotes = db.planAndReviewDao().getAllNotesOnce()
            assertEquals(6, initialNotes.size) // 5 Kriz Karti + 1 Rahip Modu

            // Sadece Notlar Excel CSV uret (aliskanlik icermemeli)
            val csv = NotesExcelManager.buildNotesCsv(initialNotes)
            assertTrue(csv.startsWith("\"Başlık\";\"Kategori\";\"Durum\";\"İçerik\";\"Tarih\";\"Saat\""))
            assertTrue(csv.contains("Kriz Kartı 1 · Biyolojik Kontrol"))
            assertTrue(csv.contains("21 Günlük Rahip Modu Protokolü"))
            assertFalse(csv.contains("15 dk Sirkadiyen Toparlanma"))

            // Ayni dosyayi degistirmeden tekrar yukle -> mevcut notlar atlanmali (tekrar eklenmemeli)
            val repeatResult = NotesExcelManager.importNotesFromCsvText(csv, db.planAndReviewDao())
            assertEquals(0, repeatResult.addedCount)
            assertEquals(0, repeatResult.updatedCount)
            assertEquals(6, repeatResult.skippedCount)

            // Kullanici Excel'in altina kendi mevcut notlarini ekleyip geri yuklediginde
            val editedCsv = buildString {
                append(csv)
                appendLine("\"Kitap Özeti: Atomik Alışkanlıklar\";\"Kitap\";\"Sabitli\";\"%1 gelişim bileşik etki yaratır.\nSisteme odaklan.\";\"12.12.2026\";\"10:30\"")
                appendLine("\"Kişisel Hedef Notum\";\"Plan\";\"Aktif\";\"Her akşam 22:00 dijital kapanış.\";\"12.12.2026\";\"11:00\"")
            }
            val mergedResult = NotesExcelManager.importNotesFromCsvText(editedCsv, db.planAndReviewDao())
            assertEquals(2, mergedResult.addedCount)
            assertEquals(0, mergedResult.updatedCount)
            assertEquals(6, mergedResult.skippedCount)

            val allAfter = db.planAndReviewDao().getAllNotesOnce()
            assertEquals(8, allAfter.size)
            val atomicNote = allAfter.first { it.title == "Kitap Özeti: Atomik Alışkanlıklar" }
            assertEquals("Kitap", atomicNote.category)
            assertTrue(atomicNote.isPinned)
            assertTrue(atomicNote.content.contains("Sisteme odaklan."))
        } finally {
            db.close()
        }
    }

    @Test
    fun `NotesExcelManager imports simple 2-column and unified CSV filtering only notes`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val simpleCsv = """
                Başlık;İçerik
                Sabah İlkem;Güne telefon bakmadan başla.
                Akşam İlkem;Yatmadan önce 10 sayfa oku.
            """.trimIndent()
            val simpleRes = NotesExcelManager.importNotesFromCsvText(simpleCsv, db.planAndReviewDao())
            assertEquals(2, simpleRes.addedCount)

            val unifiedCsv = """
                "Kayıt Türü";"Tarih";"Saat";"Başlık";"Durum / Değer";"Hedef / Birim";"Kimlik / Kategori";"Not / İçerik"
                "Alışkanlık";"12.12.2026";"09:00";"Kitap Oku";"20 (Evet)";"20 sayfa";"Okur";""
                "Not";"12.12.2026";"10:00";"Sadece Not Satırı";"Sabitli";"";"Fikir";"Bu satir sadece not olarak gelmeli."
            """.trimIndent()
            val unifiedRes = NotesExcelManager.importNotesFromCsvText(unifiedCsv, db.planAndReviewDao())
            assertEquals(1, unifiedRes.addedCount)
            assertEquals(0, db.habitDao().getAllHabitsOnce().size)
            assertEquals(3, db.planAndReviewDao().getAllNotesOnce().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `UnifiedExcelManager routes Notes-only CSV to notes without creating habits`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val notesOnlyCsv = NotesExcelManager.buildNotesCsv(
                listOf(
                    PersonalNoteEntity(
                        title = "Dışarıdan Gelen Not",
                        category = "Kişisel",
                        isPinned = true,
                        content = "Mevcut verilerimi Excel ile ekliyorum."
                    )
                )
            )
            val summary = UnifiedExcelManager.importFromCsvText(db, notesOnlyCsv)
            assertEquals(0, summary.habitsImported)
            assertEquals(1, summary.notesImported)
            assertEquals(0, db.habitDao().getAllHabitsOnce().size)
            assertEquals(1, db.planAndReviewDao().getAllNotesOnce().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `NotesExcelActionBar triggers export, import, and share callbacks`() {
        var exportClicks = 0
        var importClicks = 0
        var shareClicks = 0

        composeTestRule.setContent {
            MaterialTheme {
                NotesExcelActionBar(
                    notesCount = 6,
                    onExportExcel = { exportClicks++ },
                    onImportExcel = { importClicks++ },
                    onShareExcel = { shareClicks++ }
                )
            }
        }

        composeTestRule.onNodeWithText("Not Kartları · Excel (CSV)").assertIsDisplayed()
        composeTestRule.onNodeWithText("6 kart").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notes_excel_export_btn").performClick()
        composeTestRule.onNodeWithTag("notes_excel_import_btn").performClick()
        composeTestRule.onNodeWithTag("notes_excel_share_btn").performClick()

        assertEquals(1, exportClicks)
        assertEquals(1, importClicks)
        assertEquals(1, shareClicks)
    }
}
