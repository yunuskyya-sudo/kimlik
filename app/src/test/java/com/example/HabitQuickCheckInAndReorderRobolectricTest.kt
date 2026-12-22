package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.HabitRepositoryImpl
import com.example.domain.model.ChainCellState
import com.example.domain.model.ChainDayCell
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.ui.today.HabitQuickCheckInModal
import com.example.ui.today.QuickEntryHabitRow
import com.example.ui.today.ReorderableHabitRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HabitQuickCheckInAndReorderRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleItem(
        id: Long = 1L,
        title: String = "Kitap Oku",
        type: HabitType = HabitType.GOOD,
        targetValue: Double? = null,
        targetUnit: String = "",
        todayStatus: HabitLogStatus? = null,
        todayMeasuredValue: Double? = null,
        todayNote: String = ""
    ): HabitDashboardItem {
        val today = LocalDayHelper.todayEpochDay()
        val cells = (6 downTo 0).map { offset ->
            ChainDayCell(
                epochDay = today - offset,
                state = if (offset == 0 && todayStatus != null) {
                    when (todayStatus) {
                        HabitLogStatus.FULL -> ChainCellState.COMPLETED_FULL
                        HabitLogStatus.TWO_MINUTE -> ChainCellState.COMPLETED_TWO_MIN
                        HabitLogStatus.AVOIDED -> ChainCellState.AVOIDED
                        HabitLogStatus.SKIPPED -> ChainCellState.SKIPPED
                    }
                } else {
                    ChainCellState.EMPTY
                },
                isToday = offset == 0
            )
        }
        return HabitDashboardItem(
            habit = HabitEntity(
                id = id,
                title = title,
                type = type,
                targetValue = targetValue,
                targetUnit = targetUnit,
                twoMinuteVersion = "2 sayfa oku"
            ),
            identity = IdentityEntity(id = 10L, title = "Okur", totalVotes = 3),
            stack = null,
            stages = emptyList(),
            todayStatus = todayStatus,
            todayMeasuredValue = todayMeasuredValue,
            todayNote = todayNote,
            activeStreakDays = 4,
            isInRecoveryMode = false,
            goldilocksSuggestion = com.example.domain.model.GoldilocksSuggestion.NONE,
            chainCells = cells,
            totalAvoidanceDays = 5
        )
    }

    @Test
    fun `good habit modal saves Evet status and daily note`() {
        var savedStatus: HabitLogStatus? = null
        var savedValue: Double? = null
        var savedNote: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                HabitQuickCheckInModal(
                    item = sampleItem(title = "Sabah Yürüyüşü", type = HabitType.GOOD),
                    onDismiss = {},
                    onOpenDetail = {},
                    onSave = { status, value, note ->
                        savedStatus = status
                        savedValue = value
                        savedNote = note
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Evet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hayır").assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_choice_two_min").assertIsDisplayed()

        composeTestRule.onNodeWithTag("modal_choice_yes").performClick()
        composeTestRule.onNodeWithTag("modal_daily_note_input").performTextInput("Enerjik hissettim")
        composeTestRule.onNodeWithTag("modal_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(HabitLogStatus.FULL, savedStatus)
        assertEquals(null, savedValue)
        assertEquals("Enerjik hissettim", savedNote)
    }

    @Test
    fun `bad habit modal distinguishes Korundu and Hayir`() {
        var savedStatus: HabitLogStatus? = null

        composeTestRule.setContent {
            MaterialTheme {
                HabitQuickCheckInModal(
                    item = sampleItem(title = "Şekerli İçecek Bırak", type = HabitType.BAD),
                    onDismiss = {},
                    onOpenDetail = {},
                    onSave = { status, _, _ -> savedStatus = status }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Korundu (Evet)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hayır").assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_choice_two_min").assertDoesNotExist()

        // Korundu (Evet) -> AVOIDED
        composeTestRule.onNodeWithTag("modal_choice_yes").performClick()
        composeTestRule.onNodeWithTag("modal_save_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(HabitLogStatus.AVOIDED, savedStatus)

        // Hayir -> SKIPPED
        composeTestRule.onNodeWithTag("modal_choice_no").performClick()
        composeTestRule.onNodeWithTag("modal_save_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(HabitLogStatus.SKIPPED, savedStatus)
    }

    @Test
    fun `numeric habit modal accepts initial value and locks value once entered`() {
        var savedStatus: HabitLogStatus? = null
        var savedValue: Double? = null

        // 1. Henuz deger girilmemisken deger alani gorunur ve kaydedilir
        composeTestRule.setContent {
            MaterialTheme {
                HabitQuickCheckInModal(
                    item = sampleItem(
                        title = "Kitap Oku",
                        type = HabitType.GOOD,
                        targetValue = 10.0,
                        targetUnit = "sayfa",
                        todayMeasuredValue = null
                    ),
                    onDismiss = {},
                    onOpenDetail = {},
                    onSave = { status, value, _ ->
                        savedStatus = status
                        savedValue = value
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modal_numeric_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_numeric_input").performTextInput("15")
        composeTestRule.onNodeWithTag("modal_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(HabitLogStatus.FULL, savedStatus)
        assertEquals(15.0, savedValue ?: 0.0, 0.001)
    }

    @Test
    fun `numeric habit modal pre-fills 20 and lets user bump to 23 via plus stepper without lock`() {
        var savedValue: Double? = null
        var openedDetail = false

        composeTestRule.setContent {
            MaterialTheme {
                HabitQuickCheckInModal(
                    item = sampleItem(
                        title = "Sigara Bırak",
                        type = HabitType.BAD,
                        targetValue = 10.0,
                        targetUnit = "adet",
                        todayStatus = HabitLogStatus.SKIPPED,
                        todayMeasuredValue = 20.0
                    ),
                    onDismiss = {},
                    onOpenDetail = { openedDetail = true },
                    onSave = { _, value, _ -> savedValue = value }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modal_numeric_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_choice_yes").assertDoesNotExist()
        composeTestRule.onNodeWithTag("modal_choice_no").assertDoesNotExist()
        composeTestRule.onNodeWithText("5 adet").assertIsDisplayed()
        composeTestRule.onNodeWithText("15 adet").assertIsDisplayed()
        composeTestRule.onNodeWithText("30 adet").assertIsDisplayed()
        composeTestRule.onNodeWithText("10 adet").assertDoesNotExist()
        composeTestRule.onNodeWithText("12 adet").assertDoesNotExist()
        composeTestRule.onNodeWithText("20 adet").assertDoesNotExist()

        composeTestRule.onNodeWithTag("modal_numeric_plus_btn").performClick() // 21
        composeTestRule.onNodeWithTag("modal_numeric_plus_btn").performClick() // 22
        composeTestRule.onNodeWithTag("modal_numeric_plus_btn").performClick() // 23
        composeTestRule.onNodeWithTag("modal_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(23.0, savedValue ?: 0.0, 0.001)
        assertEquals(false, openedDetail)
    }

    @Test
    fun `quick entry row displays Korundu Evet Hayir states and opens modal`() {
        var openedModalCount = 0

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    QuickEntryHabitRow(
                        item = sampleItem(id = 1L, title = "Su İç", type = HabitType.GOOD, todayStatus = HabitLogStatus.FULL),
                        cardStyle = CardDesignStyle.SOFT_ELEVATED,
                        isHighlighted = false,
                        onOpenQuickModal = { openedModalCount++ }
                    )
                    QuickEntryHabitRow(
                        item = sampleItem(id = 2L, title = "Sigara Bırak", type = HabitType.BAD, todayStatus = HabitLogStatus.AVOIDED),
                        cardStyle = CardDesignStyle.SOFT_ELEVATED,
                        isHighlighted = false,
                        onOpenQuickModal = { openedModalCount++ }
                    )
                    QuickEntryHabitRow(
                        item = sampleItem(id = 3L, title = "Koşu", type = HabitType.GOOD, todayStatus = HabitLogStatus.SKIPPED),
                        cardStyle = CardDesignStyle.SOFT_ELEVATED,
                        isHighlighted = false,
                        onOpenQuickModal = { openedModalCount++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Evet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Korundu").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hayır").assertIsDisplayed()

        composeTestRule.onNodeWithTag("quick_entry_habit_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, openedModalCount)
    }

    @Test
    fun `reorderable row triggers move up and down and respects list bounds`() {
        var movedUp = 0
        var movedDown = 0

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    ReorderableHabitRow(
                        index = 0,
                        totalCount = 2,
                        item = sampleItem(id = 10L, title = "Birinci"),
                        onMoveUp = { movedUp++ },
                        onMoveDown = { movedDown++ }
                    )
                    ReorderableHabitRow(
                        index = 1,
                        totalCount = 2,
                        item = sampleItem(id = 20L, title = "İkinci"),
                        onMoveUp = { movedUp++ },
                        onMoveDown = { movedDown++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("reorder_up_10").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("reorder_down_20").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("reorder_down_10").performClick()
        composeTestRule.onNodeWithTag("reorder_up_20").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, movedDown)
        assertEquals(1, movedUp)
    }

    @Test
    fun `repository accurately updates votes across Evet Korundu and Hayir transitions`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = HabitRepositoryImpl(
                habitDao = db.habitDao(),
                reminderDao = db.reminderDao(),
                onRescheduleRequested = {}
            )
            val identityId = repo.addIdentity("Sağlıklı İnsan", "Her gün hareket", "fitness")
            val goodHabitId = db.habitDao().insertHabit(
                HabitEntity(identityId = identityId, type = HabitType.GOOD, title = "Egzersiz")
            )
            val badHabitId = db.habitDao().insertHabit(
                HabitEntity(identityId = identityId, type = HabitType.BAD, title = "Şeker Bırak")
            )
            val today = LocalDayHelper.todayEpochDay()

            // 1. Iyi aliskanlik -> Evet (FULL): +1 kimlik oyu
            repo.logHabitWithValue(goodHabitId, HabitLogStatus.FULL, today, null, "İyi gitti")
            assertEquals(1, repo.observeTotalVotes().first())

            // 2. Iyi aliskanlik -> Hayir (SKIPPED): oy geri alinir (0 oy)
            repo.logHabitWithValue(goodHabitId, HabitLogStatus.SKIPPED, today, null, "Bugün olmadı")
            assertEquals(0, repo.observeTotalVotes().first())

            // 3. Tekrar Evet (FULL) -> yeniden +1 oy
            repo.logHabitWithValue(goodHabitId, HabitLogStatus.FULL, today, null, "Akşam yaptım")
            assertEquals(1, repo.observeTotalVotes().first())

            // 4. Kotu aliskanlik -> Korundu (AVOIDED): +1 oy (toplam 2 oy)
            repo.logHabitWithValue(badHabitId, HabitLogStatus.AVOIDED, today, null, "Dürtüyü aştım")
            assertEquals(2, repo.observeTotalVotes().first())

            // 5. Kotu aliskanlik -> Hayir (SKIPPED): oy geri alinir (toplam 1 oy)
            repo.logHabitWithValue(badHabitId, HabitLogStatus.SKIPPED, today, null, "Bozuldu")
            assertEquals(1, repo.observeTotalVotes().first())
        } finally {
            db.close()
        }
    }

    @Test
    fun `custom habit sort order persists in UserPreferencesStore`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserPreferencesStore(context)

        store.setHabitSortOrderIds(listOf(30L, 10L, 20L))
        val prefs = store.preferencesFlow.first()
        assertEquals(listOf(30L, 10L, 20L), prefs.habitSortOrderIds)
    }

    @Test
    fun `habit mastery engine progresses from light Seed to deep Identity and deepens color factor`() {
        val seed = com.example.domain.model.HabitMasteryEngine.evaluateSnapshot(accumulatedDays = 0.0)
        val sprout = com.example.domain.model.HabitMasteryEngine.evaluateSnapshot(accumulatedDays = 4.0)
        val root = com.example.domain.model.HabitMasteryEngine.evaluateSnapshot(accumulatedDays = 12.0, recent14RatePercent = 80)
        val trunk = com.example.domain.model.HabitMasteryEngine.evaluateSnapshot(accumulatedDays = 30.0, recent28RatePercent = 80)
        val identity = com.example.domain.model.HabitMasteryEngine.evaluateSnapshot(accumulatedDays = 66.0, recent28RatePercent = 90)

        assertEquals(com.example.domain.model.HabitMasteryTier.SEED, seed.tier)
        assertEquals(com.example.domain.model.HabitMasteryTier.SPROUT, sprout.tier)
        assertEquals(com.example.domain.model.HabitMasteryTier.ROOT, root.tier)
        assertEquals(com.example.domain.model.HabitMasteryTier.TRUNK, trunk.tier)
        assertEquals(com.example.domain.model.HabitMasteryTier.IDENTITY, identity.tier)

        assertTrue(seed.tier.colorDepthFactor < sprout.tier.colorDepthFactor)
        assertTrue(sprout.tier.colorDepthFactor < root.tier.colorDepthFactor)
        assertTrue(root.tier.colorDepthFactor < trunk.tier.colorDepthFactor)
        assertTrue(trunk.tier.colorDepthFactor < identity.tier.colorDepthFactor)
        assertEquals(0, identity.daysToNextTier)
        assertEquals(null, identity.nextTier)
    }

    @Test
    fun `modal allows inline editing of habit title frequency and target without opening detail`() {
        var editedTitle = ""
        var editedMask = 0
        var detailOpened = false

        composeTestRule.setContent {
            MaterialTheme {
                HabitQuickCheckInModal(
                    item = sampleItem(title = "Kitap Oku", type = HabitType.GOOD),
                    onDismiss = {},
                    onOpenDetail = { detailOpened = true },
                    onSave = { _, _, _ -> },
                    onSaveHabitEdit = { title, _, _, _, mask, _ ->
                        editedTitle = title
                        editedMask = mask
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modal_edit_habit_toggle_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modal_edit_title_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_edit_title_input").performTextInput(" (Akşam)")
        composeTestRule.onNodeWithTag("weekday_preset_${HabitEntity.WEEKDAYS_MASK}")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("modal_edit_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertTrue(editedTitle.contains("Akşam"))
        assertEquals(HabitEntity.WEEKDAYS_MASK, editedMask)
        assertEquals(5, Integer.bitCount(editedMask))
        assertEquals(false, detailOpened)
    }

    @Test
    fun `identity level panel sheet shows clear hero level summary and 3 clean tabs`() {
        val snapshot = com.example.domain.model.IdentityEvolutionEngine.evaluate(
            habits = listOf(sampleItem(id = 1L, title = "Spor Yap", todayStatus = HabitLogStatus.FULL)),
            awarenessByDay = emptyMap(),
            restDayEpochDays = emptySet()
        )
        var restDayToggled = false
        var auditOpened = false

        composeTestRule.setContent {
            MaterialTheme {
                com.example.ui.today.IdentityRankRoadmapSheet(
                    evolution = snapshot,
                    customNextReward = "",
                    onSaveCustomReward = {},
                    onToggleTodayRestDay = { restDayToggled = true },
                    onOpenHabitAudit = { auditOpened = true },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Hero seviye karti ve 3 sekme aninda gorunur
        composeTestRule.onNodeWithTag("level_panel_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("level_panel_tab_levels").assertIsDisplayed()
        composeTestRule.onNodeWithTag("level_panel_tab_balance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("level_panel_tab_reward").assertIsDisplayed()

        // 4 Sutun sekmesine gecis ve denetim butonu
        composeTestRule.onNodeWithTag("level_panel_tab_balance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("roadmap_open_habit_audit_btn").performScrollTo().performClick()
        assertEquals(true, auditOpened)

        // Odul & Kalkan sekmesine gecis ve sarj gunu butonu
        composeTestRule.onNodeWithTag("level_panel_tab_reward").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rest_day_toggle_btn").performScrollTo().performClick()
        assertEquals(true, restDayToggled)
    }

    @Test
    fun `unified Excel manager imports sample template and exports habits notes and reflections`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val templateCsv = com.example.domain.export.UnifiedExcelManager.buildSampleExcelTemplateCsv(context)
            val summary = com.example.domain.export.UnifiedExcelManager.importFromCsvText(db, templateCsv)

            assertEquals(3, summary.habitsImported)
            assertTrue("Expected at least 1 habit log, got ${summary.logsImported}", summary.logsImported >= 1)
            // 1 not + 1 gun sonu yansimasi
            assertEquals(2, summary.notesImported)
            assertEquals(1, db.awarenessDao().getAllReflectionsOnce().size)
            assertTrue("Expected awareness entry imported", summary.awarenessImported >= 1)

            val readingHabit = db.habitDao().findActiveHabitByTitle("Kitap Okumak")
            org.junit.Assert.assertNotNull(readingHabit)

            val exportedCsv = com.example.domain.export.UnifiedExcelManager.buildAllDataCsv(db)
            assertTrue(exportedCsv.contains("Sabah Yürüyüşü"))
            assertTrue(exportedCsv.contains("Kitap Okumak"))
            assertTrue(exportedCsv.contains("2 Dakika Kuralı"))
            assertTrue(exportedCsv.contains("Gün Sonu Yansıması"))
        } finally {
            db.close()
        }
    }

    @Test
    fun `PIN lock screen verifies 4-6 digit PIN without username field and invokes onLoginSuccess`() {
        var unlocked = false
        val pinHash = UserPreferencesStore.hashPassword("pin_lock", "2468")

        composeTestRule.setContent {
            MaterialTheme {
                com.example.ui.security.AppLoginScreen(
                    savedUsername = "",
                    savedPasswordHash = "",
                    lockPinHash = pinHash,
                    onLoginSuccess = { unlocked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("login_pin_input").performTextInput("2468")
        composeTestRule.onNodeWithTag("login_submit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(true, unlocked)
    }

    @Test
    fun `all data hub sheet displays habits notes and awareness together and filters cleanly`() {
        val today = LocalDayHelper.todayEpochDay()
        val now = System.currentTimeMillis()
        var exportClicked = false

        composeTestRule.setContent {
            MaterialTheme {
                com.example.ui.datahub.AllDataHubSheet(
                    habitLogs = listOf(
                        com.example.domain.model.HabitLogExportRow(
                            dateEpochDay = today,
                            completedAt = now,
                            habitTitle = "Sabah Koşusu",
                            habitType = HabitType.GOOD,
                            identityTitle = "Atlet",
                            status = HabitLogStatus.FULL,
                            votesEarned = 1,
                            twoMinuteVersion = "Ayakkabını giy"
                        )
                    ),
                    personalNotes = listOf(
                        com.example.data.local.entity.PersonalNoteEntity(
                            id = 1L,
                            title = "Günlük Strateji",
                            content = "Önce derin çalışma",
                            category = "Odak",
                            updatedAt = now - 1000L
                        )
                    ),
                    reflections = emptyList(),
                    awarenessEntries = listOf(
                        com.example.domain.model.AwarenessEntrySummary(
                            id = 1L,
                            createdAt = now - 2000L,
                            activityLabel = "Nefes Molası",
                            emotions = listOf(com.example.domain.model.EmotionIntensityBadge(1L, "Sakin", 8)),
                            emotionNote = "Rahatladım",
                            thoughtLabel = "Anı yaşa",
                            thoughtCategoryName = "Denge",
                            thoughtNote = "",
                            linkedHabitTitle = null,
                            linkedIdentityTitle = null,
                            isUrgeTriggered = false
                        )
                    ),
                    onExportAllExcel = { exportClicked = true },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("all_data_list")
            .performScrollToNode(androidx.compose.ui.test.hasText("Sabah Koşusu"))
        composeTestRule.onNodeWithText("Sabah Koşusu").assertIsDisplayed()

        composeTestRule.onNodeWithTag("all_data_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("all_data_filter_notes"))
        composeTestRule.onNodeWithTag("all_data_filter_notes").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("all_data_list")
            .performScrollToNode(androidx.compose.ui.test.hasText("Günlük Strateji"))
        composeTestRule.onNodeWithText("Günlük Strateji").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sabah Koşusu").assertDoesNotExist()

        composeTestRule.onNodeWithTag("all_data_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("all_data_filter_awareness"))
        composeTestRule.onNodeWithTag("all_data_filter_awareness").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("all_data_list")
            .performScrollToNode(androidx.compose.ui.test.hasText("Nefes Molası"))
        composeTestRule.onNodeWithText("Nefes Molası").assertIsDisplayed()
        composeTestRule.onNodeWithText("Günlük Strateji").assertDoesNotExist()

        composeTestRule.onNodeWithTag("all_data_export_excel_btn").performClick()
        assertEquals(true, exportClicked)
    }

    @Test
    fun `persistent repeating notification settings persist and onHabitLogged callback fires`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserPreferencesStore(context)
        store.setPersistentRepeatNotificationsEnabled(true)
        store.setNotificationRepeatIntervalMinutes(10)

        val prefs = store.preferencesFlow.first()
        assertEquals(true, prefs.persistentRepeatNotificationsEnabled)
        assertEquals(10, prefs.notificationRepeatIntervalMinutes)

        val db = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            var loggedHabitIdCallback: Long? = null
            val repo = HabitRepositoryImpl(
                habitDao = db.habitDao(),
                reminderDao = db.reminderDao(),
                onRescheduleRequested = {},
                onHabitLogged = { loggedHabitIdCallback = it }
            )
            val habitId = db.habitDao().insertHabit(
                HabitEntity(type = HabitType.GOOD, title = "Su İç")
            )
            repo.logHabitWithValue(habitId, HabitLogStatus.FULL, LocalDayHelper.todayEpochDay(), 8.0, "")
            assertEquals(habitId, loggedHabitIdCallback)
        } finally {
            db.close()
        }
    }

    @Test
    fun `clean slate defaults lock disabled and PBKDF2 PIN hash round-trip works`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserPreferencesStore(context)
        val prefs = store.preferencesFlow.first()

        assertEquals(false, prefs.loginEnabled)
        assertEquals("", prefs.loginUsername)

        store.setupPinLock("1357")
        val updated = store.preferencesFlow.first()
        assertEquals(true, updated.loginEnabled)
        assertTrue(updated.lockPinHash.startsWith("pbkdf2_v2:120000:"))
        assertTrue(UserPreferencesStore.verifyPin("1357", updated.lockPinHash))
        assertEquals(false, UserPreferencesStore.verifyPin("9999", updated.lockPinHash))

        // Verify PBKDF2 round-trip with synthetic credentials
        val syntheticHash = UserPreferencesStore.hashPassword("TestUser", "Synthetic#Pass99")
        assertTrue(syntheticHash.startsWith("pbkdf2_v2:120000:"))
        assertTrue(UserPreferencesStore.verifyPassword("testuser", "Synthetic#Pass99", syntheticHash))
        assertEquals(false, UserPreferencesStore.verifyPassword("testuser", "Synthetic#Pass98", syntheticHash))
    }

    @Test
    fun `numeric habit modal auto-saves immediately on input and presets without clicking Tamam or showing Evet Hayir`() {
        val autoSavedValues = mutableListOf<Double?>()
        val autoSavedStatuses = mutableListOf<HabitLogStatus?>()
        var dismissed = false

        composeTestRule.setContent {
            MaterialTheme {
                HabitQuickCheckInModal(
                    item = sampleItem(
                        id = 55L,
                        title = "Sigarayı azaltıyorum",
                        type = HabitType.BAD,
                        targetValue = 10.0,
                        targetUnit = "adet",
                        todayMeasuredValue = null
                    ),
                    onDismiss = { dismissed = true },
                    onOpenDetail = {},
                    onSave = { _, _, _ -> },
                    onAutoSave = { status, value, _ ->
                        autoSavedStatuses.add(status)
                        autoSavedValues.add(value)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Sayisal aliskanlikta Evet / Korundu / Hayir butonlari kesinlikle olmamali
        composeTestRule.onNodeWithTag("modal_choice_yes").assertDoesNotExist()
        composeTestRule.onNodeWithTag("modal_choice_no").assertDoesNotExist()
        composeTestRule.onNodeWithText("Evet").assertDoesNotExist()
        composeTestRule.onNodeWithText("Korundu (Evet)").assertDoesNotExist()
        composeTestRule.onNodeWithText("Hayır").assertDoesNotExist()
        composeTestRule.onNodeWithText("Kaydet").assertDoesNotExist()

        // 1. 15 adet hazir cipine dokun -> Tamam'a basmadan aninda otomatik kaydetmeli
        composeTestRule.onNodeWithText("15 adet").performClick()
        composeTestRule.waitForIdle()
        assertEquals(15.0, autoSavedValues.lastOrNull() ?: -1.0, 0.001)
        assertEquals(HabitLogStatus.SKIPPED, autoSavedStatuses.lastOrNull())
        assertEquals(false, dismissed)

        // 2. +1 butonuna dokun -> 16 aninda otomatik kaydedilmeli
        composeTestRule.onNodeWithTag("modal_numeric_plus_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(16.0, autoSavedValues.lastOrNull() ?: -1.0, 0.001)

        // 3. 5 adet cipine dokun -> limit (10) icinde oldugu icin AVOIDED olarak otomatik kaydedilmeli
        composeTestRule.onNodeWithText("5 adet").performClick()
        composeTestRule.waitForIdle()
        assertEquals(5.0, autoSavedValues.lastOrNull() ?: -1.0, 0.001)
        assertEquals(HabitLogStatus.AVOIDED, autoSavedStatuses.lastOrNull())
        composeTestRule.onNodeWithTag("modal_autosave_indicator").assertIsDisplayed()
    }

    @Test
    fun `numeric habit today control hides Evet Hayir and auto-saves on plus and minus steppers`() {
        val adjustedValues = mutableListOf<Double>()
        var openedDialogCount = 0

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    // 1. Bos sayisal aliskanlik: Evet / Hayir yok, sadece Deger Gir var
                    com.example.ui.today.NumericHabitTodayControl(
                        item = sampleItem(
                            id = 71L,
                            title = "Kitap Oku",
                            type = HabitType.GOOD,
                            targetValue = 20.0,
                            targetUnit = "sayfa",
                            todayMeasuredValue = null
                        ),
                        onQuickAdjustValue = { adjustedValues.add(it) },
                        onOpenNumericDialog = { openedDialogCount++ },
                        showLabels = true
                    )

                    // 2. Deger girilmis sayisal aliskanlik: aninda kaydeden - / deger / + kontrolleri
                    com.example.ui.today.NumericHabitTodayControl(
                        item = sampleItem(
                            id = 72L,
                            title = "Sigarayı azaltıyorum",
                            type = HabitType.BAD,
                            targetValue = 10.0,
                            targetUnit = "adet",
                            todayStatus = HabitLogStatus.SKIPPED,
                            todayMeasuredValue = 12.0
                        ),
                        onQuickAdjustValue = { adjustedValues.add(it) },
                        onOpenNumericDialog = { openedDialogCount++ },
                        showLabels = true
                    )

                    // 3. QuickEntryHabitRow bos sayisal aliskanlikta "Değer gir" gostermeli
                    QuickEntryHabitRow(
                        item = sampleItem(
                            id = 73L,
                            title = "Diş Fırçalama",
                            type = HabitType.GOOD,
                            targetValue = 2.0,
                            targetUnit = "kez",
                            todayMeasuredValue = null
                        ),
                        cardStyle = CardDesignStyle.SOFT_ELEVATED,
                        isHighlighted = false,
                        onOpenQuickModal = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Evet / Korundu / Hayir butonlari hicbirinde yok
        composeTestRule.onNodeWithTag("quick_yes_71").assertDoesNotExist()
        composeTestRule.onNodeWithTag("quick_no_71").assertDoesNotExist()
        composeTestRule.onNodeWithText("Evet").assertDoesNotExist()
        composeTestRule.onNodeWithText("Korundu").assertDoesNotExist()
        composeTestRule.onNodeWithText("Hayır").assertDoesNotExist()

        composeTestRule.onNodeWithText("Değer Gir (sayfa)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Değer gir").assertIsDisplayed()

        // Deger girilmis satirda + ve - aninda callback tetikler
        composeTestRule.onNodeWithTag("quick_num_plus_72").performClick()
        composeTestRule.onNodeWithTag("quick_num_minus_72").performClick()
        composeTestRule.onNodeWithTag("quick_num_value_71").performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf(13.0, 11.0), adjustedValues)
        assertEquals(1, openedDialogCount)
    }

    @Test
    fun `bad numeric habit modal shows Durtu geldi button and invokes onUrgeClick`() {
        var urgeClicked = 0

        composeTestRule.setContent {
            MaterialTheme {
                HabitQuickCheckInModal(
                    item = sampleItem(
                        id = 88L,
                        title = "Sigarayı azaltıyorum",
                        type = HabitType.BAD,
                        targetValue = 10.0,
                        targetUnit = "adet",
                        todayMeasuredValue = 5.0
                    ),
                    onDismiss = {},
                    onOpenDetail = {},
                    onSave = { _, _, _ -> },
                    onAutoSave = { _, _, _ -> },
                    onUrgeClick = { urgeClicked++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modal_urge_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_urge_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, urgeClicked)
    }
}
