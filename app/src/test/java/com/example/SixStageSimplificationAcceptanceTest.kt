package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.entity.HabitLogEntity
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.HabitRepositoryImpl
import com.example.domain.backup.LocalPhoneBackupManager
import com.example.domain.export.ImportMergeMode
import com.example.domain.export.UnifiedExcelManager
import com.example.domain.model.CreateHabitDraft
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.LocalDayHelper
import com.example.domain.model.NowCardState
import com.example.domain.model.NowHabitSelector
import com.example.ui.security.AppLockTimeoutPolicy
import com.example.ui.today.TodayViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SixStageSimplificationAcceptanceTest {

    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    private lateinit var context: Context
    private lateinit var db: KimlikIzDatabase
    private lateinit var habitRepo: HabitRepositoryImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        habitRepo = HabitRepositoryImpl(
            habitDao = db.habitDao(),
            reminderDao = db.reminderDao(),
            onRescheduleRequested = {}
        )
        LocalPhoneBackupManager.getBackupDirectory(context).listFiles()?.forEach { it.delete() }
    }

    @After
    fun tearDown() {
        db.close()
        LocalPhoneBackupManager.getBackupDirectory(context).listFiles()?.forEach { it.delete() }
    }

    private fun draft(
        title: String,
        type: HabitType = HabitType.GOOD,
        cueTimeMinute: Int? = 8 * 60,
        twoMinuteVersion: String = "2 dakika başla.",
        targetValue: Double? = null,
        targetUnit: String = ""
    ) = CreateHabitDraft(
        identityId = null,
        type = type,
        title = title,
        cueTimeMinute = cueTimeMinute,
        cueLocation = "",
        anchorHabitText = "",
        triggerEnvironmentNote = "",
        temptationBundle = "",
        motivationRitual = "",
        avoidanceBenefitLabel = "",
        twoMinuteVersion = twoMinuteVersion,
        stage1Text = "",
        stage2Text = "",
        stage3Text = "",
        commitmentNote = "",
        microRewardText = "",
        contractPartnerName = "",
        contractConsequence = "",
        enableReminder = false,
        targetValue = targetValue,
        targetUnit = targetUnit
    )

    // --- AŞAMA 1 KABUL TESTLERİ ---

    @Test
    fun `stage 1a - yesterday habit logged via TodayViewModel updates score and returns to today`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KimlikIzApplication>()
        val habitId = habitRepo.createHabit(draft(title = "Akşam Esneme"))
        val today = LocalDayHelper.todayEpochDay()
        val yesterday = today - 1L

        val vm = TodayViewModel(
            habitRepository = habitRepo,
            preferencesStore = app.container.preferencesStore,
            currentMinuteProvider = { 17 * 60 }
        )

        val initialState = vm.uiState.awaitOnMain { it.allActiveHabits.isNotEmpty() }
        assertEquals(0, initialState.evolution.positiveVotes28)
        assertFalse(initialState.isEditingPastDay)

        vm.selectEditingDate(yesterday)
        val pastState = vm.uiState.awaitOnMain { it.isEditingPastDay && it.selectedDateEpochDay == yesterday }
        val itemOnYesterday = pastState.habits.first { it.habit.id == habitId }
        assertNull(itemOnYesterday.todayStatus)

        vm.toggleHabit(itemOnYesterday, HabitLogStatus.FULL)
        val afterToggle = vm.uiState.awaitOnMain { state ->
            state.selectedDateEpochDay == yesterday &&
                state.habits.firstOrNull { it.habit.id == habitId }?.todayStatus == HabitLogStatus.FULL
        }
        assertTrue(afterToggle.evolution.positiveVotes28 >= 1)
        assertTrue(afterToggle.evolution.accumulationDays > 0.0)

        vm.returnToToday()
        val backToday = vm.uiState.awaitOnMain { !it.isEditingPastDay && it.selectedDateEpochDay == today }
        assertEquals(today, backToday.selectedDateEpochDay)
    }

    @Test
    fun `stage 1b - importing same CSV twice in ADD_SKIP_EXISTING mode produces zero duplicates`() = runBlocking {
        val csv = """
            "Kayıt Türü";"Tarih";"Saat";"Başlık";"Durum / Değer";"Hedef / Birim";"Kimlik / Kategori";"Not / İçerik"
            "Alışkanlık";"14.12.2026";"08:00";"Sabah Meditasyonu";"Evet";"";"Bilge";"İlk not"
            "Not";"14.12.2026";"09:00";"Tekil Not";"Aktif";"";"Genel";"Bu not bir kez eklenmeli"
        """.trimIndent()

        val firstImport = UnifiedExcelManager.importFromCsvText(
            database = db,
            csvText = csv,
            mergeMode = ImportMergeMode.ADD_SKIP_EXISTING
        )
        assertEquals(1, firstImport.habitsImported)
        assertEquals(1, firstImport.logsImported)
        assertEquals(1, firstImport.notesImported)

        val habitsAfterFirst = db.habitDao().getAllHabitsOnce().size
        val logsAfterFirst = db.habitDao().getAllLogsOnce().size
        val notesAfterFirst = db.planAndReviewDao().getAllNotesOnce().size

        val secondImport = UnifiedExcelManager.importFromCsvText(
            database = db,
            csvText = csv,
            mergeMode = ImportMergeMode.ADD_SKIP_EXISTING
        )
        assertEquals(0, secondImport.logsImported)
        assertEquals(0, secondImport.notesImported)

        assertEquals(habitsAfterFirst, db.habitDao().getAllHabitsOnce().size)
        assertEquals(logsAfterFirst, db.habitDao().getAllLogsOnce().size)
        assertEquals(notesAfterFirst, db.planAndReviewDao().getAllNotesOnce().size)
    }

    @Test
    fun `stage 1c - REPLACE_WITH_BACKUP creates pre-wipe backup that restores original data`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KimlikIzApplication>()
        app.container.clearAllUserData()
        app.container.habitRepository.createHabit(draft(title = "Eski Özgün Alışkanlık"))

        val replacementCsv = """
            "Kayıt Türü";"Tarih";"Saat";"Başlık";"Durum / Değer";"Hedef / Birim";"Kimlik / Kategori";"Not / İçerik"
            "Alışkanlık";"14.12.2026";"10:00";"Yeni Gelen Alışkanlık";"Evet";"";"Üretici";""
        """.trimIndent()

        val importResult = app.container.importFromRawText(
            rawText = replacementCsv,
            mergeMode = ImportMergeMode.REPLACE_WITH_BACKUP
        )
        assertTrue(importResult.isSuccess)

        val habitsAfterReplace = app.container.database.habitDao().getAllHabitsOnce()
        assertTrue(habitsAfterReplace.any { it.title == "Yeni Gelen Alışkanlık" })
        assertFalse(habitsAfterReplace.any { it.title == "Eski Özgün Alışkanlık" })

        val backups = app.container.listLocalPhoneBackups()
        assertTrue("Değiştirme öncesi otomatik yedek oluşmalı", backups.isNotEmpty())

        val restoreRes = app.container.restoreFromLocalBackupFile(backups.first().absolutePath)
        assertTrue(restoreRes.isSuccess)

        val restoredHabits = app.container.database.habitDao().getAllHabitsOnce()
        assertTrue(restoredHabits.any { it.title == "Eski Özgün Alışkanlık" })
        assertFalse(restoredHabits.any { it.title == "Yeni Gelen Alışkanlık" })
    }

    @Test
    fun `stage 1d - local phone backups prune to max 7 files`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KimlikIzApplication>()
        repeat(9) { idx ->
            val created = LocalPhoneBackupManager.createLocalPhoneBackup(
                context = context,
                database = db,
                preferencesStore = app.container.preferencesStore,
                isAutomatic = true
            )
            assertTrue("Yedek #$idx başarısız: ${created.exceptionOrNull()}", created.isSuccess)
            Thread.sleep(5)
        }
        val stored = LocalPhoneBackupManager.listLocalBackups(context)
        assertEquals(LocalPhoneBackupManager.MAX_LOCAL_BACKUPS, stored.size)
        val jsonFiles = LocalPhoneBackupManager.getBackupDirectory(context)
            .listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.size ?: 0
        assertEquals(7, jsonFiles)
    }

    // --- AŞAMA 2 KABUL TESTLERİ ---

    @Test
    fun `stage 2a 2b 2c - 3 tabs only by default, advanced flag preserves data, Today marks habits without extra tab`() {
        val app = ApplicationProvider.getApplicationContext<KimlikIzApplication>()
        runBlocking {
            app.container.clearAllUserData()
            app.container.preferencesStore.disableLoginAccount()
            app.container.preferencesStore.setAdvancedFeaturesEnabled(false)
            app.container.habitRepository.createHabit(draft(title = "Günlük Okuma", cueTimeMinute = 9 * 60))
        }

        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            composeTestRule.waitUntil(timeoutMillis = 5_000L) {
                composeTestRule.onAllNodesWithTag("nav_today").fetchSemanticsNodes().isNotEmpty()
            }

            // 2a: Tam 3 sekme: Bugün, Notlar, Ben
            composeTestRule.onNodeWithTag("nav_today").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_plan_notes").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_me").assertIsDisplayed()
            assertEquals(0, composeTestRule.onAllNodesWithTag("nav_awareness").fetchSemanticsNodes().size)
            assertEquals(0, composeTestRule.onAllNodesWithTag("nav_settings").fetchSemanticsNodes().size)

            // 2c: Bugün ekranında liste doğrudan işaretlenebilir
            composeTestRule.onNodeWithText("Günlük Okuma").assertIsDisplayed()

            // Notlar sekmesinde Gelişmiş kapalıyken Plan/Hedefler gizli, tek liste + farkındalık butonu görünür
            composeTestRule.onNodeWithTag("nav_plan_notes").performClick()
            composeTestRule.waitUntil(timeoutMillis = 3_000L) {
                composeTestRule.onAllNodesWithTag("notes_add_awareness_btn").fetchSemanticsNodes().isNotEmpty()
            }
            assertEquals(0, composeTestRule.onAllNodesWithTag("tab_daily_plan").fetchSemanticsNodes().size)
            assertEquals(0, composeTestRule.onAllNodesWithTag("tab_goals").fetchSemanticsNodes().size)

            // 2b: Gelişmiş açılınca Plan/Hedefler görünür; kapatılınca veri silinmez
            runBlocking { app.container.preferencesStore.setAdvancedFeaturesEnabled(true) }
            composeTestRule.waitUntil(timeoutMillis = 3_000L) {
                composeTestRule.onAllNodesWithTag("tab_daily_plan").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithTag("tab_goals").assertIsDisplayed()

            runBlocking { app.container.preferencesStore.setAdvancedFeaturesEnabled(false) }
            composeTestRule.waitUntil(timeoutMillis = 3_000L) {
                composeTestRule.onAllNodesWithTag("tab_daily_plan").fetchSemanticsNodes().isEmpty()
            }
            val preservedHabits = runBlocking { app.container.database.habitDao().getAllHabitsOnce() }
            assertTrue(preservedHabits.any { it.title == "Günlük Okuma" })
        } finally {
            scenario.close()
        }
    }

    // --- AŞAMA 3 KABUL TESTLERİ ---

    @Test
    fun `stage 3a 3b 3c - no login on fresh install, 5-min lock skips file picker, legacy password preserved`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KimlikIzApplication>()
        app.container.preferencesStore.disableLoginAccount()

        // 3a: Varsayılan kurulumda kilit kapalı ve oturum açık
        val defaultPrefs = app.container.preferencesStore.preferencesFlow.first()
        assertFalse(defaultPrefs.loginEnabled)
        assertTrue(defaultPrefs.isLoggedIn)

        // 3b: >5 dk arka planda dosya seçici dönüşü kilidi tetiklemez, normal dönüş tetikler
        AppLockTimeoutPolicy.markExternalFlowLaunching()
        assertFalse(
            AppLockTimeoutPolicy.shouldLockOnResume(
                lockEnabled = true,
                lastBackgroundedAtMillis = 1_000L,
                nowMillis = 1_000L + 6 * 60 * 1000L,
                suppressNextLockCheck = AppLockTimeoutPolicy.consumeExternalFlowSuppression()
            )
        )
        assertTrue(
            AppLockTimeoutPolicy.shouldLockOnResume(
                lockEnabled = true,
                lastBackgroundedAtMillis = 1_000L,
                nowMillis = 1_000L + 6 * 60 * 1000L,
                suppressNextLockCheck = AppLockTimeoutPolicy.consumeExternalFlowSuppression()
            )
        )

        // 3c: Eski şifreli kullanıcı verisini kaybetmeden şifresiyle doğrulayabilir ve kilidi kapatabilir
        app.container.habitRepository.createHabit(draft(title = "Eski Kilitli Veri"))
        app.container.preferencesStore.setupLoginAccount("eski_kullanici", "sifre123")
        val legacyPrefs = app.container.preferencesStore.preferencesFlow.first()
        assertTrue(legacyPrefs.loginEnabled)
        assertTrue(legacyPrefs.isLegacyPasswordLock)
        assertTrue(
            UserPreferencesStore.verifyPassword(
                legacyPrefs.loginUsername,
                "sifre123",
                legacyPrefs.loginPasswordHash
            )
        )
        app.container.preferencesStore.disableLoginAccount()
        assertTrue(
            app.container.database.habitDao().getAllHabitsOnce().any { it.title == "Eski Kilitli Veri" }
        )
    }

    // --- AŞAMA 4 KABUL TESTLERİ ---

    @Test
    fun `stage 4a 4b 4c - Now card picks 17_30 Hareket at 17_00, advances on Done, shows AllDone`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KimlikIzApplication>()
        val movementId = habitRepo.createHabit(
            draft(title = "Hareket", cueTimeMinute = 17 * 60 + 30, twoMinuteVersion = "5 şınav çek.")
        )
        val readingId = habitRepo.createHabit(
            draft(title = "Kitap Oku", cueTimeMinute = 20 * 60, twoMinuteVersion = "2 sayfa oku.")
        )
        habitRepo.createHabit(
            draft(title = "Sigarayı Bırak", type = HabitType.BAD, cueTimeMinute = 17 * 60 + 10)
        )

        val vm = TodayViewModel(
            habitRepository = habitRepo,
            preferencesStore = app.container.preferencesStore,
            currentMinuteProvider = { 17 * 60 }
        )

        // 4a: Saat 17:00'de bırakma alışkanlığı hariç 17:30 Hareket seçilmeli
        val state1 = vm.uiState.awaitOnMain { it.nowCardState is NowCardState.Actionable }
        val card1 = state1.nowCardState as NowCardState.Actionable
        assertEquals(movementId, card1.item.habit.id)
        assertEquals("Hareket", card1.item.habit.title)
        assertFalse(card1.isMissed)

        // 4b: "Yaptım"a basınca puan güncellenir ve sıradaki alışkanlığa (Kitap Oku) geçer
        vm.completeNowHabitFull(card1.item)
        val state2 = vm.uiState.awaitOnMain {
            val now = it.nowCardState
            now is NowCardState.Actionable && now.item.habit.id == readingId
        }
        assertTrue(state2.evolution.positiveVotes28 >= 1)

        // 4c: Tüm inşa alışkanlıkları tamamlanınca AllDone görünür (bırakma alışkanlığı beklemede olsa bile)
        val card2 = state2.nowCardState as NowCardState.Actionable
        vm.completeNowHabitFull(card2.item)
        val state3 = vm.uiState.awaitOnMain { it.nowCardState is NowCardState.AllDone }
        val doneCard = state3.nowCardState as NowCardState.AllDone
        assertEquals(2, doneCard.completedCount)
        assertEquals(2, doneCard.totalCount)

        // Gecikmiş alışkanlık önceliği doğrulama (07:15 < 17:00)
        val missedHabitId = habitRepo.createHabit(
            draft(title = "Meditasyon", cueTimeMinute = 7 * 60 + 15, twoMinuteVersion = "3 derin nefes al.")
        )
        val allHabitsNow = habitRepo.observeDashboardHabits().first()
        val missedSelection = NowHabitSelector.select(
            habits = allHabitsNow,
            todayEpochDay = LocalDayHelper.todayEpochDay(),
            nowMinuteOfDay = 17 * 60
        ) as NowCardState.Actionable
        assertEquals(missedHabitId, missedSelection.item.habit.id)
        assertTrue(missedSelection.isMissed)
    }

    // --- AŞAMA 5 & 6 KABUL TESTLERİ ---

    @Test
    fun `stage 5 - 8th habit enters queue, wizard explains rule, ROOT habit promotes queued habit`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KimlikIzApplication>()
        app.container.preferencesStore.disableLoginAccount()

        val createdIds = (1..7).map { idx ->
            habitRepo.createHabit(draft(title = "Aktif Alışkanlık $idx"))
        }
        val queuedId = habitRepo.createHabit(draft(title = "8. Sıradaki Alışkanlık"))

        val activeList = habitRepo.observeDashboardHabits().first()
        val queuedList = habitRepo.observeQueuedHabits().first()
        assertEquals(7, activeList.size)
        assertEquals(1, queuedList.size)
        assertEquals(queuedId, queuedList.first().id)
        assertEquals(1, queuedList.first().queuePosition)

        // İlk alışkanlığı 10 gün tamamlayarak Kök kademesine (7+ gün, son 14g >= %60) çıkar
        val today = LocalDayHelper.todayEpochDay()
        val firstHabitId = createdIds.first()
        for (offset in 0L..9L) {
            db.habitDao().upsertLog(
                HabitLogEntity(
                    habitId = firstHabitId,
                    dateEpochDay = today - offset,
                    status = HabitLogStatus.FULL,
                    votesEarned = 1,
                    completedAt = LocalDayHelper.epochDayToNoonMillis(today - offset)
                )
            )
        }

        val vm = TodayViewModel(
            habitRepository = habitRepo,
            preferencesStore = app.container.preferencesStore
        )
        val promptState = vm.uiState.awaitOnMain { it.pendingRootPromotion != null }
        val prompt = promptState.pendingRootPromotion
        assertNotNull(prompt)
        assertEquals(firstHabitId, prompt!!.rootHabit.id)
        assertEquals(queuedId, prompt.nextQueuedHabit.id)
        assertTrue(
            promptState.allActiveHabits.first { it.habit.id == firstHabitId }.mastery.tier.level >= HabitMasteryTier.ROOT.level
        )

        vm.acceptRootQueuePromotion()
        val afterAccept = vm.uiState.awaitOnMain { state ->
            state.queuedHabits.isEmpty() && state.allActiveHabits.any { it.habit.id == queuedId }
        }
        assertEquals(8, afterAccept.allActiveHabits.size)
    }

    @Test
    fun `stage 5 wizard shows queue explanation banner when 7 habits are active`() {
        val app = ApplicationProvider.getApplicationContext<KimlikIzApplication>()
        runBlocking {
            app.container.clearAllUserData()
            app.container.preferencesStore.disableLoginAccount()
            repeat(7) { idx ->
                app.container.habitRepository.createHabit(draft(title = "Aktif $idx"))
            }
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            composeTestRule.waitUntil(timeoutMillis = 5_000L) {
                composeTestRule.onAllNodesWithTag("today_add_habit_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithTag("today_add_habit_button").performClick()
            composeTestRule.waitUntil(timeoutMillis = 5_000L) {
                composeTestRule.onAllNodesWithTag("wizard_queue_full_banner").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithTag("wizard_queue_full_banner").assertIsDisplayed()
            composeTestRule.onNodeWithText("Bir alışkanlığın Kök kademesine ulaşınca bu açılır.").assertIsDisplayed()
        } finally {
            scenario.close()
        }
    }

    @Test
    fun `stage 6 - clean install and neutral CSV template contain zero personal seed data`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KimlikIzApplication>()
        app.container.loadSampleData(onlyIfEmpty = false)
        assertTrue(app.container.database.habitDao().getAllHabitsOnce().isNotEmpty())

        // "Tum Verileri Sifirla" ekranda soyledigi her seyi silmeli
        app.container.clearAllUserData()
        assertTrue(app.container.database.habitDao().getAllHabitsOnce().isEmpty())
        assertTrue(app.container.database.habitDao().getAllLogsOnce().isEmpty())
        assertTrue(app.container.database.planAndReviewDao().getAllNotesOnce().isEmpty())
        assertTrue(app.container.database.planAndReviewDao().getAllGoalsOnce().isEmpty())

        val templateCsv = UnifiedExcelManager.buildSampleExcelTemplateCsv(context)
        assertTrue(templateCsv.contains("Sabah Yürüyüşü"))
        assertFalse(templateCsv.contains("yunuskyya", ignoreCase = true))
        assertFalse(templateCsv.contains("Rahip Modu", ignoreCase = true))
    }
}
