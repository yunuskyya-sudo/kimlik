package com.example

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.ThemePreference
import com.example.domain.diagnostics.CrashReportManager
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.IdentityEvolutionEngine
import com.example.ui.components.BatteryChecklistCard
import com.example.ui.components.HabitMasteryEmblem
import com.example.ui.components.MotionAndColorUtils
import com.example.ui.components.PermissionAndSettingsController
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SystemSettingsIntents
import com.example.ui.components.computeHabitMasteryPalette
import com.example.ui.components.habitMasteryCardSurface
import com.example.ui.components.identityStageSurface
import com.example.ui.components.resolveIdentityStageVisualSpec
import com.example.ui.security.AppLockTimeoutPolicy
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.showcase.LevelShowcaseSampleFactory
import com.example.ui.showcase.LevelShowcaseScreen
import com.example.ui.showcase.SHOWCASE_PREVIEW_PALETTES
import com.example.ui.theme.KimlikIzTheme
import com.example.ui.theme.resolvePaletteScheme
import com.example.ui.today.DirectInputHabitRow
import com.example.ui.today.TodayScreen
import com.example.ui.today.TodayViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PermissionsMasteryShowcaseAcceptanceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: KimlikIzApplication
    private lateinit var context: Context

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        CrashReportManager.clearCrashReport(context)
        CrashReportManager.resetForTesting()
        AppLockTimeoutPolicy.consumeExternalFlowSuppression()
        context.getSharedPreferences("kimlik_iz_permission_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @After
    fun tearDown() {
        CrashReportManager.clearCrashReport(context)
        AppLockTimeoutPolicy.consumeExternalFlowSuppression()
    }

    // --- BOLUM 1 KABUL TESTLERI ---

    @Test
    fun bolum1_settingsIntentsHaveNoNewTaskFlagAndSuppressAppLock() {
        val intents = listOf(
            SystemSettingsIntents.buildNotificationSettingsIntent(context),
            SystemSettingsIntents.buildExactAlarmSettingsIntent(context),
            SystemSettingsIntents.buildBatteryOptimizationIntent(context),
            SystemSettingsIntents.buildBatteryOptimizationFallbackIntent(),
            SystemSettingsIntents.buildAppDetailsSettingsIntent(context)
        )

        intents.forEach { intent ->
            val hasNewTask = (intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0
            assertFalse(
                "Ayar Intent'inde FLAG_ACTIVITY_NEW_TASK olmamali: ${intent.action}",
                hasNewTask
            )
        }

        val launchedIntents = mutableListOf<Intent>()
        val controller = PermissionAndSettingsController(
            refreshTick = 0,
            launchPermissionFlow = {},
            launchSettingsFlow = { primary, _ ->
                AppLockTimeoutPolicy.markExternalFlowLaunching()
                launchedIntents += primary
            }
        )

        // Pil muafiyeti kapali olsun ki "Ayarlara Git" dugmesi gorunsun
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        Shadows.shadowOf(pm).setIgnoringBatteryOptimizations(context.packageName, false)

        composeRule.setContent {
            KimlikIzTheme {
                BatteryChecklistCard(controller = controller)
            }
        }

        composeRule.onNodeWithTag("checklist_battery_btn").performClick()
        assertEquals(1, launchedIntents.size)
        assertEquals(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, launchedIntents.first().action)
        assertEquals(0, launchedIntents.first().flags and Intent.FLAG_ACTIVITY_NEW_TASK)
        assertTrue(
            "Dis ayar ekrani acilmadan once AppLockTimeoutPolicy.markExternalFlowLaunching cagrilmali",
            AppLockTimeoutPolicy.suppressNextLockCheck
        )
    }

    @Test
    fun bolum1_batteryChecklistRefreshesToReadyOnSettingsReturn() {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        Shadows.shadowOf(pm).setIgnoringBatteryOptimizations(context.packageName, false)

        var tick by mutableIntStateOf(0)
        composeRule.setContent {
            val controller = PermissionAndSettingsController(
                refreshTick = tick,
                launchPermissionFlow = {},
                launchSettingsFlow = { _, _ ->
                    // Kullanici pil ayarindan muafiyet verip dondugunde:
                    Shadows.shadowOf(pm).setIgnoringBatteryOptimizations(context.packageName, true)
                    tick += 1
                }
            )
            KimlikIzTheme {
                BatteryChecklistCard(controller = controller)
            }
        }

        // Baslangicta "Ayarlara Git" dugmesi gorunur
        composeRule.onNodeWithTag("checklist_battery_btn").assertIsDisplayed()

        // Dugmeye tiklayip ayar donusunu simule et
        composeRule.onNodeWithTag("checklist_battery_btn").performClick()
        composeRule.waitForIdle()

        // Donuste kontrol listesi yenilenmeli ve pil maddesi hazir (dugme gizli) olmali
        assertEquals(0, composeRule.onAllNodesWithTag("checklist_battery_btn").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("checklist_battery_status").assertIsDisplayed()
    }

    @Test
    fun bolum1_hoistedControllerSurvivesLazyColumnScroll() {
        var grantedCount = 0
        var lastCallback: (() -> Unit)? = null
        val controller = PermissionAndSettingsController(
            refreshTick = 0,
            launchPermissionFlow = { onGranted ->
                lastCallback = onGranted
            },
            launchSettingsFlow = { _, _ -> }
        )

        composeRule.setContent {
            KimlikIzTheme {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("test_scroll_list")
                ) {
                    item(key = "perm_item") {
                        Button(
                            onClick = {
                                controller.requestNotificationPermission { grantedCount++ }
                            },
                            modifier = Modifier.testTag("scroll_perm_btn")
                        ) {
                            Text("İzin iste")
                        }
                    }
                    items(30) { idx ->
                        Column(modifier = Modifier.height(80.dp).testTag("spacer_$idx")) {
                            Spacer(Modifier.height(40.dp))
                            Text("Satır $idx")
                        }
                    }
                }
            }
        }

        // Izni tetikle, sonra listeyi asagi kaydirarak ogeyi kompozisyondan cikar
        composeRule.onNodeWithTag("scroll_perm_btn").performClick()
        composeRule.onNodeWithTag("test_scroll_list").performScrollToNode(hasTestTag("spacer_25"))
        composeRule.waitForIdle()

        // Ekran seviyesindeki launcher sonucu kaybolmadan calisir
        assertNotNull(lastCallback)
        lastCallback?.invoke()
        assertEquals(1, grantedCount)
    }

    @Test
    fun bolum1_permanentlyDeniedNotificationOpensAppNotificationSettingsDirectly() {
        // Izin daha once istendi olarak isaretle (kalici red senaryosu)
        SystemSettingsIntents.markNotificationPermissionRequested(context)
        assertTrue(SystemSettingsIntents.hasRequestedNotificationPermissionBefore(context))

        val openedIntent = SystemSettingsIntents.buildNotificationSettingsIntent(context)
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, openedIntent.action)
        assertEquals(context.packageName, openedIntent.getStringExtra(Settings.EXTRA_APP_PACKAGE))
        assertEquals(0, openedIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    @Test
    fun bolum1_crashReportWritesReadsDisplaysInAboutAndClearsCleanly() {
        CrashReportManager.currentScreen = "settings"
        val sampleError = IllegalStateException("Test cokme simulasyonu")
        val file = CrashReportManager.writeCrashReport(
            context = context,
            screenName = CrashReportManager.currentScreen,
            throwable = sampleError
        )

        assertTrue("last_crash.txt olusturulmali", file.exists())
        assertTrue(CrashReportManager.hasCrashReport(context))
        val report = CrashReportManager.readCrashReport(context)
        assertNotNull(report)
        assertTrue(report!!.contains("Ekran: settings"))
        assertTrue(report.contains("IllegalStateException"))
        assertTrue(report.contains("Test cokme simulasyonu"))

        // Ayarlar > Hakkinda bolumunde goruntule, kopyala ve temizle
        val vm = SettingsViewModel(app.container)
        composeRule.setContent {
            KimlikIzTheme {
                SettingsScreen(viewModel = vm)
            }
        }

        // "Son hata raporu" satirini bul ve ac
        composeRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("settings_last_crash_row"))
        composeRule.onNodeWithTag("settings_last_crash_row").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("crash_report_content_text")
            .assertIsDisplayed()
            .assertTextContains("Test cokme simulasyonu", substring = true)

        // Kopyala dugmesi panoya yazar
        composeRule.onNodeWithTag("crash_report_copy_btn").performClick()
        composeRule.waitForIdle()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertTrue("Kopyalanan rapor metni hatayi icermeli", copied.contains("Test cokme simulasyonu"))

        // Temizle dugmesi last_crash.txt dosyasini siler
        composeRule.onNodeWithTag("crash_report_clear_btn").performClick()
        composeRule.waitForIdle()
        assertFalse(CrashReportManager.hasCrashReport(context))
        assertNull(CrashReportManager.readCrashReport(context))
    }

    // --- BOLUM 2 KABUL TESTLERI ---

    @Test
    fun bolum2_all5MasteryTiersAcross6ShowcasePalettesLightDarkMeetContrast() {
        SHOWCASE_PREVIEW_PALETTES.forEach { paletteEnum ->
            listOf(false, true).forEach { isDark ->
                val scheme = resolvePaletteScheme(paletteEnum, isDark)
                HabitMasteryTier.entries.forEach { tier ->
                    listOf(false, true).forEach { isBad ->
                        val cardPalette = computeHabitMasteryPalette(
                            tier = tier,
                            isBad = isBad,
                            isNoToday = false,
                            cardStyle = CardDesignStyle.SOFT_ELEVATED,
                            colorScheme = scheme,
                            isYesToday = true
                        )
                        val titleContrastStart = MotionAndColorUtils.contrastRatio(
                            cardPalette.titleColor,
                            cardPalette.containerColor
                        )
                        val titleContrastEnd = MotionAndColorUtils.contrastRatio(
                            cardPalette.titleColor,
                            cardPalette.containerAccentColor
                        )
                        val subContrastStart = MotionAndColorUtils.contrastRatio(
                            cardPalette.subtitleColor,
                            cardPalette.containerColor
                        )
                        val subContrastEnd = MotionAndColorUtils.contrastRatio(
                            cardPalette.subtitleColor,
                            cardPalette.containerAccentColor
                        )
                        val badgeContrast = MotionAndColorUtils.contrastRatio(
                            cardPalette.badgeFg,
                            cardPalette.badgeBg
                        )

                        assertTrue(
                            "Baslik kontrasti >= 4.5 olmali ($paletteEnum dark=$isDark tier=$tier): $titleContrastStart / $titleContrastEnd",
                            titleContrastStart >= 4.5f && titleContrastEnd >= 4.5f
                        )
                        assertTrue(
                            "Alt baslik kontrasti >= 4.5 olmali ($paletteEnum dark=$isDark tier=$tier): $subContrastStart / $subContrastEnd",
                            subContrastStart >= 4.5f && subContrastEnd >= 4.5f
                        )
                        assertTrue(
                            "Rozet kontrasti >= 4.5 olmali ($paletteEnum dark=$isDark tier=$tier): $badgeContrast",
                            badgeContrast >= 4.5f
                        )
                    }
                }

                // Sv.5 Kimlik 135 derece metalik yuzeyi tema renginden iki ayri ton uretir
                val sv5 = computeHabitMasteryPalette(
                    tier = HabitMasteryTier.IDENTITY,
                    isBad = false,
                    isNoToday = false,
                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                    colorScheme = scheme,
                    isYesToday = true
                )
                assertNotEquals(
                    "Sv.5 metalik yuzeyi aciktan koyuya degrade duraklarina sahip olmali",
                    sv5.containerColor,
                    sv5.containerAccentColor
                )
            }
        }
    }

    @Test
    fun bolum2_directInputHabitRowDisplaysEmblemLadderAnd7DayDots() {
        val sampleItem = LevelShowcaseSampleFactory.buildItem(
            seed = LevelShowcaseSampleFactory.habitSeeds[2], // Hareket, Sv.3 Kok
            tier = HabitMasteryTier.ROOT,
            isDoneToday = false
        )

        composeRule.setContent {
            KimlikIzTheme {
                DirectInputHabitRow(
                    item = sampleItem,
                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                    isHighlighted = false,
                    onOpenQuickModal = {},
                    onCompletePrimary = {},
                    onMarkNo = {},
                    onAutoSaveNumericValue = {},
                    overrideAnimationsAllowed = false
                )
            }
        }

        composeRule.onNodeWithTag("habit_mastery_emblem_3", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("habit_mastery_ladder_3", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("habit_last7_mini_dots", useUnmergedTree = true).assertIsDisplayed()
    }

    // --- BOLUM 3 KABUL TESTLERI ---

    @Test
    fun bolum3_levelShowcaseControlsWorkAndNeverMutateDbOrUserPreferences() = runBlocking {
        val db = app.container.database
        val prefsStore = app.container.preferencesStore

        // Vitrin acilmadan onceki gercek DB ve tercih anlik goruntusu
        prefsStore.setColorPalette(AppColorPalette.GLOBAL_SLATE)
        prefsStore.setThemePreference(ThemePreference.LIGHT)
        val initialHabitsCount = db.habitDao().getAllHabitsOnce().size
        val initialLogsCount = db.habitDao().getAllLogsOnce().size
        val initialPrefs = prefsStore.preferencesFlow.first()

        var showcaseOpen by mutableStateOf(true)

        composeRule.setContent {
            if (showcaseOpen) {
                LevelShowcaseScreen(
                    onNavigateBack = { showcaseOpen = false },
                    initialPalette = initialPrefs.colorPalette,
                    initialDarkTheme = false
                )
            } else {
                Text("Kapandı", modifier = Modifier.testTag("showcase_closed_marker"))
            }
        }

        // Sabit ust uyari bandi gorunur
        composeRule.onNodeWithTag("showcase_preview_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Önizleme · örnek veri, kaydedilmez").assertIsDisplayed()

        // 1) "Animasyonlari azalt" anahtarini ac -> statik moda gecer (ve testin mainClock'unu rahatlatir)
        composeRule.onNodeWithTag("showcase_reduce_motion_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("showcase_motion_status_text")
            .assertTextContains("Statik görünüm aktif", substring = true)

        // 2) Farkli bir tema paleti ve koyu mod sec (yalnizca onizleme kapsaminda)
        composeRule.onNodeWithTag("showcase_palette_emerald_forest").performScrollTo().performClick()
        composeRule.onNodeWithTag("showcase_dark_mode_toggle").performClick()
        composeRule.waitForIdle()

        // 3) "Isaretle" dugmesi tum kartlarin onay akisini tetikler (hata vermeden)
        composeRule.onNodeWithTag("showcase_checkin_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 4) "Seviye atlat" dugmesi secili ornek karti (Meditasyon) Sv.1 -> Sv.2 yukseltsin
        composeRule.onNodeWithTag("showcase_lazy_list")
            .performScrollToNode(hasTestTag("showcase_habit_tier_label_9001"))
        composeRule.onNodeWithTag("showcase_habit_tier_label_9001")
            .assertTextContains("Sv.1", substring = true)
        composeRule.onNodeWithTag("showcase_lazy_list")
            .performScrollToNode(hasTestTag("showcase_levelup_btn"))
        composeRule.onNodeWithTag("showcase_levelup_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("showcase_lazy_list")
            .performScrollToNode(hasTestTag("showcase_habit_tier_label_9001"))
        composeRule.onNodeWithTag("showcase_habit_tier_label_9001")
            .assertTextContains("Sv.2", substring = true)

        // 5) Vitrini kapat
        composeRule.onNodeWithTag("showcase_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("showcase_closed_marker").assertIsDisplayed()

        // 6) DB satir sayilari ve gercek kullanici tema tercihi HIC DEGISMEMIS OLMALI
        assertEquals(initialHabitsCount, db.habitDao().getAllHabitsOnce().size)
        assertEquals(initialLogsCount, db.habitDao().getAllLogsOnce().size)
        val afterPrefs = prefsStore.preferencesFlow.first()
        assertEquals(AppColorPalette.GLOBAL_SLATE, afterPrefs.colorPalette)
        assertEquals(ThemePreference.LIGHT, afterPrefs.themePreference)
    }

    @Test
    fun bolum3_all7IdentityStagesAcross6ShowcasePalettesLightDarkMeetContrast() {
        SHOWCASE_PREVIEW_PALETTES.forEach { paletteEnum ->
            listOf(false, true).forEach { isDark ->
                val scheme = resolvePaletteScheme(paletteEnum, isDark)
                IdentityEvolutionEngine.stages.forEach { stage ->
                    val spec = resolveIdentityStageVisualSpec(stage.level, scheme)
                    val bgMid = MotionAndColorUtils.blend(spec.containerBase, spec.containerAccent, 0.5f)
                    val primaryContrast = MotionAndColorUtils.contrastRatio(spec.primaryContent, bgMid)
                    val secondaryContrast = MotionAndColorUtils.contrastRatio(spec.secondaryContent, bgMid)
                    val badgeContrast = MotionAndColorUtils.contrastRatio(spec.badgeFg, spec.badgeBg)

                    assertTrue(
                        "Evre ${stage.romanNumeral} ana metin kontrasti >= 4.5 ($paletteEnum dark=$isDark): $primaryContrast",
                        primaryContrast >= 4.5f
                    )
                    assertTrue(
                        "Evre ${stage.romanNumeral} alt metin kontrasti >= 4.5 ($paletteEnum dark=$isDark): $secondaryContrast",
                        secondaryContrast >= 4.5f
                    )
                    assertTrue(
                        "Evre ${stage.romanNumeral} rozet kontrasti >= 4.5 ($paletteEnum dark=$isDark): $badgeContrast",
                        badgeContrast >= 4.5f
                    )
                }
            }
        }
    }

    @Test
    fun scrollUpAndDownOnTodayScreenNeverCrashesAndRestoresHeader() = runBlocking {
        // Uzun liste olusturmak icin ornek aliskanliklari ve ekstra aliskanliklari yukle
        app.container.loadSampleData(onlyIfEmpty = false)
        val existing = app.container.database.habitDao().getAllHabitsOnce()
        repeat(10) { idx ->
            app.container.database.habitDao().insertHabit(
                com.example.data.local.entity.HabitEntity(
                    title = "Kaydırma Testi Alışkanlık ${idx + 1}",
                    type = com.example.data.local.HabitType.GOOD
                )
            )
        }
        val todayVm = TodayViewModel(
            habitRepository = app.container.habitRepository,
            preferencesStore = app.container.preferencesStore,
            awarenessRepository = app.container.awarenessRepository,
            planAndInsightsRepository = app.container.planAndInsightsRepository,
            onSeedSampleData = { true }
        )

        composeRule.setContent {
            KimlikIzTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    TodayScreen(
                        viewModel = todayVm,
                        onOpenHabitWizard = {},
                        onOpenHabitDetail = {},
                        onOpenQuickAwareness = { _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // En basta ust alan tam gorunur
        composeRule.onNodeWithTag("today_collapsible_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("today_header_avatar").assertIsDisplayed()
        composeRule.onNodeWithTag("today_header_greeting").assertIsDisplayed()

        // Kabul testi (a): Listeyi hizlica 20 kez asagi-yukari (fling) kaydir — uygulama cokmemeli
        repeat(20) {
            composeRule.onNodeWithTag("today_lazy_list").performTouchInput {
                swipeUp(durationMillis = 80L)
            }
            composeRule.onNodeWithTag("today_lazy_list").performTouchInput {
                swipeDown(durationMillis = 80L)
            }
        }
        composeRule.waitForIdle()

        // Kabul testi (b): Uzun listede en alta in, sonra tekrar en uste cik — ust cubuk geri gelmeli
        repeat(6) {
            composeRule.onNodeWithTag("today_lazy_list").performTouchInput { swipeUp(durationMillis = 90L) }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("today_lazy_list").performScrollToIndex(0)
        repeat(4) {
            composeRule.onNodeWithTag("today_lazy_list").performTouchInput { swipeDown(durationMillis = 90L) }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("today_collapsible_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("today_header_avatar").assertIsDisplayed()
        composeRule.onNodeWithTag("today_header_greeting").assertIsDisplayed()
        composeRule.onNodeWithTag("today_date_picker_btn").assertIsDisplayed()
        assertFalse("Yukari/asagi kaydirmada cokme raporu olusmamali", CrashReportManager.hasCrashReport(context))
    }

    @Test
    fun zeroSizeCanvasBoundsNeverCrashOnProfileAvatarEmblemMasteryOrStageSurface() {
        val sampleItem = LevelShowcaseSampleFactory.buildItem(
            seed = LevelShowcaseSampleFactory.habitSeeds[4], // Sv.5 Kimlik
            tier = HabitMasteryTier.IDENTITY,
            isDoneToday = true
        )

        composeRule.setContent {
            KimlikIzTheme {
                val scheme = MaterialTheme.colorScheme
                Column {
                    // 0.dp gecici layout cercevesinde hicbir RadialGradient/Canvas cokmemeli
                    (1..7).forEach { stageLevel ->
                        val spec = resolveIdentityStageVisualSpec(stageLevel, scheme)
                        Box(
                            modifier = Modifier
                                .size(0.dp)
                                .identityStageSurface(spec = spec, animationsAllowed = false)
                        )
                        ProfileAvatar(
                            displayName = "Test",
                            photoPath = "",
                            stageLevel = stageLevel,
                            size = 0.dp,
                            overrideAnimationsAllowed = false
                        )
                    }
                    HabitMasteryTier.entries.forEach { tier ->
                        val palette = computeHabitMasteryPalette(
                            tier = tier,
                            isBad = false,
                            isNoToday = false,
                            cardStyle = CardDesignStyle.SOFT_ELEVATED,
                            colorScheme = scheme,
                            isYesToday = true
                        )
                        Box(
                            modifier = Modifier
                                .size(0.dp)
                                .habitMasteryCardSurface(
                                    palette = palette,
                                    tier = tier,
                                    overrideAnimationsAllowed = false
                                )
                        )
                        HabitMasteryEmblem(
                            mastery = sampleItem.mastery.copy(tier = tier),
                            palette = palette,
                            isCompletedToday = true,
                            visualSize = 0.dp,
                            overrideAnimationsAllowed = false
                        )
                    }
                    Text("OK", modifier = Modifier.testTag("zero_size_canvas_ok"))
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("zero_size_canvas_ok").assertIsDisplayed()
    }
}
