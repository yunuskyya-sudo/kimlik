package com.example.ui.showcase

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitVisualStyle
import com.example.data.preferences.ThemePreference
import com.example.domain.model.ChainCellState
import com.example.domain.model.ChainDayCell
import com.example.domain.model.GoldilocksSuggestion
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.HabitMasteryInfo
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.IdentityStageSpec
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.identityStageSurface
import com.example.ui.components.rememberAnimatedStageVisualSpec
import com.example.ui.theme.KimlikIzTheme
import com.example.ui.theme.palettePreviewSwatches
import com.example.ui.today.DirectInputHabitRow

/**
 * Seviye Vitrini'nde onizlenen 6 tema paleti.
 * Secim yalnizca bu ekrana ozeldir; gercek kullanici tercihini (UserPreferencesStore) ASLA degistirmez.
 */
val SHOWCASE_PREVIEW_PALETTES: List<AppColorPalette> = listOf(
    AppColorPalette.GLOBAL_SLATE,
    AppColorPalette.EMERALD_FOREST,
    AppColorPalette.ROYAL_AMETHYST,
    AppColorPalette.SUNSET_TERRACOTTA,
    AppColorPalette.AEGEAN_TURQUOISE,
    AppColorPalette.OBSIDIAN_GOLD
)

data class ShowcaseHabitSeed(
    val id: Long,
    val title: String,
    val initialTier: HabitMasteryTier,
    val accumulatedDays: Int,
    val recent28RatePercent: Int,
    val streakDays: Int,
    val isBad: Boolean = false,
    val targetValue: Double? = null,
    val targetUnit: String = "",
    val doneMeasuredValue: Double? = null,
    val last7Pattern: List<ChainCellState>
)

internal object LevelShowcaseSampleFactory {

    val habitSeeds: List<ShowcaseHabitSeed> = listOf(
        ShowcaseHabitSeed(
            id = 9001L,
            title = "Meditasyon",
            initialTier = HabitMasteryTier.SEED,
            accumulatedDays = 1,
            recent28RatePercent = 20,
            streakDays = 1,
            last7Pattern = listOf(
                ChainCellState.EMPTY,
                ChainCellState.EMPTY,
                ChainCellState.EMPTY,
                ChainCellState.EMPTY,
                ChainCellState.EMPTY,
                ChainCellState.COMPLETED_TWO_MIN,
                ChainCellState.COMPLETED_FULL
            )
        ),
        ShowcaseHabitSeed(
            id = 9002L,
            title = "Kitap",
            initialTier = HabitMasteryTier.SPROUT,
            accumulatedDays = 4,
            recent28RatePercent = 46,
            streakDays = 4,
            last7Pattern = listOf(
                ChainCellState.EMPTY,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.EMPTY,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL
            )
        ),
        ShowcaseHabitSeed(
            id = 9003L,
            title = "Hareket",
            initialTier = HabitMasteryTier.ROOT,
            accumulatedDays = 9,
            recent28RatePercent = 64,
            streakDays = 9,
            last7Pattern = listOf(
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_TWO_MIN,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL
            )
        ),
        ShowcaseHabitSeed(
            id = 9004L,
            title = "Sigara azaltma",
            initialTier = HabitMasteryTier.TRUNK,
            accumulatedDays = 24,
            recent28RatePercent = 75,
            streakDays = 24,
            isBad = true,
            targetValue = 10.0,
            targetUnit = "dal",
            doneMeasuredValue = 6.0,
            last7Pattern = listOf(
                ChainCellState.AVOIDED,
                ChainCellState.AVOIDED,
                ChainCellState.AVOIDED,
                ChainCellState.AVOIDED,
                ChainCellState.COMPLETED_TWO_MIN,
                ChainCellState.AVOIDED,
                ChainCellState.AVOIDED
            )
        ),
        ShowcaseHabitSeed(
            id = 9005L,
            title = "Kendini sevmek",
            initialTier = HabitMasteryTier.IDENTITY,
            accumulatedDays = 70,
            recent28RatePercent = 91,
            streakDays = 70,
            last7Pattern = listOf(
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL,
                ChainCellState.COMPLETED_FULL
            )
        )
    )

    fun buildItem(
        seed: ShowcaseHabitSeed,
        tier: HabitMasteryTier,
        isDoneToday: Boolean,
        customNumericValue: Double? = null
    ): HabitDashboardItem {
        val today = LocalDayHelper.todayEpochDay()
        val nextTier = HabitMasteryTier.entries.firstOrNull { it.level == tier.level + 1 }
        val effectiveDays = when {
            tier == seed.initialTier -> seed.accumulatedDays
            tier == HabitMasteryTier.SEED -> 1
            tier == HabitMasteryTier.SPROUT -> 4
            tier == HabitMasteryTier.ROOT -> 11
            tier == HabitMasteryTier.TRUNK -> 28
            else -> 72
        }
        val effectiveRate = when {
            tier == seed.initialTier -> seed.recent28RatePercent
            tier == HabitMasteryTier.SEED -> 20
            tier == HabitMasteryTier.SPROUT -> 45
            tier == HabitMasteryTier.ROOT -> 66
            tier == HabitMasteryTier.TRUNK -> 78
            else -> 92
        }
        val progressToNext = if (nextTier == null) {
            1f
        } else {
            val span = (nextTier.minAccumulatedDays - tier.minAccumulatedDays).coerceAtLeast(1)
            ((effectiveDays - tier.minAccumulatedDays).toFloat() / span.toFloat()).coerceIn(0.18f, 0.92f)
        }
        val daysToNext = if (nextTier == null) {
            0
        } else {
            (nextTier.minAccumulatedDays - effectiveDays).coerceAtLeast(1)
        }

        val cells = seed.last7Pattern.mapIndexed { idx, state ->
            val offset = seed.last7Pattern.size - 1 - idx
            val effectiveState = if (offset == 0) {
                if (isDoneToday) {
                    if (seed.isBad) ChainCellState.AVOIDED else ChainCellState.COMPLETED_FULL
                } else {
                    ChainCellState.EMPTY
                }
            } else {
                state
            }
            ChainDayCell(
                epochDay = today - offset,
                state = effectiveState,
                isToday = offset == 0
            )
        }

        val habit = HabitEntity(
            id = seed.id * 10L + if (isDoneToday) 1L else 0L,
            title = seed.title,
            type = if (seed.isBad) HabitType.BAD else HabitType.GOOD,
            targetValue = seed.targetValue,
            targetUnit = seed.targetUnit
        )

        val mastery = HabitMasteryInfo(
            tier = tier,
            peakTier = tier,
            nextTier = nextTier,
            accumulatedDays = effectiveDays.toDouble(),
            peakAccumulatedDays = effectiveDays.toDouble(),
            recent14RatePercent = effectiveRate,
            recent28RatePercent = effectiveRate,
            activeStreakDays = seed.streakDays,
            bestStreakDays = seed.streakDays,
            progressToNext = progressToNext,
            daysToNextTier = daysToNext
        )

        val todayStatus = if (isDoneToday) {
            if (seed.isBad) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
        } else {
            null
        }
        val measured = if (seed.targetValue != null) {
            customNumericValue ?: if (isDoneToday) seed.doneMeasuredValue else seed.doneMeasuredValue
        } else {
            null
        }

        return HabitDashboardItem(
            habit = habit,
            identity = null,
            stack = null,
            stages = emptyList(),
            todayStatus = todayStatus,
            todayMeasuredValue = measured,
            todayNote = "",
            activeStreakDays = seed.streakDays,
            isInRecoveryMode = false,
            goldilocksSuggestion = GoldilocksSuggestion.NONE,
            chainCells = cells,
            totalAvoidanceDays = if (seed.isBad) effectiveDays else 0,
            allLogs = emptyList(),
            mastery = mastery
        )
    }

    fun stageSampleMetrics(stage: IdentityStageSpec): Pair<Int, Int> {
        val sampleDays = (stage.minAccumulationDays + when (stage.level) {
            1 -> 2
            2 -> 4
            3 -> 6
            4 -> 10
            5 -> 12
            6 -> 15
            else -> 24
        })
        val sampleConsistency = (stage.minConsistencyPercent + 6).coerceAtMost(96)
        return sampleDays to sampleConsistency
    }
}

/**
 * Seviye Vitrini (Yalnizca Bellek Ici Onizleme):
 * - Veritabanina ASLA yazmaz, puanlama motoruna dokunmaz, kullanici tema ayarini degistirmez.
 * - 5 ornek aliskanlik ("Bugun yapilmadi" ve "Bugun yapildi" cifti) + 7 Kimlik Evresi karti/avatari.
 * - 6 tema paleti + Acik/Koyu + "Isaretle" + "Seviye atlat" + "Animasyonlari azalt" onizleme kontrolleri.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LevelShowcaseScreen(
    onNavigateBack: () -> Unit,
    initialPalette: AppColorPalette = AppColorPalette.GLOBAL_SLATE,
    initialDarkTheme: Boolean = false,
    initialVisualStyle: HabitVisualStyle = HabitVisualStyle.TREE,
    modifier: Modifier = Modifier
) {
    var previewPalette by remember {
        mutableStateOf(
            if (initialPalette in SHOWCASE_PREVIEW_PALETTES) initialPalette else AppColorPalette.GLOBAL_SLATE
        )
    }
    var previewDark by remember { mutableStateOf(initialDarkTheme) }
    var previewVisualStyle by remember { mutableStateOf(initialVisualStyle) }
    var reduceMotionPreview by remember { mutableStateOf(false) }
    var checkInBurstNonce by remember { mutableLongStateOf(0L) }
    var selectedPromoteSeedId by remember { mutableLongStateOf(LevelShowcaseSampleFactory.habitSeeds.first().id) }
    var selectedStageLevel by remember { mutableIntStateOf(1) }

    val tierOverrides = remember {
        mutableStateMapOf<Long, HabitMasteryTier>().apply {
            LevelShowcaseSampleFactory.habitSeeds.forEach { put(it.id, it.initialTier) }
        }
    }
    val pendingCardDoneOverride = remember {
        mutableStateMapOf<Long, Boolean>()
    }
    val numericValueOverride = remember {
        mutableStateMapOf<Long, Double>()
    }

    val previewOverrideAnimations = !reduceMotionPreview
    val showcaseListState = rememberLazyListState()
    val animatedSeedIds by remember {
        derivedStateOf {
            val visibleKeys = showcaseListState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? Long }.toSet()
            val pool = LevelShowcaseSampleFactory.habitSeeds.filter { it.id in visibleKeys }
                .ifEmpty { LevelShowcaseSampleFactory.habitSeeds }
            pool.sortedByDescending { (tierOverrides[it.id] ?: it.initialTier).level }
                .take(3)
                .map { it.id }
                .toSet()
        }
    }

    KimlikIzTheme(
        themePreference = if (previewDark) ThemePreference.DARK else ThemePreference.LIGHT,
        colorPalette = previewPalette,
        dynamicColor = false
    ) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("level_showcase_screen"),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Sabit ust uyari bandi
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("showcase_preview_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Önizleme · örnek veri, kaydedilmez",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("showcase_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Geri dön"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Seviye Vitrini",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Alışkanlık seviyeleri ve kimlik evreleri",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { previewDark = !previewDark },
                            modifier = Modifier.testTag("showcase_dark_mode_toggle")
                        ) {
                            Icon(
                                imageVector = if (previewDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (previewDark) "Açık moda geç" else "Koyu moda geç",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = showcaseListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .testTag("showcase_lazy_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Ust Onizleme Kontrolleri (yalnizca bu ekran kapsaminda)
                    item(key = "showcase_controls") {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // 5 Gorsel Tarz Secici (yalnizca onizleme)
                                Text(
                                    text = "Görsel tarzı (yalnızca önizleme)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HabitVisualStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = previewVisualStyle == style,
                                            onClick = { previewVisualStyle = style },
                                            label = { Text(style.displayName, maxLines = 1) },
                                            modifier = Modifier.testTag("showcase_style_${style.name.lowercase()}")
                                        )
                                    }
                                }

                                // 6 Tema Paleti Secici
                                Text(
                                    text = "Tema paleti (yalnızca önizleme)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SHOWCASE_PREVIEW_PALETTES.forEach { palette ->
                                        val (swatchPrimary, _, _) = palettePreviewSwatches(palette)
                                        FilterChip(
                                            selected = previewPalette == palette,
                                            onClick = { previewPalette = palette },
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(swatchPrimary)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = palette.displayName,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag("showcase_palette_${palette.name.lowercase()}")
                                        )
                                    }
                                }

                                // Isaretle & Seviye atlat aksiyon dugmeleri
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { checkInBurstNonce += 1L },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("showcase_checkin_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("İşaretle")
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            val current = tierOverrides[selectedPromoteSeedId] ?: HabitMasteryTier.SEED
                                            val nextLevel = if (current.level >= HabitMasteryTier.IDENTITY.level) 1 else current.level + 1
                                            tierOverrides[selectedPromoteSeedId] = HabitMasteryTier.forLevel(nextLevel)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("showcase_levelup_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Seviye atlat")
                                    }
                                }

                                // Hangi ornek kartin seviye atlayacagini secme cipleri
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    LevelShowcaseSampleFactory.habitSeeds.forEach { seed ->
                                        val activeTier = tierOverrides[seed.id] ?: seed.initialTier
                                        FilterChip(
                                            selected = selectedPromoteSeedId == seed.id,
                                            onClick = { selectedPromoteSeedId = seed.id },
                                            label = { Text("${seed.title} (Sv.${activeTier.level})") },
                                            modifier = Modifier.testTag("showcase_select_habit_${seed.id}")
                                        )
                                    }
                                }

                                // "Animasyonlari azalt" onizleme anahtari
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Animasyonları azalt",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (reduceMotionPreview) {
                                                "Statik görünüm aktif (sürekli animasyonlar kapalı)"
                                            } else {
                                                "Nefes, ışık geçişi ve hale önizlemesi açık"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.testTag("showcase_motion_status_text")
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Switch(
                                        checked = reduceMotionPreview,
                                        onCheckedChange = { reduceMotionPreview = it },
                                        modifier = Modifier.testTag("showcase_reduce_motion_switch")
                                    )
                                }
                            }
                        }
                    }

                    // 2. Aliskanlik Seviyeleri (Sv.1 -> Sv.5) - Her biri "Bugun yapilmadi" ve "Bugun yapildi" halleriyle
                    item(key = "habits_section_header") {
                        Text(
                            text = "Alışkanlık Seviyeleri (Sv.1 – Sv.5)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(
                        items = LevelShowcaseSampleFactory.habitSeeds,
                        key = { it.id }
                    ) { seed ->
                        val activeTier = tierOverrides[seed.id] ?: seed.initialTier
                        val pendingDone = pendingCardDoneOverride[seed.id] ?: false
                        val pendingItem = LevelShowcaseSampleFactory.buildItem(
                            seed = seed,
                            tier = activeTier,
                            isDoneToday = pendingDone,
                            customNumericValue = numericValueOverride[seed.id * 10L]
                        )
                        val completedItem = LevelShowcaseSampleFactory.buildItem(
                            seed = seed,
                            tier = activeTier,
                            isDoneToday = true,
                            customNumericValue = numericValueOverride[seed.id * 10L + 1L]
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("showcase_habit_group_${seed.id}"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sv.${activeTier.level} · ${activeTier.title} — ${seed.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("showcase_habit_tier_label_${seed.id}")
                                )
                                Text(
                                    text = "Bugün yapılmadı / yapıldı",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Durum 1: Bugun yapilmadi
                            Text(
                                text = "Bugün yapılmadı",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            DirectInputHabitRow(
                                item = pendingItem,
                                cardStyle = CardDesignStyle.SOFT_ELEVATED,
                                visualStyle = previewVisualStyle,
                                isHighlighted = false,
                                onOpenQuickModal = { selectedPromoteSeedId = seed.id },
                                onCompletePrimary = { pendingCardDoneOverride[seed.id] = !pendingDone },
                                onMarkNo = { pendingCardDoneOverride[seed.id] = false },
                                onAutoSaveNumericValue = { v -> numericValueOverride[seed.id * 10L] = v },
                                allowContinuousAnimation = false,
                                overrideAnimationsAllowed = previewOverrideAnimations,
                                externalBurstToken = checkInBurstNonce,
                                modifier = Modifier.testTag("showcase_card_pending_${seed.id}")
                            )

                            // Durum 2: Bugun yapildi
                            Text(
                                text = "Bugün yapıldı",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            DirectInputHabitRow(
                                item = completedItem,
                                cardStyle = CardDesignStyle.SOFT_ELEVATED,
                                visualStyle = previewVisualStyle,
                                isHighlighted = false,
                                onOpenQuickModal = { selectedPromoteSeedId = seed.id },
                                onCompletePrimary = { checkInBurstNonce += 1L },
                                onMarkNo = {},
                                onAutoSaveNumericValue = { v -> numericValueOverride[seed.id * 10L + 1L] = v },
                                allowContinuousAnimation = seed.id in animatedSeedIds,
                                overrideAnimationsAllowed = previewOverrideAnimations,
                                externalBurstToken = checkInBurstNonce,
                                modifier = Modifier.testTag("showcase_card_done_${seed.id}")
                            )
                        }
                    }

                    // 3. Kimlik Evreleri (Evre I -> Evre VII)
                    item(key = "stages_section") {
                        IdentityStagesShowcaseSection(
                            selectedStageLevel = selectedStageLevel,
                            onSelectStageLevel = { selectedStageLevel = it },
                            animationsAllowed = previewOverrideAnimations
                        )
                    }

                    item(key = "showcase_bottom_spacer") {
                        Spacer(Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun IdentityStagesShowcaseSection(
    selectedStageLevel: Int,
    onSelectStageLevel: (Int) -> Unit,
    animationsAllowed: Boolean
) {
    val stages = IdentityEvolutionEngine.stages
    val selectedStage = stages.firstOrNull { it.level == selectedStageLevel } ?: stages.first()
    val animatedHeroSpec = rememberAnimatedStageVisualSpec(
        stageLevel = selectedStage.level,
        animationsAllowed = animationsAllowed
    )
    val (heroDays, heroConsistency) = LevelShowcaseSampleFactory.stageSampleMetrics(selectedStage)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("showcase_identity_stages_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Kimlik evreleri (Evre I – VII)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Bir evreye dokunarak yükseliş geçişini ve avatar çerçevesini canlı incele.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Secili evrenin canli gecisli baslik karti
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .identityStageSurface(
                    spec = animatedHeroSpec,
                    cornerRadius = 20.dp,
                    animationsAllowed = animationsAllowed
                )
                .padding(16.dp)
                .testTag("showcase_stage_hero_${selectedStage.level}")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ProfileAvatar(
                    displayName = "Deniz Kaya",
                    photoPath = "",
                    stageLevel = selectedStage.level,
                    size = 64.dp,
                    contentDescription = "Evre ${selectedStage.romanNumeral} profil çerçevesi",
                    overrideAnimationsAllowed = animationsAllowed
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Evre ${selectedStage.romanNumeral} · ${selectedStage.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = animatedHeroSpec.primaryContent
                        )
                        if (animatedHeroSpec.hasStarEmblem) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Zirve evre yıldızı",
                                tint = animatedHeroSpec.badgeFg,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = selectedStage.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = animatedHeroSpec.secondaryContent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Örnek: $heroDays gün birikim · %$heroConsistency tutarlılık",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = animatedHeroSpec.primaryContent
                    )
                }
            }
        }

        // Yatay kaydirilabilir 7 Evre kartlari + avatar cerceveleri
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("showcase_stages_row")
        ) {
            items(stages, key = { it.level }) { stage ->
                val spec = rememberAnimatedStageVisualSpec(
                    stageLevel = stage.level,
                    animationsAllowed = animationsAllowed
                )
                val (days, consistency) = LevelShowcaseSampleFactory.stageSampleMetrics(stage)
                val isSelected = stage.level == selectedStageLevel

                Box(
                    modifier = Modifier
                        .width(172.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .identityStageSurface(
                            spec = spec,
                            cornerRadius = 18.dp,
                            animationsAllowed = animationsAllowed
                        )
                        .clickable { onSelectStageLevel(stage.level) }
                        .padding(12.dp)
                        .testTag("showcase_stage_card_${stage.level}")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ProfileAvatar(
                            displayName = "DK",
                            photoPath = "",
                            stageLevel = stage.level,
                            size = 48.dp,
                            contentDescription = "Evre ${stage.romanNumeral} avatarı",
                            overrideAnimationsAllowed = animationsAllowed
                        )
                        Text(
                            text = "Evre ${stage.romanNumeral}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = spec.secondaryContent
                        )
                        Text(
                            text = stage.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = spec.primaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$days gün · %$consistency",
                            style = MaterialTheme.typography.labelSmall,
                            color = spec.secondaryContent
                        )
                        if (isSelected) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = spec.badgeBg
                            ) {
                                Text(
                                    text = "Seçili",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = spec.badgeFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
