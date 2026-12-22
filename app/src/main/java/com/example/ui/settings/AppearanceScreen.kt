package com.example.ui.settings

import androidx.compose.ui.platform.LocalConfiguration
import com.example.ui.today.isCollection
import com.example.ui.today.CalmTimeline
import com.example.ui.today.CalmListEntry
import com.example.ui.today.CalmHabitCollection
import com.example.ui.today.CalmFocusCard
import com.example.ui.components.resolve
import com.example.ui.components.HabitColor
import com.example.domain.model.LocalDayHelper
import com.example.domain.model.ChainCellState
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.HabitVisualStyle
import com.example.data.preferences.LevelEffectsMode
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserPreferences
import com.example.domain.model.HabitMasteryTier
import com.example.ui.components.HabitTierEmblemIcon
import com.example.ui.components.MotionAndColorUtils
import com.example.ui.theme.palettePreviewSwatches
import com.example.ui.today.CalmGroupSurface
import com.example.ui.today.CalmHabitRowContent
import com.example.ui.today.CalmCardData
import com.example.ui.today.CalmStyledHabitCard
import com.example.data.preferences.TodayCardStyle

/**
 * Gorunum ekrani (Ben sekmesinden acilir).
 * Ust kisimda sabit, dokunulabilir canli onizleme; altinda tum gorunum secenekleri.
 * Her secim aninda uygulanir ve onizlemede gorunur. Veriye dokunmaz.
 */
@Composable
fun AppearanceScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val systemMotionAllowed = remember { MotionAndColorUtils.isSystemAnimationAllowed(context) }
    AppearanceContent(
        prefs = prefs,
        systemMotionAllowed = systemMotionAllowed,
        onNavigateBack = onNavigateBack,
        onReset = viewModel::resetAppearanceDefaults,
        onSelectTheme = viewModel::setThemePreference,
        onSelectPalette = viewModel::setColorPalette,
        onToggleDynamicColor = viewModel::setDynamicColor,
        onSelectVisualStyle = viewModel::setHabitVisualStyle,
        onSelectLevelEffects = viewModel::setLevelEffects,
        onToggleHaptics = viewModel::setHapticFeedbackEnabled,
        onSelectCardStyle = viewModel::setTodayCardStyle
    )
}

/** Durumsuz icerik: ekran goruntusu testleri ve onizleme icin dogrudan cagrilabilir. */
@Composable
fun AppearanceContent(
    prefs: UserPreferences,
    systemMotionAllowed: Boolean,
    onNavigateBack: () -> Unit,
    onReset: () -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectPalette: (AppColorPalette) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectVisualStyle: (HabitVisualStyle) -> Unit,
    onSelectLevelEffects: (LevelEffectsMode) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectCardStyle: (TodayCardStyle) -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme

    // Onizleme durumu (yalnizca bellekte)
    val previewDone = remember { mutableStateMapOf(0 to false, 1 to true, 3 to false) }
    var previewCount by remember { mutableDoubleStateOf(6.0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("appearance_screen")
    ) {
        // Ust cubuk
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("appearance_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri dön")
            }
            Text(
                text = "Görünüm",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onReset,
                modifier = Modifier.testTag("appearance_reset_btn")
            ) { Text("Varsayılan") }
        }

        // Sabit canli onizleme
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 660.dp)
                .align(Alignment.CenterHorizontally)
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                .testTag("appearance_preview"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Önizleme",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Dokunarak dene",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
            // Kucuk ekranda ve yatayda seceneklere yer kalsin: onizleme en cok ekranin %38'i, gerisi kayar
            val previewMax = (LocalConfiguration.current.screenHeightDp * 0.38f).coerceIn(140f, 320f).dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = previewMax)
                    .verticalScroll(rememberScrollState())
            ) {
                if (prefs.todayCardStyle == TodayCardStyle.COMPACT) {
                    CalmGroupSurface {
                        PreviewRow(
                            title = "Meditasyon", tier = HabitMasteryTier.SEED, progress = 0.33f,
                            detail = "1 gün · 07:15", done = previewDone[0] == true,
                            onToggle = { previewDone[0] = !(previewDone[0] ?: false) },
                            style = prefs.habitVisualStyle, effects = prefs.levelEffects
                        )
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                        PreviewRow(
                            title = "Hareket", tier = HabitMasteryTier.ROOT, progress = 0.43f,
                            detail = "9 gün · 17:30", done = previewDone[1] == true,
                            onToggle = { previewDone[1] = !(previewDone[1] ?: false) },
                            style = prefs.habitVisualStyle, effects = prefs.levelEffects
                        )
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                        CalmHabitRowContent(
                            title = "Sigara",
                            tier = HabitMasteryTier.TRUNK,
                            levelProgress = 0.36f,
                            detail = "24 gün · sınır 10",
                            isCounter = true,
                            counterValue = previewCount,
                            counterTarget = 10.0,
                            isDone = false,
                            isSkipped = false,
                            isBad = true,
                            visualStyle = prefs.habitVisualStyle,
                            levelEffects = prefs.levelEffects,
                            onToggle = {},
                            onSetCounterValue = { previewCount = it },
                            onOpenQuickModal = {},
                            onOpenDetail = {},
                            onOpenLevel = {}
                        )
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                        PreviewRow(
                            title = "Kendini sevmek", tier = HabitMasteryTier.IDENTITY, progress = 1f,
                            detail = "70 gün · 07:30", done = previewDone[3] == true,
                            onToggle = { previewDone[3] = !(previewDone[3] ?: false) },
                            style = prefs.habitVisualStyle, effects = prefs.levelEffects
                        )
                    }
                } else {
                    StylePreview(prefs = prefs, isDone = { previewDone[it] == true }) { key ->
                        previewDone[key] = !(previewDone[key] ?: false)
                    }
                }
            }
        }

        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

        // Secenekler
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 660.dp)
                .align(Alignment.CenterHorizontally)
                .testTag("appearance_options_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item(key = "card_style") {
                OptionSection(title = "Kart görünümü", subtitle = "Bugün ekranında alışkanlıkların nasıl görüneceği") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column {
                            TodayCardStyle.entries.forEachIndexed { index, style ->
                                if (index > 0) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 60.dp)
                                        .selectable(
                                            selected = prefs.todayCardStyle == style,
                                            role = Role.RadioButton,
                                            onClick = { onSelectCardStyle(style) }
                                        )
                                        .padding(horizontal = 12.dp)
                                        .testTag("appearance_card_${style.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(selected = prefs.todayCardStyle == style, onClick = null)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(style.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(style.subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "theme_mode") {
                OptionSection(title = "Tema") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val modes = listOf(
                            Triple(ThemePreference.SYSTEM, "Telefon", Icons.Rounded.BrightnessAuto),
                            Triple(ThemePreference.LIGHT, "Açık", Icons.Rounded.LightMode),
                            Triple(ThemePreference.DARK, "Koyu", Icons.Rounded.DarkMode)
                        )
                        modes.forEachIndexed { index, (mode, label, icon) ->
                            SegmentedButton(
                                selected = prefs.themePreference == mode,
                                onClick = { onSelectTheme(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                                icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("appearance_theme_${mode.name.lowercase()}")
                            ) { Text(label) }
                        }
                    }
                }
            }

            item(key = "palette") {
                OptionSection(
                    title = "Renk",
                    subtitle = if (prefs.dynamicColorEnabled) "Duvar kağıdı renkleri kullanılıyor" else AppColorPaletteLabel(prefs.colorPalette)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(AppColorPalette.entries.toList(), key = { it.name }) { palette ->
                            PaletteSwatch(
                                palette = palette,
                                selected = !prefs.dynamicColorEnabled && prefs.colorPalette == palette,
                                onClick = {
                                    if (prefs.dynamicColorEnabled) onToggleDynamicColor(false)
                                    onSelectPalette(palette)
                                }
                            )
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SwitchRow(
                            title = "Duvar kağıdına uy",
                            subtitle = "Renkler telefonunun duvar kağıdından alınır",
                            checked = prefs.dynamicColorEnabled,
                            onCheckedChange = onToggleDynamicColor,
                            testTag = "appearance_dynamic_color"
                        )
                    }
                }
            }

            item(key = "visual_style") {
                OptionSection(
                    title = "Seviye simgeleri",
                    subtitle = "Alışkanlığın seviyesini gösteren küçük simge"
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(HabitVisualStyle.entries.toList(), key = { it.name }) { style ->
                            VisualStyleChip(
                                style = style,
                                selected = prefs.habitVisualStyle == style,
                                onClick = { onSelectVisualStyle(style) }
                            )
                        }
                    }
                }
            }

            item(key = "effects") {
                OptionSection(
                    title = "Animasyonlar",
                    subtitle = if (systemMotionAllowed) null else "Telefonunda \"Animasyonları kaldır\" veya güç tasarrufu açık; animasyonlar görünmez."
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column {
                            LevelEffectsMode.entries.forEachIndexed { index, mode ->
                                if (index > 0) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 60.dp)
                                        .selectable(
                                            selected = prefs.levelEffects == mode,
                                            role = Role.RadioButton,
                                            onClick = { onSelectLevelEffects(mode) }
                                        )
                                        .padding(horizontal = 12.dp)
                                        .testTag("appearance_effects_${mode.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(selected = prefs.levelEffects == mode, onClick = null)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mode.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            mode.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "haptics") {
                OptionSection(title = "Dokunuş") {
                    SwitchRow(
                        title = "Titreşim",
                        subtitle = "İşaretlerken kısa bir titreşim",
                        checked = prefs.hapticFeedbackEnabled,
                        onCheckedChange = onToggleHaptics,
                        testTag = "appearance_haptics"
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewRow(
    title: String,
    tier: HabitMasteryTier,
    progress: Float,
    detail: String,
    done: Boolean,
    onToggle: () -> Unit,
    style: HabitVisualStyle,
    effects: LevelEffectsMode
) {
    CalmHabitRowContent(
        title = title,
        tier = tier,
        levelProgress = progress,
        detail = detail,
        isCounter = false,
        counterValue = 0.0,
        counterTarget = 0.0,
        isDone = done,
        isSkipped = false,
        isBad = false,
        visualStyle = style,
        levelEffects = effects,
        onToggle = onToggle,
        onSetCounterValue = {},
        onOpenQuickModal = {},
        onOpenDetail = {},
        onOpenLevel = {}
    )
}

/** Secilen gorunumun ornek verili, dokunulabilir onizlemesi. Uzun gorunumler kendi icinde kayar. */
@Composable
private fun StylePreview(prefs: UserPreferences, isDone: (Int) -> Boolean, onToggle: (Int) -> Unit) {
    fun entry(key: Int, tint: Color?, data: CalmCardData) = CalmListEntry(
        id = -key.toLong(),
        data = data,
        tint = tint,
        onToggle = { onToggle(key) },
        onTwoMinute = { onToggle(key) }
    )
    val move = entry(
        1, HabitColor.GREEN.resolve(),
        previewCard("Hareket", HabitMasteryTier.ROOT, 0.43f, "2 dk: Ayakkabını giy", 9, 64, "12 gün", "Gövde’ye 12 gün", "17:30", isDone(1))
    )
    val book = entry(
        2, HabitColor.AMBER.resolve(),
        previewCard("Kitap", HabitMasteryTier.SPROUT, 0.6f, "2 dk: Bir sayfa oku", 4, 50, "3 gün", "Kök’e 3 gün", "20:30", isDone(2))
    )
    val love = entry(
        3, HabitColor.PINK.resolve(),
        previewCard("Kendini sevmek", HabitMasteryTier.IDENTITY, 1f, "2 dk: 1 nazik cümle söyle", 70, 91, "Zirve", "En üst seviye", "07:30", isDone(3))
    )
    val style = prefs.todayCardStyle
    Column(modifier = Modifier.fillMaxWidth()) {
        when {
            style.isCollection -> CalmHabitCollection(
                entries = listOf(move, book, love),
                cardStyle = style,
                visualStyle = prefs.habitVisualStyle,
                levelEffects = prefs.levelEffects
            )

            style == TodayCardStyle.TIMELINE -> CalmTimeline(
                entries = listOf(love, move, book),
                nowMinute = 15 * 60 + 50,
                levelEffects = prefs.levelEffects
            )

            style == TodayCardStyle.FOCUS -> CalmFocusCard(move, prefs.habitVisualStyle, prefs.levelEffects, compact = true)

            else -> CalmStyledHabitCard(
                data = love.data, cardStyle = style, visualStyle = prefs.habitVisualStyle, levelEffects = prefs.levelEffects,
                tint = love.tint, onToggle = love.onToggle, onTwoMinute = love.onTwoMinute,
                onSetCounterValue = {}, onOpenQuickModal = {}, onOpenDetail = {}, onOpenLevel = {}
            )
        }
    }
}

private fun previewCard(
    title: String, tier: HabitMasteryTier, progress: Float, step: String, streak: Int, rate: Int,
    nextShort: String, nextLong: String, time: String, done: Boolean
) = CalmCardData(
    title = title, tier = tier, levelProgress = progress, detail = "$streak gün · $time", step = step,
    streakDays = streak, rate28Percent = rate, nextShort = nextShort, nextLong = nextLong, timeLabel = time,
    isCounter = false, counterValue = 0.0, counterTarget = 0.0, isDone = done, isSkipped = false, isBad = false,
    chain = sampleChain,
    dayEpoch = LocalDayHelper.todayEpochDay()
)

private val sampleChain: List<ChainCellState> = run {
    val F = ChainCellState.COMPLETED_FULL
    val T = ChainCellState.COMPLETED_TWO_MIN
    val S = ChainCellState.SKIPPED
    val R = ChainCellState.RECOVERY_PROTECTED
    val E = ChainCellState.EMPTY
    List(14) { E } + listOf(F, F, S, E, F, F, T, F, R, F, F, F, F, E)
}

private fun AppColorPaletteLabel(palette: AppColorPalette): String = palette.displayName

@Composable
private fun OptionSection(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        content()
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun PaletteSwatch(
    palette: AppColorPalette,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val (primary, secondary, _) = palettePreviewSwatches(palette)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp)
            .semantics { contentDescription = palette.displayName }
            .testTag("appearance_palette_${palette.name.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) cs.onSurface else cs.outlineVariant,
                    shape = CircleShape
                )
                .padding(if (selected) 5.dp else 3.dp)
                .clip(CircleShape)
                .background(primary),
            contentAlignment = Alignment.BottomEnd
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(secondary)
            )
            if (selected) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        Text(
            text = palette.displayName.substringBefore(" "),
            fontSize = 11.sp,
            color = if (selected) cs.onSurface else cs.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VisualStyleChip(
    style: HabitVisualStyle,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainerLow)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp)
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 12.dp)
            .testTag("appearance_visual_${style.name.lowercase()}")
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
            HabitTierEmblemIcon(
                style = style,
                tier = HabitMasteryTier.SEED,
                iconColor = cs.onSurfaceVariant,
                animationsEnabled = false,
                iconSize = 14.dp
            )
            HabitTierEmblemIcon(
                style = style,
                tier = HabitMasteryTier.IDENTITY,
                iconColor = if (selected) cs.primary else cs.onSurface,
                animationsEnabled = false,
                iconSize = 22.dp
            )
        }
        Text(
            text = style.displayName,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) cs.onSurface else cs.onSurfaceVariant
        )
    }
}
