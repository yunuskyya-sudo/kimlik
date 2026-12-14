package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.entity.IdentityEntity
import com.example.domain.export.UnifiedExcelManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExcelImportSafetyRobolectricTest {

    private fun buildMinimalXlsx(sharedStrings: List<String>, rows: List<List<String>>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            // xl/sharedStrings.xml
            zos.putNextEntry(ZipEntry("xl/sharedStrings.xml"))
            val sstXml = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                append("""<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
                sharedStrings.forEach { s ->
                    val esc = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    append("<si><t>$esc</t></si>")
                }
                append("</sst>")
            }
            zos.write(sstXml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // xl/worksheets/sheet1.xml
            zos.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            val sheetXml = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
                rows.forEachIndexed { rIdx, cols ->
                    val rowNum = rIdx + 1
                    append("""<row r="$rowNum">""")
                    cols.forEachIndexed { cIdx, cellVal ->
                        val colLetter = ('A' + cIdx).toString()
                        val sstIdx = sharedStrings.indexOf(cellVal)
                        if (sstIdx >= 0) {
                            append("""<c r="$colLetter$rowNum" t="s"><v>$sstIdx</v></c>""")
                        } else {
                            val esc = cellVal.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                            append("""<c r="$colLetter$rowNum" t="inlineStr"><is><t>$esc</t></is></c>""")
                        }
                    }
                    append("</row>")
                }
                append("</sheetData></worksheet>")
            }
            zos.write(sheetXml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    @Test
    fun `imports native xlsx spreadsheet cleanly without crashing`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val tempFile = File(context.cacheDir, "test_import_${System.nanoTime()}.xlsx")

        try {
            val header = listOf(
                "Kayıt Türü", "Tarih", "Saat", "Başlık",
                "Durum / Değer", "Hedef / Birim", "Kimlik / Kategori", "Not / İçerik"
            )
            val row1 = listOf(
                "Alışkanlık", "12.12.2026", "09:00", "Sabah Yürüyüşü",
                "30 (Evet)", "30 dakika", "Sağlıklı Yaşam", "Güne enerjik başladım"
            )
            val row2 = listOf(
                "Not", "12.12.2026", "10:15", "XLSX Notu",
                "Sabitli", "", "Plan", "Excel dosyasından doğrudan yüklendi"
            )
            val strings = (header + row1 + row2).distinct()
            tempFile.writeBytes(buildMinimalXlsx(strings, listOf(header, row1, row2)))

            val result = UnifiedExcelManager.importFromUri(context, Uri.fromFile(tempFile), db)
            assertTrue("XLSX import failed: ${result.exceptionOrNull()}", result.isSuccess)
            val summary = result.getOrThrow()
            assertEquals(1, summary.habitsImported)
            assertEquals(1, summary.logsImported)
            assertEquals(1, summary.notesImported)
            assertEquals(1, db.habitDao().getAllHabitsOnce().size)
            assertEquals(1, db.planAndReviewDao().getAllNotesOnce().size)
        } finally {
            tempFile.delete()
            db.close()
        }
    }

    @Test
    fun `rejects legacy xls and binary pdf with friendly error instead of crashing`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val xlsFile = File(context.cacheDir, "legacy_${System.nanoTime()}.xls")
        val pdfFile = File(context.cacheDir, "doc_${System.nanoTime()}.pdf")

        try {
            // OLE2 legacy .xls magic header
            xlsFile.writeBytes(byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(), 0xA1.toByte(), 0xB1.toByte(), 0x1A.toByte(), 0xE1.toByte()))
            val xlsRes = UnifiedExcelManager.importFromUri(context, Uri.fromFile(xlsFile), db)
            assertTrue(xlsRes.isFailure)
            assertTrue(xlsRes.exceptionOrNull()?.message.orEmpty().contains(".xls"))

            // PDF magic header
            pdfFile.writeBytes("%PDF-1.7\n1 0 obj\n".toByteArray(Charsets.US_ASCII))
            val pdfRes = UnifiedExcelManager.importFromUri(context, Uri.fromFile(pdfFile), db)
            assertTrue(pdfRes.isFailure)
            assertTrue(pdfRes.exceptionOrNull()?.message.orEmpty().contains("Desteklenmeyen"))
        } finally {
            xlsFile.delete()
            pdfFile.delete()
            db.close()
        }
    }

    @Test
    fun `handles Excel sep directive, duplicate identity collision, and 2-digit dates without FK crash`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            // Pre-insert an identity to trigger potential UNIQUE conflict on exact title match
            val existingId = db.habitDao().insertIdentity(
                IdentityEntity(title = "Bilinçli Okur", subtitle = "", iconKey = "menu_book")
            )
            assertTrue(existingId > 0L)

            val csvWithSepAndTwoDigitDate = """
                sep=;
                Kayıt Türü;Tarih;Saat;Başlık;Durum / Değer;Hedef / Birim;Kimlik / Kategori;Not / İçerik
                Alışkanlık;12.12.26;08:30;Kitap Okumak;25 (Evet);25 sayfa;Bilinçli Okur;2 haneli yıl testi
                Alışkanlık;01.01.1890;08:30;Kitap Okumak;10 (Evet);25 sayfa;Bilinçli Okur;Çok eski bozuk tarih güvenli olmalı
            """.trimIndent()

            val summary = UnifiedExcelManager.importFromCsvText(db, csvWithSepAndTwoDigitDate)
            assertEquals(1, summary.habitsImported)
            assertEquals(2, summary.logsImported)

            val habit = db.habitDao().getAllHabitsOnce().firstOrNull { it.title == "Kitap Okumak" }
            assertNotNull(habit)
            assertEquals(existingId, habit!!.identityId)

            // Verify all imported log dates are clamped within sane years (>= 2000-01-01 = epochDay 10957)
            val logs = db.habitDao().getAllLogsOnce()
            assertEquals(2, logs.size)
            assertTrue(logs.all { it.dateEpochDay >= 10957L })
        } finally {
            db.close()
        }
    }
}
