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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlin.math.roundToInt

private val LEVEL_REWARD_PRESETS = listOf(
    "Kaliteli spor / koşu ekipmanı",
    "Seçtiğim 2 özel kitap yatırımı",
    "Hafta sonu doğa veya sahil kaçamağı",
    "Suçluluksuz tam gün dinlenme",
    "Uzun süredir hedeflediğim özel alım"
)

private enum class LevelPanelTab(val label: String, val tag: String) {
    LEVELS("Seviyeler", "level_panel_tab_levels"),
    BALANCE("4 Sütun", "level_panel_tab_balance"),
    REWARD("Ödül & Kalkan", "level_panel_tab_reward")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdentityRankRoadmapSheet(
    evolution: IdentityEvolutionSnapshot,
    customNextReward: String,
    onSaveCustomReward: (String) -> Unit,
    onToggleTodayRestDay: () -> Unit,
    onOpenHabitAudit: () -> Unit = {},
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
            // 1. Ust Hero Seviye Ozeti (Aninda okunur: Mevcut Seviye + Ilerleme + 3 Temel Sayac)
            LevelHeroSummaryCard(evolution = evolution)

            // 2. Temiz 3 Sekmeli Gezinme (Seviyeler | 4 Sutun | Odul & Kalkan)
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
private fun LevelHeroSummaryCard(
    evolution: IdentityEvolutionSnapshot
) {
    val currentStage = evolution.currentStage
    val nextStage = evolution.nextStage
    val progressPct = (evolution.stageProgress * 100f).roundToInt()
    val heroGradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("level_panel_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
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
                            contentDescription = "Seviye ${currentStage.level}",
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
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "SEVİYE ${currentStage.level} / ${IdentityEvolutionEngine.stages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "Evre ${currentStage.romanNumeral}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        text = "${evolution.livePower}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Canlı Güç",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Sonraki Seviye Ilerleme Cubugu
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (nextStage != null) {
                            "Sonraki: ${nextStage.title} (${nextStage.minPower} güç)"
                        } else {
                            "Zirve seviyeye ulaştın"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (nextStage != null) {
                            "${evolution.remainingToNext} kaldı · %$progressPct"
                        } else {
                            "%100"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { evolution.stageProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                )
            }

            // 3 Net Sayac Seridi (Bugun | Denge | Asinma)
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
                    HeroMiniMetric(
                        label = "Bugünkü Puan",
                        value = "${evolution.todayEarnedPower} / ${evolution.todayDailyCap}",
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(0.75f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    HeroMiniMetric(
                        label = "4 Sütun Denge",
                        value = "%${evolution.overallBalancePercent}",
                        valueColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(0.75f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    HeroMiniMetric(
                        label = "28g Aşınma",
                        value = if (evolution.totalDecayPenalty > 0) "-${evolution.totalDecayPenalty}" else "0",
                        valueColor = if (evolution.totalDecayPenalty > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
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
private fun LevelsRoadmapTabContent(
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
                    text = "Kimlik Seviye Basamakları",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${currentStage.level}/${stages.size} açıldı",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                stages.forEachIndexed { index, stage ->
                    val unlocked = evolution.livePower >= stage.minPower
                    val isCurrent = stage.level == currentStage.level
                    val wasPeak = evolution.isDemotedFromPeak && stage.level == evolution.peakStage.level
                    val isLast = index == stages.lastIndex

                    StageTimelineRow(
                        stage = stage,
                        unlocked = unlocked,
                        isCurrent = isCurrent,
                        wasPeak = wasPeak,
                        remainingPower = (stage.minPower - evolution.livePower).coerceAtLeast(0),
                        showConnectorBelow = !isLast
                    )
                }
            }
        }

        // 2. Aliskanlik Kart Renk Seviyeleri (Sv.1 Tohum -> Sv.5 Kimlik)
        HabitMasteryLegendCard()
    }
}

@Composable
private fun StageTimelineRow(
    stage: IdentityStageSpec,
    unlocked: Boolean,
    isCurrent: Boolean,
    wasPeak: Boolean,
    remainingPower: Int,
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
                            text = "Sv.${stage.level} · ${stage.title}",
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
                        text = when {
                            unlocked -> "${stage.minPower}+ güç"
                            else -> "${stage.minPower} (+$remainingPower)"
                        },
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
                    text = "Alışkanlık Kart Seviyeleri",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Aksatmadan sürdürdüğün alışkanlıkların kart rengi açıktan koyuya derinleşir.",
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
                        HabitMasteryTier.SPROUT -> "3-6g"
                        HabitMasteryTier.ROOT -> "7-20g"
                        HabitMasteryTier.TRUNK -> "21-65g"
                        HabitMasteryTier.IDENTITY -> "66+g"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.containerColor,
                        border = BorderStroke(1.dp, palette.borderColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Sv.${tier.level}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.titleColor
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
private fun FourPillarsTabContent(
    evolution: IdentityEvolutionSnapshot,
    onOpenHabitAudit: () -> Unit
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

        val coachNote = evolution.overloadWarning ?: evolution.imbalanceHint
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
private fun RewardAndRulesTabContent(
    evolution: IdentityEvolutionSnapshot,
    rewardInput: String,
    onRewardInputChange: (String) -> Unit,
    onSaveCustomReward: (String) -> Unit,
    onToggleTodayRestDay: () -> Unit
) {
    val currentStage = evolution.currentStage
    val nextStage = evolution.nextStage

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Bilincli Sarj Gunu Kalkani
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
                            evolution.isTodayRestDay -> "Bugün kalkan aktif — sıfır aşınma."
                            evolution.restDayUsedThisWeek -> "Bu haftaki 1 dinlenme hakkını kullandın."
                            else -> "Haftada 1 gün suçluluksuz dinlenme kalkanı."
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

        // 2. 7 Gun Kalicilik & Kisisel Odul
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
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Seviye Ödülü & Kalıcılık",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (evolution.rewardUnlocked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = if (evolution.rewardUnlocked) {
                                "Açıldı ✓"
                            } else {
                                "${evolution.retentionDaysInStage}/${evolution.retentionTargetDays} Gün"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (evolution.rewardUnlocked) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // 7 Gunluk Kalicilik Nokta Gostergesi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(evolution.retentionTargetDays) { idx ->
                        val filled = idx < evolution.retentionDaysInStage
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                        )
                    }
                }

                Text(
                    text = "Mevcut seviyeni ${evolution.retentionTargetDays} gün koruduğunda kendi ödülün açılır.",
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

        // 3. Puan & Asinma Kurallari (Sade, taranabilir 3 satir)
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
                    text = "Puan Sistemi Nasıl Çalışır?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                RuleBulletRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Günlük Tavan: ${evolution.todayDailyCap} Güç",
                    subtitle = "İlk 3 adım +10, 4-5. adım +6 puan verir; sağlıklı ritmi korur."
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                RuleBulletRow(
                    icon = Icons.Rounded.Shield,
                    title = "1. Boş Gün Toleransı",
                    subtitle = "Tek gün aksatmada seri korunur; 2 dk adım bile aşınmayı durdurur."
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                RuleBulletRow(
                    icon = Icons.Rounded.TrendingDown,
                    title = "2+ Ardışık Boş Gün Aşınması",
                    subtitle = "Üst üste 2+ boş günde canlı güç -%5 → -%8 → -%11 kademeli düşer."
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
