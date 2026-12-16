package com.example

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitVisualStyle
import com.example.data.preferences.ThemePreference
import com.example.domain.backup.LocalPhoneBackupManager
import com.example.domain.model.HabitMasteryEngine
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitMasteryEmblem
import com.example.ui.components.HabitTierEmblemIcon
import com.example.ui.components.HabitTierScene
import com.example.ui.components.MotionAndColorUtils
import com.example.ui.components.computeHabitMasteryPalette
import com.example.ui.components.habitMasteryCardSurface
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsThemeStudioSection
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
class HabitVisualStylesAcceptanceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: KimlikIzApplication
    private lateinit var context: Context

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        Shadows.shadowOf(pm).setIsPowerSaveMode(false)
    }

    @After
    fun tearDown() {
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        Shadows.shadowOf(pm).setIsPowerSaveMode(false)
    }

    /**
     * (a) 5 gorsel tarz x 5 seviye (acik + koyu tema) + 0.dp sinir korumasi + Seviye Vitrini tarz secicileri.
     */
    @Test
    fun a_all5VisualStylesAcross5TiersLightAndDarkRenderAndZeroDpNeverCrashes() {
        val sampleSeed = LevelShowcaseSampleFactory.habitSeeds[2]

        composeRule.setContent {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                listOf(false, true).forEach { isDark ->
                    KimlikIzTheme(
                        themePreference = if (isDark) ThemePreference.DARK else ThemePreference.LIGHT,
                        dynamicColor = false
                    ) {
                        val scheme = MaterialTheme.colorScheme
                        HabitVisualStyle.entries.forEach { style ->
                            HabitMasteryTier.entries.forEach { tier ->
                                val item = LevelShowcaseSampleFactory.buildItem(
                                    seed = sampleSeed,
                                    tier = tier,
                                    isDoneToday = true
                                )
                                val palette = computeHabitMasteryPalette(
                                    tier = tier,
                                    isBad = false,
                                    isNoToday = false,
                                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                                    colorScheme = scheme,
                                    isYesToday = true
                                )
                                HabitTierScene(
                                    style = style,
                                    tier = tier,
                                    primaryColor = scheme.primary,
                                    tertiaryColor = scheme.tertiary,
                                    animationsEnabled = false,
                                    sceneWidth = 0.dp,
                                    sceneHeight = 0.dp
                                )
                                HabitTierEmblemIcon(
                                    style = style,
                                    tier = tier,
                                    iconColor = palette.emblemIconColor,
                                    animationsEnabled = false,
                                    iconSize = 0.dp
                                )
                                HabitMasteryEmblem(
                                    mastery = item.mastery,
                                    palette = palette,
                                    isCompletedToday = true,
                                    visualStyle = style,
                                    visualSize = 0.dp,
                                    allowContinuousAnimation = false,
                                    overrideAnimationsAllowed = false
                                )
                                DirectInputHabitRow(
                                    item = item,
                                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                                    visualStyle = style,
                                    isHighlighted = false,
                                    onOpenQuickModal = {},
                                    onCompletePrimary = {},
                                    onMarkNo = {},
                                    onAutoSaveNumericValue = {},
                                    allowContinuousAnimation = false,
                                    overrideAnimationsAllowed = false
                                )
                            }
                        }
                    }
                }
                Text("ALL_STYLES_OK", modifier = Modifier.testTag("all_styles_ok"))
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("all_styles_ok").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun a2_showcaseStyleChipsSwitchStylesInPreviewWithoutSaving() {
        composeRule.setContent {
            LevelShowcaseScreen(
                onNavigateBack = {},
                initialVisualStyle = HabitVisualStyle.TREE
            )
        }
        composeRule.waitForIdle()

        // Vitrin'de animasyonlari kapatip tum 5 tarz cipine tiklanabilirligi dogrula
        composeRule.onNodeWithTag("showcase_reduce_motion_switch").performScrollTo().performClick()
        HabitVisualStyle.entries.forEach { style ->
            composeRule.onNodeWithTag("showcase_style_${style.name.lowercase()}").performScrollTo().performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("showcase_preview_banner").assertIsDisplayed()
    }

    /**
     * (b) Ayarlar > Gorunum'de tarz secimi DataStore'a kaydedilir, yeniden acilinca korunur ve telefon yedegiyle gidip gelir.
     */
    @Test
    fun b_settingsVisualStylePersistsAndRoundTripsViaLocalBackup(): Unit = runBlocking {
        val prefsStore = app.container.preferencesStore
        val db = app.container.database
        prefsStore.setHabitVisualStyle(HabitVisualStyle.TREE)

        val settingsVm = SettingsViewModel(app.container)
        composeRule.setContent {
            KimlikIzTheme {
                SettingsScreen(viewModel = settingsVm)
            }
        }
        composeRule.waitForIdle()

        // Gelismis ayarlar kapali olsa bile "Seviye gorsel tarzi" bolumu gorunur
        composeRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("settings_visual_style_section"))
        composeRule.onNodeWithTag("settings_visual_style_section").assertIsDisplayed()

        // "Kristal" tarzini gorunur alana getirip sec
        composeRule.onNodeWithTag("settings_visual_style_crystal")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            runBlocking { prefsStore.preferencesFlow.first().habitVisualStyle == HabitVisualStyle.CRYSTAL }
        }

        assertEquals(HabitVisualStyle.CRYSTAL, prefsStore.preferencesFlow.first().habitVisualStyle)

        // Yedek olustur -> farkli tarza gec -> yedekten geri yukle -> KRISTAL geri gelmeli
        val backupResult = LocalPhoneBackupManager.createLocalPhoneBackup(
            context = context,
            database = db,
            preferencesStore = prefsStore,
            isAutomatic = false
        )
        assertTrue("Yedek olusturulabilmeli", backupResult.isSuccess)
        val backupPath = backupResult.getOrThrow().absolutePath

        prefsStore.setHabitVisualStyle(HabitVisualStyle.ARCHITECTURE)
        assertEquals(HabitVisualStyle.ARCHITECTURE, prefsStore.preferencesFlow.first().habitVisualStyle)

        val restoreResult = LocalPhoneBackupManager.restoreFromFile(
            context = context,
            filePath = backupPath,
            database = db,
            preferencesStore = prefsStore
        )
        assertTrue("Yedekten geri yukleme basarili olmali", restoreResult.isSuccess)
        assertEquals(HabitVisualStyle.CRYSTAL, prefsStore.preferencesFlow.first().habitVisualStyle)

        LocalPhoneBackupManager.deleteLocalBackup(backupPath)
    }

    @Test
    fun b2_settingsThemeStudioExposesAll5StyleCardsWhenAdvancedOff() {
        var selected = HabitVisualStyle.TREE
        composeRule.setContent {
            KimlikIzTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    SettingsThemeStudioSection(
                        preferences = com.example.data.preferences.UserPreferences(
                            advancedFeaturesEnabled = false,
                            habitVisualStyle = HabitVisualStyle.STAR
                        ),
                        onSelectThemeMode = {},
                        onSelectPalette = {},
                        onToggleDynamicColor = {},
                        onSelectLayout = {},
                        onSelectCardStyle = {},
                        onSelectVisualStyle = { selected = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_visual_style_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_visual_style_lazy_row")
            .performScrollToNode(hasTestTag("settings_visual_style_star"))
        composeRule.onNodeWithTag("settings_visual_style_star").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_visual_style_lazy_row")
            .performScrollToNode(hasTestTag("settings_visual_style_tree"))
        composeRule.onNodeWithTag("settings_visual_style_tree").performClick()
        assertEquals(HabitVisualStyle.TREE, selected)
    }

    /**
     * (c) 6 palet x Acik/Koyu x 5 seviye kart metinleri, rozetler, amblem simgesi ve hedef metni >= 4.5:1 kontrast saglar.
     */
    @Test
    fun c_allMasteryTextBadgeEmblemAndGoalMeet45ContrastAcrossPalettes() {
        SHOWCASE_PREVIEW_PALETTES.forEach { paletteEnum ->
            listOf(false, true).forEach { isDark ->
                val scheme = resolvePaletteScheme(paletteEnum, isDark)
                HabitMasteryTier.entries.forEach { tier ->
                    listOf(false, true).forEach { isBad ->
                        val p = computeHabitMasteryPalette(
                            tier = tier,
                            isBad = isBad,
                            isNoToday = false,
                            cardStyle = CardDesignStyle.SOFT_ELEVATED,
                            colorScheme = scheme,
                            isYesToday = true
                        )
                        val titleMin = minOf(
                            MotionAndColorUtils.contrastRatio(p.titleColor, p.containerColor),
                            MotionAndColorUtils.contrastRatio(p.titleColor, p.containerAccentColor)
                        )
                        val subMin = minOf(
                            MotionAndColorUtils.contrastRatio(p.subtitleColor, p.containerColor),
                            MotionAndColorUtils.contrastRatio(p.subtitleColor, p.containerAccentColor)
                        )
                        val goalMin = minOf(
                            MotionAndColorUtils.contrastRatio(p.nextTargetColor, p.containerColor),
                            MotionAndColorUtils.contrastRatio(p.nextTargetColor, p.containerAccentColor)
                        )
                        val badgeMin = minOf(
                            MotionAndColorUtils.contrastRatio(p.badgeFg, p.badgeBg),
                            MotionAndColorUtils.contrastRatio(p.badgeFg, p.badgeEndBg)
                        )
                        val emblemMin = minOf(
                            MotionAndColorUtils.contrastRatio(p.emblemIconColor, p.emblemBgStart),
                            MotionAndColorUtils.contrastRatio(p.emblemIconColor, p.emblemBgEnd)
                        )

                        assertTrue("Baslik kontrasti >= 4.5 ($paletteEnum dark=$isDark $tier): $titleMin", titleMin >= 4.5f)
                        assertTrue("Alt yazi kontrasti >= 4.5 ($paletteEnum dark=$isDark $tier): $subMin", subMin >= 4.5f)
                        assertTrue("Hedef yazisi kontrasti >= 4.5 ($paletteEnum dark=$isDark $tier): $goalMin", goalMin >= 4.5f)
                        assertTrue("Rozet kontrasti >= 4.5 ($paletteEnum dark=$isDark $tier): $badgeMin", badgeMin >= 4.5f)
                        assertTrue("Amblem kontrasti >= 4.5 ($paletteEnum dark=$isDark $tier): $emblemMin", emblemMin >= 4.5f)
                    }
                }
            }
        }
    }

    /**
     * (d) "Animasyonlari azalt" (ANIMATOR_DURATION_SCALE = 0) veya guc tasarrufunda surekli animasyonlar durur, statik son hal kalir.
     */
    @Test
    fun d_reduceMotionAndPowerSaveDisableContinuousAnimationsSafely() {
        assertTrue(MotionAndColorUtils.isSystemAnimationAllowed(context))

        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        assertFalse(
            "ANIMATOR_DURATION_SCALE == 0 iken animasyonlar kapatilmali",
            MotionAndColorUtils.isSystemAnimationAllowed(context)
        )

        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        Shadows.shadowOf(pm).setIsPowerSaveMode(true)
        assertFalse(
            "Guc tasarrufu modunda surekli animasyonlar kapatilmali",
            MotionAndColorUtils.isSystemAnimationAllowed(context)
        )

        // Statik gorunum overrideAnimationsAllowed = false ile 5 tarz + Sv.5 Kimlik sahnesi sorunsuz cizilir
        val item = LevelShowcaseSampleFactory.buildItem(
            seed = LevelShowcaseSampleFactory.habitSeeds[4],
            tier = HabitMasteryTier.IDENTITY,
            isDoneToday = true
        )
        composeRule.setContent {
            KimlikIzTheme {
                val scheme = MaterialTheme.colorScheme
                val palette = computeHabitMasteryPalette(
                    tier = HabitMasteryTier.IDENTITY,
                    isBad = false,
                    isNoToday = false,
                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                    colorScheme = scheme,
                    isYesToday = true
                )
                Box(
                    modifier = Modifier.habitMasteryCardSurface(
                        palette = palette,
                        tier = HabitMasteryTier.IDENTITY,
                        allowContinuousAnimation = true,
                        overrideAnimationsAllowed = null
                    )
                ) {
                    DirectInputHabitRow(
                        item = item,
                        cardStyle = CardDesignStyle.SOFT_ELEVATED,
                        visualStyle = HabitVisualStyle.SUMMIT,
                        isHighlighted = false,
                        onOpenQuickModal = {},
                        onCompletePrimary = {},
                        onMarkNo = {},
                        onAutoSaveNumericValue = {},
                        allowContinuousAnimation = false,
                        overrideAnimationsAllowed = false
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Kendini sevmek").assertIsDisplayed()
    }

    /**
     * (e) Bugun ekraninda 12 aliskanliklik listede hizli kaydirma (fling) cokmeye yol acmaz, en fazla 3 kart animasyonu calisir.
     */
    @Test
    fun e_scrolling12HabitListWithRichVisualCardsNeverCrashes(): Unit = runBlocking {
        val dao = app.container.database.habitDao()
        repeat(12) { idx ->
            dao.insertHabit(
                HabitEntity(
                    title = "Seviye Kartı Test ${idx + 1}",
                    type = HabitType.GOOD
                )
            )
        }
        app.container.preferencesStore.setHabitVisualStyle(HabitVisualStyle.STAR)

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

        repeat(8) {
            composeRule.onNodeWithTag("today_lazy_list").performTouchInput { swipeUp(durationMillis = 70L) }
            composeRule.onNodeWithTag("today_lazy_list").performTouchInput { swipeDown(durationMillis = 70L) }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_collapsible_top_bar").assertIsDisplayed()
    }

    /**
     * (f) Seviye adlari (Tohum, Filiz, Kok, Govde, Kimlik), puanlama motoru ve Seviye Vitrini ornek degerleri degismedi.
     */
    @Test
    fun f_tierNamesScoringEngineAndShowcaseSampleMetricsArePreserved() {
        assertEquals(
            listOf("Tohum", "Filiz", "Kök", "Gövde", "Kimlik"),
            HabitMasteryTier.entries.map { it.title }
        )

        val today = LocalDayHelper.todayEpochDay()
        val logs = (0 until 72).map { d ->
            HabitLogEntity(
                habitId = 1L,
                dateEpochDay = today - d,
                status = HabitLogStatus.FULL,
                votesEarned = 1
            )
        }
        val testHabit = HabitEntity(
            id = 1L,
            title = "Test",
            type = HabitType.GOOD
        )
        val info = HabitMasteryEngine.evaluateHistory(
            habit = testHabit,
            logs = logs,
            todayEpochDay = today
        )
        assertEquals(HabitMasteryTier.IDENTITY, info.tier)
        assertEquals(72.0, info.accumulatedDays, 0.01)

        // Seviye Vitrini ornek metrikleri
        val seeds = LevelShowcaseSampleFactory.habitSeeds
        assertEquals("Meditasyon", seeds[0].title)
        assertEquals(46, seeds[1].recent28RatePercent)
        assertEquals(64, seeds[2].recent28RatePercent)
        assertEquals("Sigara azaltma", seeds[3].title)
        assertEquals(24, seeds[3].accumulatedDays)
        assertEquals(75, seeds[3].recent28RatePercent)
        assertEquals("Kendini sevmek", seeds[4].title)
        assertEquals(70, seeds[4].accumulatedDays)
        assertEquals(91, seeds[4].recent28RatePercent)

        val smokeCard = LevelShowcaseSampleFactory.buildItem(
            seed = seeds[3],
            tier = HabitMasteryTier.TRUNK,
            isDoneToday = false
        )
        composeRule.setContent {
            KimlikIzTheme {
                DirectInputHabitRow(
                    item = smokeCard,
                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                    visualStyle = HabitVisualStyle.ARCHITECTURE,
                    isHighlighted = false,
                    onOpenQuickModal = {},
                    onCompletePrimary = {},
                    onMarkNo = {},
                    onAutoSaveNumericValue = {},
                    overrideAnimationsAllowed = false
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sigara azaltma").assertIsDisplayed()
        composeRule.onNodeWithText("Bugün 6/10 dal · Kimlik'e 42 gün").assertIsDisplayed()
    }
}
