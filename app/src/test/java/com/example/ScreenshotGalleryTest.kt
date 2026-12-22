package com.example

import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.lazy.LazyColumn
import com.example.ui.today.calmTodayItems
import com.example.ui.today.CalmTodayProgress
import com.example.ui.today.CalmHabitActions
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.HabitVisualStyle
import com.example.data.preferences.LevelEffectsMode
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.TodayCardStyle
import com.example.data.preferences.UserPreferences
import com.example.domain.model.GoldilocksSuggestion
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.HabitMasteryInfo
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.ChainCellState
import com.example.domain.model.ChainDayCell
import com.example.ui.settings.AppearanceContent
import com.example.ui.theme.KimlikIzTheme
import com.example.ui.today.CalmGroupSurface
import com.example.ui.today.CalmHabitRowContent
import com.example.ui.components.HabitColor
import com.example.ui.components.HabitColorPickerRow
import com.example.ui.components.resolve
import com.example.ui.today.buildCalmGroups
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Ekran goruntusu galerisi: uygulamanin gercek bilesenlerini ornek veriyle cizer ve
 * build/screenshots/ altina PNG olarak kaydeder. CI bu dosyalari "screenshots" dalina koyar.
 * Testler hicbir sey dogrulamaz; yalnizca goruntu uretir.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ScreenshotGalleryTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun save(name: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1500)
        val view = composeRule.activity.window.decorView.rootView
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    private fun item(
        id: Long,
        title: String,
        tier: HabitMasteryTier,
        next: HabitMasteryTier?,
        progress: Float,
        streak: Int,
        minute: Int?,
        type: HabitType = HabitType.GOOD,
        target: Double? = null,
        status: HabitLogStatus? = null,
        value: Double? = null,
        twoMin: String = "",
        color: String = "",
        unit: String = "dal"
    ) = HabitDashboardItem(
        habit = HabitEntity(
            id = id, title = title, type = type, targetValue = target,
            targetUnit = if (target != null) unit else "",
            twoMinuteVersion = twoMin,
            colorKey = color
        ),
        identity = null,
        stack = null,
        stages = emptyList(),
        todayStatus = status,
        todayMeasuredValue = value,
        activeStreakDays = streak,
        isInRecoveryMode = false,
        goldilocksSuggestion = GoldilocksSuggestion.NONE,
        chainCells = (27 downTo 0).map { off ->
            val st = when {
                off == 0 -> when (status) {
                    HabitLogStatus.FULL -> ChainCellState.COMPLETED_FULL
                    HabitLogStatus.TWO_MINUTE -> ChainCellState.COMPLETED_TWO_MIN
                    HabitLogStatus.SKIPPED -> ChainCellState.SKIPPED
                    HabitLogStatus.AVOIDED -> ChainCellState.AVOIDED
                    null -> ChainCellState.EMPTY
                }
                off <= streak -> if (off % 6 == 0) ChainCellState.COMPLETED_TWO_MIN else if (off % 9 == 0) ChainCellState.RECOVERY_PROTECTED else ChainCellState.COMPLETED_FULL
                off == streak + 1 -> ChainCellState.SKIPPED
                off % 3 == 0 -> ChainCellState.COMPLETED_FULL
                else -> ChainCellState.EMPTY
            }
            ChainDayCell(epochDay = 20000L - off, state = st, isToday = off == 0)
        },
        totalAvoidanceDays = 0,
        mastery = HabitMasteryInfo(
            tier = tier,
            nextTier = next,
            accumulatedDays = streak.toDouble(),
            activeStreakDays = streak,
            recent28RatePercent = (40 + streak).coerceAtMost(95),
            progressToNext = progress,
            daysToNextTier = if (next != null) ((1f - progress) * 20).toInt() + 1 else 0
        ),
        reminderEnabled = minute != null,
        reminderMinutes = listOfNotNull(minute)
    )

    private val sampleHabits by lazy {
        listOf(
            item(1, "Meditasyon", HabitMasteryTier.SPROUT, HabitMasteryTier.ROOT, 0.6f, 4, 7 * 60 + 15, target = 10.0, value = 5.0, status = HabitLogStatus.TWO_MINUTE, unit = "dk", color = "teal"),
            item(2, "Kendini sevmek", HabitMasteryTier.ROOT, HabitMasteryTier.TRUNK, 0.45f, 9, 7 * 60 + 30, status = HabitLogStatus.FULL),
            item(3, "Diksiyon", HabitMasteryTier.SEED, HabitMasteryTier.SPROUT, 0.66f, 2, 8 * 60 + 30, twoMin = "Bir paragrafı yüksek sesle oku", color = "purple"),
            item(4, "Sigara", HabitMasteryTier.TRUNK, HabitMasteryTier.IDENTITY, 0.36f, 24, 9 * 60, type = HabitType.BAD, target = 10.0, value = 6.0),
            item(5, "Hareket", HabitMasteryTier.ROOT, HabitMasteryTier.TRUNK, 0.43f, 9, 17 * 60 + 30, twoMin = "Ayakkabını giy, kapıdan çık", color = "green"),
            item(6, "Eğlence ekranı", HabitMasteryTier.SPROUT, HabitMasteryTier.ROOT, 0.7f, 5, 20 * 60, status = HabitLogStatus.FULL),
            item(7, "Kitap", HabitMasteryTier.SPROUT, HabitMasteryTier.ROOT, 0.57f, 4, 20 * 60 + 30, twoMin = "Bir sayfa oku", color = "amber", target = 10.0, value = 4.0, unit = "sayfa"),
            item(8, "Akşam kapanışı", HabitMasteryTier.SEED, HabitMasteryTier.SPROUT, 0.2f, 0, 21 * 60 + 30, status = HabitLogStatus.SKIPPED),
            item(9, "Uyku", HabitMasteryTier.SEED, HabitMasteryTier.SPROUT, 0.33f, 1, 22 * 60, twoMin = "Telefonu odadan çıkar"),
            item(10, "MSP", HabitMasteryTier.IDENTITY, null, 1f, 70, 22 * 60 + 45, twoMin = "Nefes ve farkındalık", color = "pink")
        )
    }

    private val noActions = CalmHabitActions({}, {}, {}, { _, _ -> }, {}, {}, {})

    @Composable
    private fun TodayMock(style: HabitVisualStyle, effects: LevelEffectsMode, cardStyle: TodayCardStyle = TodayCardStyle.COMPACT) {
        val (groups, done) = buildCalmGroups(sampleHabits)
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CalmTodayProgress(
                    completedCount = 3,
                    totalCount = 10,
                    nextLine = "Sıradaki · 17:30 Hareket",
                    onOpenRoadmap = {}
                )
                // Uygulamadaki liste oldugu gibi cizilir
                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    calmTodayItems(
                        groups = groups,
                        done = done,
                        cardStyle = cardStyle,
                        visualStyle = style,
                        levelEffects = effects,
                        actions = noActions,
                        doneTitle = "Bugün yaptıkların",
                        doneExpanded = true,
                        onToggleDone = {},
                        nowMinute = 15 * 60 + 50
                    )
                }
            }
        }
    }

    private fun today(
        name: String, theme: ThemePreference, palette: AppColorPalette,
        style: HabitVisualStyle = HabitVisualStyle.TREE, cardStyle: TodayCardStyle = TodayCardStyle.COMPACT,
        fontScale: Float = 1f
    ) {
        composeRule.setContent {
            KimlikIzTheme(themePreference = theme, colorPalette = palette) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    TodayMock(style, LevelEffectsMode.SUBTLE, cardStyle)
                }
            }
        }
        save(name)
    }

    private fun appearance(
        name: String, theme: ThemePreference, palette: AppColorPalette,
        cardStyle: TodayCardStyle = TodayCardStyle.COMPACT
    ) {
        val prefs = UserPreferences(themePreference = theme, colorPalette = palette, todayCardStyle = cardStyle)
        composeRule.setContent {
            KimlikIzTheme(themePreference = theme, colorPalette = palette) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    AppearanceContent(
                        prefs = prefs,
                        systemMotionAllowed = true,
                        onNavigateBack = {},
                        onReset = {},
                        onSelectTheme = {},
                        onSelectPalette = {},
                        onToggleDynamicColor = {},
                        onSelectVisualStyle = {},
                        onSelectLevelEffects = {},
                        onToggleHaptics = {}
                    )
                }
            }
        }
        save(name)
    }

    private data class ColorRow(
        val title: String, val tier: HabitMasteryTier, val progress: Float, val detail: String,
        val color: HabitColor, val done: Boolean = false, val counter: Boolean = false
    )

    private val colorRows = listOf(
        ColorRow("Meditasyon", HabitMasteryTier.SPROUT, 0.6f, "4 gün · 07:15", HabitColor.TEAL, done = true),
        ColorRow("Kendini sevmek", HabitMasteryTier.IDENTITY, 1f, "70 gün · 07:30", HabitColor.PINK),
        ColorRow("Diksiyon", HabitMasteryTier.SEED, 0.66f, "2 gün · 08:30", HabitColor.PURPLE),
        ColorRow("Sigara", HabitMasteryTier.TRUNK, 0.36f, "24 gün · sınır 10", HabitColor.RED, counter = true),
        ColorRow("Hareket", HabitMasteryTier.ROOT, 0.43f, "9 gün · 17:30", HabitColor.GREEN, done = true),
        ColorRow("Eğlence ekranı", HabitMasteryTier.SPROUT, 0.7f, "5 gün · 20:00", HabitColor.ORANGE),
        ColorRow("Kitap", HabitMasteryTier.ROOT, 0.57f, "12 gün · 20:30", HabitColor.AMBER),
        ColorRow("Uyku", HabitMasteryTier.SEED, 0.33f, "1 gün · 22:00", HabitColor.INDIGO),
        ColorRow("Bakım rutini", HabitMasteryTier.TRUNK, 0.2f, "30 gün · 22:30", HabitColor.BLUE, done = true),
        ColorRow("MSP", HabitMasteryTier.IDENTITY, 1f, "70 gün · 22:45", HabitColor.SLATE)
    )

    @Composable
    private fun ColorsMock() {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                androidx.compose.material3.Text(
                    "Alışkanlık rengi",
                    style = MaterialTheme.typography.titleMedium
                )
                HabitColorPickerRow(selected = HabitColor.PINK, onSelect = {})
                CalmGroupSurface {
                    colorRows.forEachIndexed { i, r ->
                        if (i > 0) androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        CalmHabitRowContent(
                            title = r.title, tier = r.tier, levelProgress = r.progress, detail = r.detail,
                            isCounter = r.counter, counterValue = 6.0, counterTarget = 10.0,
                            isDone = r.done, isSkipped = false, isBad = r.counter,
                            visualStyle = HabitVisualStyle.TREE, levelEffects = LevelEffectsMode.SUBTLE,
                            onToggle = {}, onSetCounterValue = {}, onOpenQuickModal = {}, onOpenDetail = {}, onOpenLevel = {},
                            tint = r.color.resolve()
                        )
                    }
                }
            }
        }
    }

    private fun colors(name: String, theme: ThemePreference) {
        composeRule.setContent {
            KimlikIzTheme(themePreference = theme, colorPalette = AppColorPalette.GLOBAL_SLATE) { ColorsMock() }
        }
        save(name)
    }

    @Test
    @Config(qualifiers = "w400dp-h2200dp-xhdpi")
    fun kart_detayli_koyu() = today("08_kart_detayli_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.DETAILED)

    @Test
    @Config(qualifiers = "w400dp-h2000dp-xhdpi")
    fun kart_seviye_koyu() = today("09_kart_seviye_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.LEVEL)

    @Test
    @Config(qualifiers = "w400dp-h2000dp-xhdpi")
    fun kart_seviye_acik() = today("10_kart_seviye_acik", ThemePreference.LIGHT, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.LEVEL)

    @Test
    @Config(qualifiers = "w400dp-h880dp-xhdpi")
    fun gorunum_detayli_koyu() = appearance("11_gorunum_detayli_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, TodayCardStyle.DETAILED)

    @Test
    @Config(qualifiers = "w400dp-h1900dp-xhdpi")
    fun bugun_izgara_koyu() = today("20_bugun_izgara_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.GRID)

    @Test
    @Config(qualifiers = "w400dp-h1100dp-xhdpi")
    fun bugun_akis_koyu() = today("21_bugun_akis_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.TIMELINE)

    @Test
    @Config(qualifiers = "w400dp-h1500dp-xhdpi")
    fun bugun_odak_koyu() = today("22_bugun_odak_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.FOCUS)

    @Test
    @Config(qualifiers = "w400dp-h1300dp-xhdpi")
    fun bugun_halkalar_koyu() = today("23_bugun_halkalar_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.RINGS)

    @Test
    @Config(qualifiers = "w400dp-h1200dp-xhdpi")
    fun bugun_dolan_koyu() = today("24_bugun_dolan_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.FILL)

    @Test
    @Config(qualifiers = "w400dp-h1200dp-xhdpi")
    fun bugun_hafta_koyu() = today("25_bugun_hafta_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.WEEK)

    // Telefon uyumu: dar ekran, buyuk yazi, acik tema ve katlanir/tablet genisligi
    @Test
    @Config(qualifiers = "w320dp-h2600dp-xhdpi")
    fun uyum_dar_izgara() = today("30_uyum_320_izgara", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.GRID)

    @Test
    @Config(qualifiers = "w320dp-h1300dp-xhdpi")
    fun uyum_dar_hafta() = today("31_uyum_320_hafta", ThemePreference.LIGHT, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.WEEK)

    @Test
    @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun uyum_360_halkalar() = today("32_uyum_360_halkalar_acik", ThemePreference.LIGHT, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.RINGS)

    @Test
    @Config(qualifiers = "w360dp-h2000dp-xhdpi")
    fun uyum_buyuk_yazi_akis() = today("33_uyum_buyuk_yazi_akis", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.TIMELINE, fontScale = 1.5f)

    @Test
    @Config(qualifiers = "w720dp-h1100dp-xhdpi")
    fun uyum_genis_izgara() = today("34_uyum_720_izgara", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.GRID)

    @Test
    @Config(qualifiers = "w400dp-h880dp-xhdpi")
    fun gorunum_akis() = appearance("35_gorunum_akis_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, TodayCardStyle.TIMELINE)

    private fun sidebar(name: String, theme: ThemePreference) {
        composeRule.setContent {
            KimlikIzTheme(themePreference = theme, colorPalette = AppColorPalette.GLOBAL_SLATE) {
                Surface(color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f), modifier = Modifier.fillMaxSize()) {
                    androidx.compose.foundation.layout.Row {
                        androidx.compose.material3.ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                            com.example.ui.settings.SettingsSidebar(
                                active = com.example.ui.settings.SettingsSectionTab.DATA,
                                advancedEnabled = false,
                                onSelect = {},
                                onOpenAppearance = {}
                            )
                        }
                    }
                }
            }
        }
        save(name)
    }

    @Test
    @Config(qualifiers = "w400dp-h2300dp-xhdpi")
    fun zincir_koyu() = today("14_zincir_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.CHAIN)

    @Test
    @Config(qualifiers = "w400dp-h2300dp-xhdpi")
    fun zincir_acik() = today("15_zincir_acik", ThemePreference.LIGHT, AppColorPalette.GLOBAL_SLATE, cardStyle = TodayCardStyle.CHAIN)

    @Test
    @Config(qualifiers = "w400dp-h520dp-xhdpi")
    fun deger_girisi_koyu() {
        composeRule.setContent {
            KimlikIzTheme(themePreference = ThemePreference.DARK, colorPalette = AppColorPalette.GLOBAL_SLATE) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            androidx.compose.material3.Text("Meditasyon", style = MaterialTheme.typography.headlineSmall)
                            com.example.ui.today.CalmValueEntryContent(
                                kind = com.example.ui.today.CalmEntryKind.DURATION,
                                text = "15", onTextChange = {}, target = 10.0, unit = "dk"
                            )
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                androidx.compose.material3.TextButton(onClick = {}) { androidx.compose.material3.Text("Vazgeç") }
                                androidx.compose.material3.TextButton(onClick = {}) { androidx.compose.material3.Text("Kaydet") }
                            }
                        }
                    }
                }
            }
        }
        save("16_deger_girisi_koyu")
    }

    @Test
    @Config(qualifiers = "w400dp-h420dp-xhdpi")
    fun hakkinda_koyu() {
        composeRule.setContent {
            KimlikIzTheme(themePreference = ThemePreference.DARK, colorPalette = AppColorPalette.GLOBAL_SLATE) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        com.example.ui.settings.AboutAndCrashReportCard(
                            crashReportText = null, onCopyReport = {}, onShareReport = {}, onClearReport = {},
                            versionName = "1.1.0", buildNumber = 123
                        )
                    }
                }
            }
        }
        save("17_hakkinda_koyu")
    }

    @Test
    @Config(qualifiers = "w400dp-h820dp-xhdpi")
    fun ayarlar_kenar_cubugu_koyu() = sidebar("12_ayarlar_kenar_cubugu_koyu", ThemePreference.DARK)

    @Test
    @Config(qualifiers = "w400dp-h820dp-xhdpi")
    fun ayarlar_kenar_cubugu_acik() = sidebar("13_ayarlar_kenar_cubugu_acik", ThemePreference.LIGHT)

    @Test
    @Config(qualifiers = "w400dp-h980dp-xhdpi")
    fun renkler_koyu() = colors("06_renkler_koyu", ThemePreference.DARK)

    @Test
    @Config(qualifiers = "w400dp-h980dp-xhdpi")
    fun renkler_acik() = colors("07_renkler_acik", ThemePreference.LIGHT)

    @Test
    @Config(qualifiers = "w400dp-h1240dp-xhdpi")
    fun bugun_koyu() = today("01_bugun_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE)

    @Test
    @Config(qualifiers = "w400dp-h1240dp-xhdpi")
    fun bugun_acik() = today("02_bugun_acik", ThemePreference.LIGHT, AppColorPalette.GLOBAL_SLATE)

    @Test
    @Config(qualifiers = "w400dp-h880dp-xhdpi")
    fun gorunum_koyu() = appearance("03_gorunum_koyu", ThemePreference.DARK, AppColorPalette.GLOBAL_SLATE)

    @Test
    @Config(qualifiers = "w400dp-h880dp-xhdpi")
    fun gorunum_acik() = appearance("04_gorunum_acik", ThemePreference.LIGHT, AppColorPalette.GLOBAL_SLATE)

    @Test
    @Config(qualifiers = "w400dp-h1240dp-xhdpi")
    fun bugun_zumrut_zirve_koyu() =
        today("05_bugun_zumrut_zirve_koyu", ThemePreference.DARK, AppColorPalette.EMERALD_FOREST, HabitVisualStyle.SUMMIT)
}
