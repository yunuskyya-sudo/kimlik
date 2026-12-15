package com.example

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KimlikIzDatabase
import com.example.domain.export.UnifiedExcelManager
import com.example.ui.settings.SafeFilePickerHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShareAndPickerAcceptanceRobolectricTest {

    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    @Test
    fun `test a - WhatsApp DOC csv imports via UnifiedExcelManager and notes-only unified csv routes to notes`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val waMixedFile = File(context.cacheDir, "DOC-20261214-WA0000.csv")
        val waNotesOnlyFile = File(context.cacheDir, "DOC-20261214-WA0001.csv")

        try {
            waMixedFile.writeText(
                """
                "Kayıt Türü";"Tarih";"Saat";"Başlık";"Durum / Değer";"Hedef / Birim";"Kimlik / Kategori";"Not / İçerik"
                "Alışkanlık";"14.12.2026";"09:00";"Sabah Koşusu";"30 (Evet)";"30 dakika";"Sporcu";"WhatsApp'tan paylaşılan kayıt"
                "Not";"14.12.2026";"09:30";"WhatsApp Strateji Notu";"Sabitli";"";"Plan";"Doğrudan paylaşımla geldi"
                """.trimIndent(),
                Charsets.UTF_8
            )

            val res1 = UnifiedExcelManager.importFromUri(context, Uri.fromFile(waMixedFile), db)
            assertTrue("WhatsApp CSV import failed: ${res1.exceptionOrNull()}", res1.isSuccess)
            val summary1 = res1.getOrThrow()
            assertEquals(1, summary1.habitsImported)
            assertEquals(1, summary1.logsImported)
            assertEquals(1, summary1.notesImported)

            // Yalnizca "Not" satirlari iceren birlesik CSV gelirse sadece not yolunu kullanmali (yeni aliskanlik acmamali)
            waNotesOnlyFile.writeText(
                """
                "Kayıt Türü";"Tarih";"Saat";"Başlık";"Durum / Değer";"Hedef / Birim";"Kimlik / Kategori";"Not / İçerik"
                "Not";"14.12.2026";"11:00";"Sadece Not Kartı";"Aktif";"";"Fikir";"Yalnızca not satırı içerir"
                """.trimIndent(),
                Charsets.UTF_8
            )
            val res2 = UnifiedExcelManager.importFromUri(context, Uri.fromFile(waNotesOnlyFile), db)
            assertTrue(res2.isSuccess)
            val summary2 = res2.getOrThrow()
            assertEquals(0, summary2.habitsImported)
            assertEquals(0, summary2.logsImported)
            assertEquals(1, summary2.notesImported)
            assertEquals(1, db.habitDao().getAllHabitsOnce().size)
            assertEquals(2, db.planAndReviewDao().getAllNotesOnce().size)
        } finally {
            waMixedFile.delete()
            waNotesOnlyFile.delete()
            db.close()
        }
    }

    @Test
    fun `test b - 3-tier picker falls back to Chooser when OpenDocument and GetContent fail, and surfaces real error when all 3 fail`() {
        var chooserInvoked = false
        val errWhenTier3Succeeds = SafeFilePickerHelper.launchThreeStepPicker(
            openDocumentLauncher = { throw ActivityNotFoundException("No DocumentsUI") },
            getContentLauncher = { throw ActivityNotFoundException("No GetContent") },
            chooserLauncher = { chooserInvoked = true },
            sourceName = "UnitTest"
        )
        assertNull(errWhenTier3Succeeds)
        assertTrue("3. yol (Chooser) tetiklenmeliydi", chooserInvoked)

        val chooserIntent = SafeFilePickerHelper.buildChooserIntent("Dosya seç")
        assertEquals(Intent.ACTION_CHOOSER, chooserIntent.action)
        @Suppress("DEPRECATION")
        val targetIntent = chooserIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals(Intent.ACTION_GET_CONTENT, targetIntent!!.action)
        assertEquals("*/*", targetIntent.type)
        assertTrue(targetIntent.hasCategory(Intent.CATEGORY_OPENABLE))

        val realErrorMsg = SafeFilePickerHelper.launchThreeStepPicker(
            openDocumentLauncher = { throw ActivityNotFoundException("No DocumentsUI") },
            getContentLauncher = { throw ActivityNotFoundException("No GetContent") },
            chooserLauncher = { throw ActivityNotFoundException("No file app installed") },
            sourceName = "UnitTest"
        )
        assertNotNull(realErrorMsg)
        assertTrue(
            "Gercek istisna sinifi gorunmeliydi: $realErrorMsg",
            realErrorMsg!!.contains("ActivityNotFoundException")
        )
        assertTrue(
            "Gercek hata mesaji gorunmeliydi: $realErrorMsg",
            realErrorMsg.contains("No file app installed")
        )
    }

    @Test
    fun `test c - shared file received while logged out shows confirmation dialog after login and imports on confirm`() {
        val app = ApplicationProvider.getApplicationContext<KimlikIzApplication>()
        val waFile = File(app.cacheDir, "DOC-20261214-WA0000.csv")
        waFile.writeText(
            """
            "Kayıt Türü";"Tarih";"Saat";"Başlık";"Durum / Değer";"Hedef / Birim";"Kimlik / Kategori";"Not / İçerik"
            "Not";"14.12.2026";"12:00";"Giriş Sonrası Paylaşılan Not";"Sabitli";"";"Plan";"Girişten sonra onaylanıp eklendi"
            """.trimIndent(),
            Charsets.UTF_8
        )

        runBlocking {
            app.container.preferencesStore.setupPinLock("1234")
            app.container.preferencesStore.setLoggedIn(false)
        }

        val shareIntent = Intent(app, MainActivity::class.java).apply {
            action = Intent.ACTION_SEND
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, Uri.fromFile(waFile))
        }

        val scenario = ActivityScenario.launch<MainActivity>(shareIntent)
        try {
            composeTestRule.waitForIdle()
            // Giris yapilmadan once onay diyalogu henuz gosterilmemeli
            assertEquals(
                0,
                composeTestRule.onAllNodesWithTag("incoming_import_confirm_btn").fetchSemanticsNodes().size
            )

            // Kullanici giris yaptiginda bekleyen dosya icin onay diyalogu gorunmeli
            runBlocking {
                app.container.preferencesStore.setLoggedIn(true)
            }
            composeTestRule.waitUntil(timeoutMillis = 5_000L) {
                composeTestRule.onAllNodesWithTag("incoming_import_confirm_btn")
                    .fetchSemanticsNodes().isNotEmpty()
            }

            composeTestRule
                .onNodeWithText(
                    "DOC-20261214-WA0000.csv içe aktarılsın mı? Mevcut verilerin silinmez, yeni kayıtlar eklenir."
                )
                .assertIsDisplayed()

            composeTestRule.onNodeWithTag("incoming_import_confirm_btn").performClick()

            composeTestRule.waitUntil(timeoutMillis = 5_000L) {
                runBlocking {
                    app.container.database.planAndReviewDao().getAllNotesOnce()
                        .any { it.title == "Giriş Sonrası Paylaşılan Not" }
                }
            }
        } finally {
            scenario.close()
            waFile.delete()
        }
    }
}
