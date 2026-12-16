package com.example.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ui.components.identityStageSurface
import com.example.ui.components.rememberAnimatedStageVisualSpec
import com.example.ui.components.rememberAnimationsAllowed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.CharacterPillarScore
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.IdentityEvolutionSnapshot
import com.example.domain.model.IdentityStageSpec
import com.example.ui.components.resolveHabitMasteryPalette

private val LEVEL_REWARD_PRESETS = listOf(
    "Kaliteli spor / koşu ekipmanı",
    "Seçtiğim 2 özel kitap yatırımı",
    "Hafta sonu doğa veya sahil kaçamağı",
    "Suçluluksuz tam gün dinlenme",
    "Uzun süredir hedeflediğim özel alım"
)

internal enum class LevelPanelTab(val label: String, val tag: String) {
    LEVELS("Seviyeler", "level_panel_tab_levels"),
    BALANCE("4 Sütun", "level_panel_tab_balance"),
    REWARD("Ödül & Kurallar", "level_panel_tab_reward")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdentityRankRoadmapSheet(
    evolution: IdentityEvolutionSnapshot,
    customNextReward: String,
    onSaveCustomReward: (String) -> Unit,
    onToggleTodayRestDay: () -> Unit,
    onOpenHabitAudit: () -> Unit = {},
    onOpenMilestones: (() -> Unit)? = null,
    onOpenWeeklySummary: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableStateOf(LevelPanelTab.LEVELS) }
    var rewardInput by remember(customNextReward) { mutableStateOf(customNextReward) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Ust Hero Seviye Ozeti (Mevcut Evre + Birikim/Tutarlilik + Iki Ilerleme Cubugu)
            LevelHeroSummaryCard(evolution = evolution)

            if (onOpenMilestones != null || onOpenWeeklySummary != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onOpenMilestones != null) {
                        FilledTonalButton(
                            onClick = onOpenMilestones,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("level_panel_open_milestones")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Rozetler")
                        }
                    }
                    if (onOpenWeeklySummary != null) {
                        FilledTonalButton(
                            onClick = onOpenWeeklySummary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("level_panel_open_weekly_summary")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Haftalık Özet")
                        }
                    }
                }
            }

            // 2. Temiz 3 Sekmeli Gezinme (Seviyeler | 4 Sutun | Odul & Kurallar)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                LevelPanelTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = LevelPanelTab.entries.size
                        ),
                        modifier = Modifier.testTag(tab.tag)
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Sekme Icerigi
            AnimatedContent(
                targetState = selectedTab,
                label = "level_panel_tab_content"
            ) { tab ->
                when (tab) {
                    LevelPanelTab.LEVELS -> LevelsRoadmapTabContent(evolution = evolution)
                    LevelPanelTab.BALANCE -> FourPillarsTabContent(
                        evolution = evolution,
                        onOpenHabitAudit = onOpenHabitAudit
                    )
                    LevelPanelTab.REWARD -> RewardAndRulesTabContent(
                        evolution = evolution,
                        rewardInput = rewardInput,
                        onRewardInputChange = { rewardInput = it },
                        onSaveCustomReward = onSaveCustomReward,
                        onToggleTodayRestDay = onToggleTodayRestDay
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun LevelHeroSummaryCard(
    evolution: IdentityEvolutionSnapshot
) {
    val currentStage = evolution.currentStage
    val nextStage = evolution.nextStage
    val animationsAllowed = rememberAnimationsAllowed()
    val stageSpec = rememberAnimatedStageVisualSpec(
        stageLevel = currentStage.level,
        animationsAllowed = animationsAllowed
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .identityStageSurface(
                spec = stageSpec,
                cornerRadius = 22.dp,
                animationsAllowed = animationsAllowed
            )
            .testTag("level_panel_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Seviye Rozeti + Unvan
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = stageIcon(currentStage),
                            contentDescription = "Evre ${currentStage.romanNumeral}",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = stageSpec.badgeBg
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                if (stageSpec.hasStarEmblem) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Bütünlük yıldızı",
                                        tint = stageSpec.badgeFg,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = "EVRE ${currentStage.romanNumeral} / VII",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = stageSpec.badgeFg
                                )
                            }
                        }
                        Text(
                            text = "Zirve: ${evolution.peakStage.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = currentStage.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${evolution.accumulationDaysRounded}g",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "%${evolution.consistencyPercent} Tutarlılık",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Sonraki Evre Icin Iki Ayri Ilerleme Cubugu (Birikim + Tutarlilik)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (nextStage != null) {
                        "Sonraki Evre: ${nextStage.title} (her iki şart birlikte)"
                    } else {
                        "Zirve seviyeye ulaştın"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = evolution.accumulationProgressLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "%${(evolution.accumulationProgressToNext * 100f).toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { evolution.accumulationProgressToNext },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        strokeCap = StrokeCap.Round
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = evolution.consistencyProgressLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "%${(evolution.consistencyProgressToNext * 100f).toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { evolution.consistencyProgressToNext },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            // Kimlik Oy Orani (28 gun)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HowToVote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = evolution.voteRatioMessage,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Erime / Onarim uyarisi (varsa)
            evolution.statusBannerMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (evolution.isEroding) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (evolution.isEroding) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // 3 Net Sayac Seridi (Bugunku Puan | Basari % | 4 Sutun Denge)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sign = if (evolution.todayDailyScoreRounded > 0) "+" else ""
                    HeroMiniMetric(
                        label = "Günlük Puan",
                        value = "$sign${evolution.todayDailyScoreRounded}",
                        valueColor = if (evolution.todayDailyScoreRounded < 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(0.75f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    HeroMiniMetric(
                        label = "Bugün Başarı",
                        value = "%${evolution.todaySuccessPercent}",
                        valueColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(0.75f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    HeroMiniMetric(
                        label = "4 Sütun Denge",
                        value = "%${evolution.overallBalancePercent}",
                        valueColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMiniMetric(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun LevelsRoadmapTabContent(
    evolution: IdentityEvolutionSnapshot
) {
    val stages = IdentityEvolutionEngine.stages
    val currentStage = evolution.currentStage

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. 7 Kimlik Seviyesi Dikey Yol Haritasi
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kimlik Evreleri (Birikim + Tutarlılık)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${currentStage.level}/${stages.size} aktif",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                stages.forEachIndexed { index, stage ->
                    val unlocked = stage.level <= currentStage.level
                    val isCurrent = stage.level == currentStage.level
                    val wasPeak = evolution.isDemotedFromPeak && stage.level == evolution.peakStage.level
                    val isLast = index == stages.lastIndex

                    StageTimelineRow(
                        stage = stage,
                        unlocked = unlocked,
                        isCurrent = isCurrent,
                        wasPeak = wasPeak,
                        showConnectorBelow = !isLast
                    )
                }
            }
        }

        // 2. Aliskanlik Ustalik Kademeleri (Sv.1 Tohum -> Sv.5 Kimlik)
        HabitMasteryLegendCard()
    }
}

@Composable
private fun StageTimelineRow(
    stage: IdentityStageSpec,
    unlocked: Boolean,
    isCurrent: Boolean,
    wasPeak: Boolean,
    showConnectorBelow: Boolean
) {
    val nodeBg = when {
        isCurrent -> MaterialTheme.colorScheme.primary
        unlocked -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val nodeFg = when {
        isCurrent -> MaterialTheme.colorScheme.onPrimary
        unlocked -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val connectorColor = if (unlocked && !isCurrent) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sol Dikey Zaman Cizgisi
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(34.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = nodeBg,
                contentColor = nodeFg,
                border = if (isCurrent) {
                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                } else null,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            isCurrent -> stageIcon(stage)
                            unlocked -> Icons.Rounded.Check
                            else -> Icons.Rounded.Lock
                        },
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            if (showConnectorBelow) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(vertical = 3.dp)
                        .background(connectorColor)
                )
            }
        }

        // Sag Seviye Karti
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = when {
                isCurrent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                unlocked -> MaterialTheme.colorScheme.surfaceContainerLow
                else -> MaterialTheme.colorScheme.surfaceContainerLowest
            },
            border = BorderStroke(
                width = if (isCurrent) 1.5.dp else 1.dp,
                color = when {
                    isCurrent -> MaterialTheme.colorScheme.primary
                    unlocked -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                }
            ),
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (showConnectorBelow) 10.dp else 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = if (isCurrent) 12.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${stage.romanNumeral} · ${stage.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (unlocked) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isCurrent) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        } else if (wasPeak) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Zirven",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Text(
                        text = "${stage.minAccumulationDays}g / %${stage.minConsistencyPercent}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                if (isCurrent || !unlocked) {
                    Text(
                        text = stage.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitMasteryLegendCard() {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("level_panel_mastery_legend")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Alışkanlık Ustalık Kademeleri",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Her alışkanlığın kendi birikimi ve son dönem oranına göre modern seviye rengi ve rozeti kademeli olarak yükselir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HabitMasteryTier.entries.forEach { tier ->
                    val palette = resolveHabitMasteryPalette(
                        tier = tier,
                        isBad = false,
                        isNoToday = false,
                        cardStyle = CardDesignStyle.SOFT_ELEVATED
                    )
                    val dayRange = when (tier) {
                        HabitMasteryTier.SEED -> "0-2g"
                        HabitMasteryTier.SPROUT -> "3+g"
                        HabitMasteryTier.ROOT -> "7g·%60"
                        HabitMasteryTier.TRUNK -> "21g·%70"
                        HabitMasteryTier.IDENTITY -> "66g·%85"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.containerColor,
                        border = BorderStroke(palette.borderWidthDp.dp, palette.borderColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(palette.accentBarColor)
                            )
                            Text(
                                text = "Sv.${tier.level}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.badgeFg
                            )
                            Text(
                                text = tier.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = dayRange,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.subtitleColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun FourPillarsTabContent(
    evolution: IdentityEvolutionSnapshot,
    onOpenHabitAudit: () -> Unit,
    showAuditButton: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "4 Sütunlu Karakter Dengesi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Son 14 günlük istikrar dağılımın",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Genel %${evolution.overallBalancePercent}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // 2x2 Ferah Sutun Izgarasi
        val chunked = evolution.pillars.chunked(2)
        chunked.forEach { rowPillars ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowPillars.forEach { pillar ->
                    PillarDetailTile(
                        pillar = pillar,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowPillars.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        val coachNote = evolution.imbalanceHint
        if (coachNote != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = coachNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        if (showAuditButton) {
            FilledTonalButton(
                onClick = onOpenHabitAudit,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("roadmap_open_habit_audit_btn")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Alışkanlık Denetimi (Ekle / Sadeleştir)", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PillarDetailTile(
    pillar: CharacterPillarScore,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = pillarIcon(pillar.type),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = pillar.type.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "%${pillar.percent}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { (pillar.percent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Text(
                text = pillar.type.shortHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun RewardAndRulesTabContent(
    evolution: IdentityEvolutionSnapshot,
    rewardInput: String,
    onRewardInputChange: (String) -> Unit,
    onSaveCustomReward: (String) -> Unit,
    onToggleTodayRestDay: () -> Unit
) {
    val currentStage = evolution.currentStage
    val nextStage = evolution.nextStage

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Bilincli Sarj Gunu
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Bilinçli Şarj Günü",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            evolution.isTodayRestDay -> "Bugün bilinçli dinlenme günü olarak işaretli."
                            evolution.restDayUsedThisWeek -> "Bu haftaki 1 dinlenme gününü kullandın."
                            else -> "Haftada 1 gün bilinçli toparlanma günü işaretle."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (evolution.isTodayRestDay) {
                    OutlinedButton(
                        onClick = onToggleTodayRestDay,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("rest_day_toggle_btn")
                    ) {
                        Text("Kaldır", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    FilledTonalButton(
                        onClick = onToggleTodayRestDay,
                        enabled = !evolution.restDayUsedThisWeek,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("rest_day_toggle_btn")
                    ) {
                        Text("Aktif Et", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // 2. Kisisel Evre Odulu
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Sonraki Evre Ödülün",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = if (nextStage != null) {
                        "${nextStage.title} evresi (${nextStage.minAccumulationDays} gün Birikim ve %${nextStage.minConsistencyPercent} Tutarlılık) açıldığında kendini neyle ödüllendireceksin?"
                    } else {
                        "Zirve evreye ulaştın; bu standardı kutlayacak özel ödülünü belirleyebilirsin."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = rewardInput,
                    onValueChange = onRewardInputChange,
                    placeholder = { Text(nextStage?.defaultReward ?: currentStage.defaultReward) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rank_custom_reward_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LEVEL_REWARD_PRESETS, key = { it }) { preset ->
                        SuggestionChip(
                            onClick = { onRewardInputChange(preset) },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Button(
                    onClick = { onSaveCustomReward(rewardInput) },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rank_save_reward_btn")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ödül Hedefini Kaydet")
                }
            }
        }

        // 3. Yeni Puanlama, Erime ve Onarim Kurallari
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Kimlik Gücü Nasıl Çalışır?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                RuleBulletRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Eşit Ağırlık · Normalize Günlük Puan (-50..107)",
                    subtitle = "Her alışkanlık eşit değerdedir (+10 tam, +6 iki dakikalık/tam limit). Günlük puan aktif alışkanlık oranına çevrilir; Farkındalık +4 ve Dürtü kaydı +3 ekler."
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                RuleBulletRow(
                    icon = Icons.Rounded.Shield,
                    title = "Birikim + Tutarlılık Çift Şartı",
                    subtitle = "Evreler hem toplam pozitif Birikim hem de son 28 günlük Tutarlılık şartı birlikte sağlanınca açılır. Toparlanma (+5 Geri Dönüş, +3 İlerleme) ödüllendirilir."
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                RuleBulletRow(
                    icon = Icons.Rounded.TrendingDown,
                    title = "Kademeli Erime ve 7 Günlük Onarım",
                    subtitle = "14 gün üst üste şartın altında kalınırsa 15. günden itibaren birikim günde %1 erir (zirvenin %50'sinin altına inmez). 7 başarılı günle kaybın yarısı geri kazanılır."
                )
            }
        }
    }
}

@Composable
private fun RuleBulletRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
