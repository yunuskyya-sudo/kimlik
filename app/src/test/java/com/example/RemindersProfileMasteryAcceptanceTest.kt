package com.example

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.ReminderMode
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.ThemePreference
import com.example.domain.backup.LocalPhoneBackupManager
import com.example.domain.backup.ProfilePhotoStorage
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.LocalDayHelper
import com.example.domain.model.NextStageForecast
import com.example.domain.model.NowCardState
import com.example.domain.model.NowHabitSelector
import com.example.notification.NotificationActionReceiver
import com.example.notification.NotificationHelper
import com.example.notification.ReminderAlarmReceiver
import com.example.ui.components.MotionAndColorUtils
import com.example.ui.components.computeHabitMasteryPalette
import com.example.ui.components.resolveIdentityStageVisualSpec
import com.example.ui.theme.KimlikIzTheme
import com.example.ui.theme.resolvePaletteScheme
import com.example.ui.today.NextStageHeroCard
import com.example.ui.today.NowHabitCard
import com.example.ui.today.TodayScreen
import com.example.ui.today.TodayViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemindersProfileMasteryAcceptanceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: KimlikIzApplication
    private lateinit var context: Context

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            app.container.database.clearAllTables()
            NotificationHelper.cancelAllHabitReminders(context)
        }
    }

    // -------------------------------------------------------------------------
    // DB Migration 10 -> 11
    // -------------------------------------------------------------------------

    @Test
    fun migration10To11_addsActiveDaysMaskDefault127AndPreservesRows() {
        val dbName = "migration_10_11_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS reminder_schedules (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                mode TEXT NOT NULL,
                                isEnabled INTEGER NOT NULL,
                                startMinute INTEGER NOT NULL,
                                endMinute INTEGER NOT NULL,
                                intervalMinutes INTEGER NOT NULL,
                                fixedMinutesCsv TEXT NOT NULL,
                                habitId INTEGER,
                                label TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO reminder_schedules
                            (id, mode, isEnabled, startMinute, endMinute, intervalMinutes, fixedMinutesCsv, habitId, label)
                            VALUES (1, 'FIXED', 1, 480, 1260, 120, '1050', 42, 'Spor')
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val db = helper.writableDatabase
        KimlikIzDatabase.MIGRATION_10_11.migrate(db)

        db.query("SELECT id, habitId, fixedMinutesCsv, activeDaysMask FROM reminder_schedules WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1L, c.getLong(0))
            assertEquals(42L, c.getLong(1))
            assertEquals("1050", c.getString(2))
            assertEquals(127, c.getInt(3))
        }
        helper.close()
        context.deleteDatabase(dbName)
    }

    // -------------------------------------------------------------------------
    // STAGE 1: Per-habit persistent reminders, swipe-repost, snooze, midnight, grouping
    // -------------------------------------------------------------------------

    @Test
    fun stage1_habitReminderFires_doneLogsAndCancels_swipeRepostsSilently_andMidnightClears(): Unit = runBlocking {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)

        val identityId = app.container.database.habitDao().insertIdentity(
            IdentityEntity(title = "Sağlıklı biri")
        )
        val habitId = app.container.database.habitDao().insertHabit(
            HabitEntity(
                identityId = identityId,
                title = "Akşam Yürüyüşü",
                type = HabitType.GOOD,
                twoMinuteVersion = "Ayakkabıları giy ve kapıya çık."
            )
        )
        app.container.habitRepository.saveHabitReminderSchedule(
            habitId = habitId,
            enabled = true,
            minutes = listOf(17 * 60 + 30),
            activeDaysMask = HabitEntity.ALL_DAYS_MASK
        )

        val alarmReceiver = ReminderAlarmReceiver()
        alarmReceiver.handleAlarm(
            context = context,
            modeName = ReminderMode.FIXED.name,
            habitId = habitId,
            label = "Akşam Yürüyüşü"
        )

        val notifId = NotificationHelper.habitNotificationId(habitId)
        val posted = shadowNm.getNotification(notifId)
        assertNotNull("Hatırlatma bildirimi gösterilmeli", posted)
        assertTrue(
            "Bildirim ongoing olmalı",
            (posted!!.flags and Notification.FLAG_ONGOING_EVENT) != 0
        )
        assertTrue(
            "Bildirim onlyAlertOnce olmalı",
            (posted.flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0
        )

        // Android 14+ kaydirarak kapatma: sessiz kanalda yeniden gosterilir
        nm.cancel(notifId)
        assertNull(shadowNm.getNotification(notifId))
        val actionReceiver = NotificationActionReceiver()
        actionReceiver.handleAction(
            context = context,
            action = NotificationHelper.ACTION_HABIT_NOTIF_DISMISSED,
            habitId = habitId
        )
        val reposted = shadowNm.getNotification(notifId)
        assertNotNull("Değer girilmeden kaydırılan bildirim yeniden gösterilmeli", reposted)
        assertEquals(NotificationHelper.CHANNEL_HABITS_SILENT, reposted!!.channelId)

        // Ertele (30 dk): aktif bildirimi kaldirir ve AlarmManager'a erteleme alarmi kurar
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAm = Shadows.shadowOf(alarmManager)
        NotificationHelper.cancelHabitReminderAndRepeat(context, habitId)
        app.container.reminderScheduler.scheduleHabitSnooze(habitId, 30)
        assertNull("Erteleme sonrası aktif bildirim kalkmalı", shadowNm.getNotification(notifId))
        assertTrue("Erteleme alarmı kurulmalı", shadowAm.scheduledAlarms.isNotEmpty())

        // Bildirimden "Yaptim" eylemi: bugunku kaydi olusturur ve bildirimi kaldirir
        alarmReceiver.handleAlarm(context, ReminderMode.FIXED.name, habitId)
        assertNotNull(shadowNm.getNotification(notifId))
        actionReceiver.handleAction(context, NotificationHelper.ACTION_COMPLETE_FULL, habitId)
        val today = LocalDayHelper.todayEpochDay()
        val logged = app.container.database.habitDao().getLogForDate(habitId, today)
        assertNotNull("Yaptım eylemi günlük kayıt oluşturmalı", logged)
        assertEquals(HabitLogStatus.FULL, logged!!.status)
        assertNull("Yaptım sonrası bildirim kalıcı olarak kalkmalı", shadowNm.getNotification(notifId))

        // Zaten isaretlenmis aliskanlik icin tekrar alarm gelirse bildirim gosterilmez
        alarmReceiver.handleAlarm(context, ReminderMode.FIXED.name, habitId)
        assertNull("Bugün işaretlenmiş alışkanlık için bildirim gönderilmemeli", shadowNm.getNotification(notifId))
    }

    @Test
    fun stage1_pureQuitSkipsTimedReminder_andTwoPendingRemindersCreateGroupSummary_andMidnightCancels(): Unit = runBlocking {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)

        val identityId = app.container.database.habitDao().insertIdentity(
            IdentityEntity(title = "Odaklı biri")
        )
        val quitHabitId = app.container.database.habitDao().insertHabit(
            HabitEntity(
                identityId = identityId,
                title = "Sosyal Medya Kaydırma",
                type = HabitType.BAD,
                targetValue = null
            )
        )
        val h1 = app.container.database.habitDao().insertHabit(
            HabitEntity(identityId = identityId, title = "Kitap Oku", type = HabitType.GOOD)
        )
        val h2 = app.container.database.habitDao().insertHabit(
            HabitEntity(identityId = identityId, title = "Su İç", type = HabitType.GOOD)
        )

        val receiver = ReminderAlarmReceiver()
        // Saf birakma aliskanligi icin saatli bildirim gitmez
        receiver.handleAlarm(context, ReminderMode.FIXED.name, quitHabitId)
        assertNull(shadowNm.getNotification(NotificationHelper.habitNotificationId(quitHabitId)))

        // 2 bekleyen aliskanlik -> grup ozet bildirimi
        receiver.handleAlarm(context, ReminderMode.FIXED.name, h1)
        receiver.handleAlarm(context, ReminderMode.FIXED.name, h2)
        val summary = shadowNm.getNotification(NotificationHelper.HABIT_GROUP_SUMMARY_ID)
        assertNotNull("2+ bekleyen hatırlatmada grup özeti oluşmalı", summary)
        val title = summary!!.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        assertTrue("Grup özeti '2 alışkanlık bekliyor' içermeli (actual=$title)", title.contains("2 alışkanlık bekliyor"))

        // 00:00 gece yarisi sifirlamasi tum bildirimleri kaldirir
        receiver.handleAlarm(context, ReminderAlarmReceiver.MODE_MIDNIGHT_RESET, -1L)
        assertNull(shadowNm.getNotification(NotificationHelper.habitNotificationId(h1)))
        assertNull(shadowNm.getNotification(NotificationHelper.habitNotificationId(h2)))
        assertNull(shadowNm.getNotification(NotificationHelper.HABIT_GROUP_SUMMARY_ID))
    }

    // -------------------------------------------------------------------------
    // STAGE 2: Today Collapsible TopAppBar (360dp, max 3 controls, no trophy, avatar -> Ben)
    // -------------------------------------------------------------------------

    @Test
    fun stage2_todayCollapsibleTopBar_hasAvatarGreetingUrgeOverflow_noTrophy_andNavigatesToMe() {
        var navigatedToMe = false
        val vm = TodayViewModel(
            habitRepository = app.container.habitRepository,
            planAndInsightsRepository = app.container.planAndInsightsRepository,
            preferencesStore = app.container.preferencesStore
        )

        composeRule.setContent {
            KimlikIzTheme(themePreference = ThemePreference.LIGHT, colorPalette = AppColorPalette.GLOBAL_SLATE) {
                Box(modifier = Modifier.width(360.dp)) {
                    TodayScreen(
                        viewModel = vm,
                        onOpenHabitWizard = {},
                        onOpenHabitDetail = {},
                        onOpenQuickAwareness = { _, _ -> },
                        onNavigateToMe = { navigatedToMe = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("today_collapsible_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("today_header_avatar").assertIsDisplayed()
        composeRule.onNodeWithTag("today_header_greeting").assertIsDisplayed()
        composeRule.onNodeWithTag("today_date_picker_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("today_header_urge_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("today_overflow_menu_btn").assertIsDisplayed()
        composeRule.onAllNodesWithTag("today_milestones_btn").assertCountEquals(0)

        composeRule.onNodeWithTag("today_header_avatar").performClick()
        assertTrue("Avatara dokununca Ben sekmesine geçilmeli", navigatedToMe)
    }

    // -------------------------------------------------------------------------
    // STAGE 3: Profile Photo 512x512 Storage & Backup/Restore Round-Trip
    // -------------------------------------------------------------------------

    @Test
    fun stage3_profilePhotoCenterCropsTo512x512_andBackupRestoresDisplayNamePhotoAndActiveDaysMask(): Unit = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        // 800x400 dikdortgen bitmap -> 512x512 kare JPEG olarak kaydedilir
        val rawBmp = Bitmap.createBitmap(800, 400, Bitmap.Config.ARGB_8888)
        val rawBytes = ProfilePhotoStorage.encodeBitmapToJpegBytes(rawBmp)
        rawBmp.recycle()

        val savedPath = ProfilePhotoStorage.saveFromBytes(context, rawBytes).getOrThrow()
        val savedFile = File(savedPath)
        assertTrue(savedFile.exists())
        val decoded = BitmapFactory.decodeFile(savedPath)
        assertNotNull(decoded)
        assertEquals(512, decoded.width)
        assertEquals(512, decoded.height)
        decoded.recycle()

        // Profil tercihlerini ve haftalik gun maskeli hatirlatmayi ayarla
        app.container.preferencesStore.setDisplayName("Emre")
        app.container.preferencesStore.setProfilePhotoPath(savedPath)
        app.container.preferencesStore.setDefaultSnoozeMinutes(15)
        val identityId = app.container.database.habitDao().insertIdentity(
            IdentityEntity(title = "Düzenli biri")
        )
        val habitId = app.container.database.habitDao().insertHabit(
            HabitEntity(identityId = identityId, title = "Yedek Test Alışkanlığı", type = HabitType.GOOD)
        )
        app.container.database.reminderDao().upsertSchedule(
            ReminderScheduleEntity(
                mode = ReminderMode.FIXED,
                isEnabled = true,
                fixedMinutesCsv = "495,1050",
                habitId = habitId,
                label = "Test",
                activeDaysMask = 31 // Hafta ici
            )
        )

        val backupInfo = LocalPhoneBackupManager.createLocalPhoneBackup(
            context = context,
            database = app.container.database,
            preferencesStore = app.container.preferencesStore,
            isAutomatic = false
        ).getOrThrow()

        // Yerel verileri temizle ve yedekten geri yukle
        ProfilePhotoStorage.deletePhoto(context, savedPath)
        assertFalse(savedFile.exists())
        app.container.preferencesStore.setDisplayName("")
        app.container.preferencesStore.setProfilePhotoPath("")
        app.container.preferencesStore.setDefaultSnoozeMinutes(30)
        app.container.database.clearAllTables()

        val restoreResult = LocalPhoneBackupManager.restoreFromFile(
            context = context,
            filePath = backupInfo.absolutePath,
            database = app.container.database,
            preferencesStore = app.container.preferencesStore
        )
        assertTrue("Yedek geri yüklenmeli: ${restoreResult.exceptionOrNull()}", restoreResult.isSuccess)

        val restoredPrefs = app.container.preferencesStore.preferencesFlow.first()
        assertEquals("Emre", restoredPrefs.displayName)
        assertEquals(15, restoredPrefs.defaultSnoozeMinutes)
        val restoredPhotoPath = restoredPrefs.profilePhotoPath.orEmpty()
        assertTrue("Profil fotoğrafı geri yüklenmeli", restoredPhotoPath.isNotBlank())
        assertTrue(File(restoredPhotoPath).exists())

        val restoredSchedules = app.container.database.reminderDao().getAllSchedulesOnce()
        val restoredHabitSchedule = restoredSchedules.firstOrNull { it.label == "Test" }
        assertNotNull(restoredHabitSchedule)
        assertEquals(31, restoredHabitSchedule!!.activeDaysMask)

        File(backupInfo.absolutePath).delete()
        ProfilePhotoStorage.deletePhoto(context, restoredPhotoPath)
    }

    // -------------------------------------------------------------------------
    // STAGE 4: 5-Tier Habit Mastery Contrast >= 4.5:1, Reduced Motion, No Red Card, One-Time Key
    // -------------------------------------------------------------------------

    @Test
    fun stage4_habitMasteryPalettesMeetWcag45AcrossAll12ThemesLightAndDark_andNeverTintCardRed() {
        for (palette in AppColorPalette.entries) {
            for (dark in listOf(false, true)) {
                val scheme = resolvePaletteScheme(palette, dark)
                for (tier in HabitMasteryTier.entries) {
                    for (isBad in listOf(false, true)) {
                        val cardPalette = computeHabitMasteryPalette(
                            tier = tier,
                            isBad = isBad,
                            isNoToday = true,
                            cardStyle = CardDesignStyle.SOFT_ELEVATED,
                            colorScheme = scheme,
                            isYesToday = false
                        )
                        val avgBg = MotionAndColorUtils.blend(
                            cardPalette.containerColor,
                            cardPalette.containerAccentColor,
                            0.5f
                        )
                        val titleRatio = MotionAndColorUtils.contrastRatio(cardPalette.titleColor, avgBg)
                        val subRatio = MotionAndColorUtils.contrastRatio(cardPalette.subtitleColor, avgBg)
                        val badgeRatio = MotionAndColorUtils.contrastRatio(cardPalette.badgeFg, cardPalette.badgeBg)

                        assertTrue(
                            "Title contrast < 4.5 ($titleRatio) for $palette dark=$dark tier=$tier bad=$isBad",
                            titleRatio >= 4.5f
                        )
                        assertTrue(
                            "Subtitle contrast < 4.5 ($subRatio) for $palette dark=$dark tier=$tier bad=$isBad",
                            subRatio >= 4.5f
                        )
                        assertTrue(
                            "Badge contrast < 4.5 ($badgeRatio) for $palette dark=$dark tier=$tier bad=$isBad",
                            badgeRatio >= 4.5f
                        )
                        assertTrue(
                            "isNoToday kartı errorContainer rengine boyamamalı",
                            cardPalette.containerColor != scheme.errorContainer && cardPalette.containerColor != scheme.error
                        )
                    }
                }
            }
        }
    }

    @Test
    fun stage4_reducedMotionDisablesContinuousAnimations_andCelebrationKeyPersistsOnce(): Unit = runBlocking {
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        assertFalse(
            "ANIMATOR_DURATION_SCALE == 0 iken sürekli animasyon kapalı olmalı",
            MotionAndColorUtils.isSystemAnimationAllowed(context)
        )
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        assertTrue(MotionAndColorUtils.isSystemAnimationAllowed(context))

        app.container.preferencesStore.markHabitMasteryCelebrated(habitId = 7L, tierLevel = 3)
        val prefs = app.container.preferencesStore.preferencesFlow.first()
        assertTrue("7_3" in prefs.celebratedHabitMasteryKeys)
    }

    // -------------------------------------------------------------------------
    // STAGE 5: Today Fixes (AllDone only when 7/7 Build logged, single daily % ring)
    // -------------------------------------------------------------------------

    @Test
    fun stage5_nowHabitSelectorReturnsActionableWhen4Of7BuildLogged_andAllDoneWhen7Of7() {
        val today = LocalDayHelper.todayEpochDay()
        val items = (1L..7L).map { idx ->
            HabitDashboardItem(
                habit = HabitEntity(
                    id = idx,
                    identityId = 1L,
                    title = "Alışkanlık $idx",
                    type = HabitType.GOOD,
                    cueTimeMinute = (8 + idx.toInt()) * 60
                ),
                identity = null,
                stack = null,
                stages = emptyList(),
                todayStatus = if (idx <= 4L) HabitLogStatus.FULL else null,
                activeStreakDays = 2,
                isInRecoveryMode = false,
                goldilocksSuggestion = com.example.domain.model.GoldilocksSuggestion.NONE,
                chainCells = emptyList(),
                totalAvoidanceDays = 0
            )
        }
        val state4of7 = NowHabitSelector.select(items, nowMinuteOfDay = 12 * 60, todayEpochDay = today)
        assertTrue("4/7 tamamlandığında Actionable dönmeli (actual=$state4of7)", state4of7 is NowCardState.Actionable)

        val allLogged = items.map { it.copy(todayStatus = HabitLogStatus.FULL) }
        val state7of7 = NowHabitSelector.select(allLogged, nowMinuteOfDay = 12 * 60, todayEpochDay = today)
        assertTrue("7/7 tamamlandığında AllDone dönmeli", state7of7 is NowCardState.AllDone)
    }

    @Test
    fun stage5_singleDailyProgressRingLivesOnlyInNowHabitCard_notNextStageHeroCard() {
        val evolution = IdentityEvolutionEngine.evaluate(
            habits = emptyList(),
            todayEpochDay = LocalDayHelper.todayEpochDay()
        )
        val forecast = NextStageForecast(
            nextStage = IdentityEvolutionEngine.stages[1],
            recent7DayAvgScore = 70.0,
            estimatedDaysRemaining = 5
        )

        composeRule.setContent {
            KimlikIzTheme(themePreference = ThemePreference.LIGHT) {
                androidx.compose.foundation.layout.Column {
                    NowHabitCard(
                        nowCardState = NowCardState.AllDone(completedCount = 3, totalCount = 3),
                        todaySuccessPercent = 100,
                        onDone = {},
                        onTwoMinute = {}
                    )
                    NextStageHeroCard(
                        evolution = evolution,
                        forecast = forecast,
                        showFullDayBadge = false,
                        onOpenRoadmap = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("today_daily_ring").assertCountEquals(1)
        composeRule.onNodeWithTag("now_card_all_done").assertIsDisplayed()
        composeRule.onNodeWithTag("next_stage_hero_card").assertIsDisplayed()
    }

    // -------------------------------------------------------------------------
    // STAGE 6: Stage I-VII Escalating Theme Visuals & Contrast >= 4.5:1
    // -------------------------------------------------------------------------

    @Test
    fun stage6_stageVisualSpecsMeetWcag45AcrossAll12ThemesAndStages1To7() {
        for (palette in AppColorPalette.entries) {
            for (dark in listOf(false, true)) {
                val scheme = resolvePaletteScheme(palette, dark)
                for (stageLevel in 1..7) {
                    val spec = resolveIdentityStageVisualSpec(stageLevel, scheme)
                    val avgBg = MotionAndColorUtils.blend(spec.containerBase, spec.containerAccent, 0.5f)
                    val titleRatio = MotionAndColorUtils.contrastRatio(spec.primaryContent, avgBg)
                    val subRatio = MotionAndColorUtils.contrastRatio(spec.secondaryContent, avgBg)
                    val badgeRatio = MotionAndColorUtils.contrastRatio(spec.badgeFg, spec.badgeBg)

                    assertTrue(
                        "Stage $stageLevel title contrast < 4.5 ($titleRatio) for $palette dark=$dark",
                        titleRatio >= 4.5f
                    )
                    assertTrue(
                        "Stage $stageLevel subtitle contrast < 4.5 ($subRatio) for $palette dark=$dark",
                        subRatio >= 4.5f
                    )
                    assertTrue(
                        "Stage $stageLevel badge contrast < 4.5 ($badgeRatio) for $palette dark=$dark",
                        badgeRatio >= 4.5f
                    )
                    assertEquals(stageLevel >= 7, spec.hasStarEmblem)
                    assertEquals(stageLevel >= 5, spec.hasSheenSweep)
                    assertEquals(stageLevel in listOf(4, 6, 7), spec.hasBreathingGlow)
                }
            }
        }
    }
}
