package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.CharacterPillarScore
import com.example.domain.model.CharacterPillarType
import com.example.domain.model.DecayState
import com.example.domain.model.IdentityEvolutionSnapshot
import com.example.domain.model.IdentityStageSpec
import com.example.domain.model.LocalDayHelper
import kotlin.math.roundToInt

internal fun stageIcon(stage: IdentityStageSpec): ImageVector = when (stage.level) {
    1 -> Icons.Rounded.Timeline
    2 -> Icons.Rounded.Visibility
    3 -> Icons.Rounded.SelfImprovement
    4 -> Icons.Rounded.Shield
    5 -> Icons.Rounded.Psychology
    6 -> Icons.Rounded.MilitaryTech
    else -> Icons.Rounded.WorkspacePremium
}

internal fun pillarIcon(type: CharacterPillarType): ImageVector = when (type) {
    CharacterPillarType.BODY -> Icons.Rounded.FitnessCenter
    CharacterPillarType.MIND -> Icons.Rounded.Psychology
    CharacterPillarType.FRAME -> Icons.Rounded.Shield
    CharacterPillarType.STABILITY -> Icons.Rounded.LocalFireDepartment
}

/**
 * Acilip kapanabilen (collapsible) profesyonel Seviye / Kimlik Evrimi karti:
 * - Kapaliyken: tek bakista Evre, canli guc, gunluk ozet, ince ilerleme cubugu ve acma oku
 * - Acildiginda: sonraki evre detayi, 4 sutunlu karakter dengesi ve yol haritasi / odul erisimi
 */
@Composable
fun IdentityRankHeroCard(
    evolution: IdentityEvolutionSnapshot,
    completedToday: Int,
    totalHabits: Int,
    bestActiveStreak: Int,
    monkModeStartEpochDay: Long,
    customNextReward: String,
    cardStyle: CardDesignStyle,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenRoadmap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentStage = evolution.currentStage
    val nextStage = evolution.nextStage
    val activeRewardText = customNextReward.ifBlank {
        nextStage?.defaultReward ?: currentStage.defaultReward
    }

    val monkDay = if (monkModeStartEpochDay > 0L) {
        ((LocalDayHelper.todayEpochDay() - monkModeStartEpochDay).toInt() + 1).coerceIn(1, 21)
    } else 0

    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isExpanded) 0.68f else 0.50f),
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    )

    val isDecaying = evolution.decayState == DecayState.DECAYING
    val statusBadgeBg = when (evolution.decayState) {
        DecayState.DECAYING -> MaterialTheme.colorScheme.errorContainer
        DecayState.REST_DAY_SHIELD -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
    }
    val statusBadgeFg = when (evolution.decayState) {
        DecayState.DECAYING -> MaterialTheme.colorScheme.onErrorContainer
        DecayState.REST_DAY_SHIELD -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
    val statusBadgeIcon = when (evolution.decayState) {
        DecayState.DECAYING -> Icons.Rounded.TrendingDown
        DecayState.REST_DAY_SHIELD -> Icons.Rounded.BatteryChargingFull
        DecayState.TWO_MIN_SHIELD -> Icons.Rounded.Shield
        DecayState.GRACE_DAY_1 -> Icons.Rounded.Shield
        DecayState.ACTIVE_MOMENTUM -> Icons.Rounded.Bolt
    }
    val statusBadgeLabel = when (evolution.decayState) {
        DecayState.REST_DAY_SHIELD -> "Şarj"
        DecayState.TWO_MIN_SHIELD -> "2 Dk"
        DecayState.GRACE_DAY_1 -> "Kalkan"
        DecayState.DECAYING -> "-${evolution.consecutiveMissedDays}g"
        DecayState.ACTIVE_MOMENTUM -> if (evolution.todayCapReached) {
            "Tavan ✓"
        } else {
            "+${evolution.todayEarnedPower}/${evolution.todayDailyCap}"
        }
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rank_chevron_rotation"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("identity_rank_hero_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            width = if (cardStyle == CardDesignStyle.CRISP_OUTLINED) 1.2.dp else 1.dp,
            color = if (isDecaying) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (cardStyle == CardDesignStyle.SOFT_ELEVATED) 1.5.dp else 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
        ) {
            // Her zaman gorunen kompakt & zarif Seviye Baslik Satiri (dokununca acilir/kapanir)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("rank_card_expand_toggle"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = stageIcon(currentStage),
                                contentDescription = "Evre ${currentStage.romanNumeral}",
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "EVRE ${currentStage.romanNumeral}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${evolution.livePower} Güç",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (totalHabits > 0) {
                                Text(
                                    text = "• $completedToday/$totalHabits",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = currentStage.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = statusBadgeBg,
                        border = BorderStroke(1.dp, statusBadgeFg.copy(alpha = 0.26f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = statusBadgeIcon,
                                contentDescription = null,
                                tint = statusBadgeFg,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = statusBadgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusBadgeFg
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isExpanded) "Seviye detayını kapat" else "Seviye detayını aç",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }
                }

                // Kapali durumda incecik, sik bir seviye cubugu
                if (!isExpanded) {
                    LinearProgressIndicator(
                        progress = { evolution.stageProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(MaterialTheme.shapes.small),
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            // Acilir Detay Paneli: Ilerleme, 4 Sutunlu Karakter Dengesi ve Odul / Yol Haritasi
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                        .testTag("rank_card_expanded_content"),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )

                    // 1. Evre Ilerleme Cubugu
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    evolution.isDemotedFromPeak ->
                                        "Zirven: ${evolution.peakStage.title} (Dönüşte +%20 ivme)"
                                    nextStage != null ->
                                        "Sonraki: ${nextStage.title}"
                                    else ->
                                        "Zirve Kimlik Evresi"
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
                                    "${evolution.remainingToNext} güç (%${(evolution.stageProgress * 100f).roundToInt()})"
                                } else {
                                    "%100"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { evolution.stageProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(MaterialTheme.shapes.small),
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                            strokeCap = StrokeCap.Round
                        )
                    }

                    // 2. 4 Sutunlu Karakter Dengesi
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.64f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "4 Sütunlu Karakter Dengesi",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (monkDay > 0) {
                                        "Denge %${evolution.overallBalancePercent} • Rahip $monkDay/21"
                                    } else {
                                        "Bugün $completedToday/$totalHabits • Seri ${bestActiveStreak}g"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                evolution.pillars.forEach { pillar ->
                                    PillarMiniColumn(
                                        pillar = pillar,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // 3. Odul & Yol Haritasi Kisa Yolu (dokununca tam yol haritasi acilir)
                    Surface(
                        onClick = onOpenRoadmap,
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rank_card_open_roadmap")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (evolution.rewardUnlocked) Icons.Rounded.AutoAwesome else Icons.Rounded.CardGiftcard,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (evolution.rewardUnlocked) {
                                            "Ödül Kilidi Açıldı ✓"
                                        } else {
                                            "Kalıcılık ${evolution.retentionDaysInStage}/${evolution.retentionTargetDays}g"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "• Yol Haritası",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = activeRewardText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Kimlik evrimi yol haritasını aç",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillarMiniColumn(
    pillar: CharacterPillarScore,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = pillarIcon(pillar.type),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = pillar.type.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        LinearProgressIndicator(
            progress = { (pillar.percent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(MaterialTheme.shapes.small),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round
        )
        Text(
            text = "%${pillar.percent}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
