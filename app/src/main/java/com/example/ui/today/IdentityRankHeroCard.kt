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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.HowToVote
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
import com.example.domain.model.IdentityEvolutionSnapshot
import com.example.domain.model.IdentityStageSpec
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.identityStageSurface
import com.example.ui.components.rememberAnimatedStageVisualSpec
import com.example.ui.components.rememberAnimationsAllowed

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
 * Acilip kapanabilen (collapsible) profesyonel Seviye / Kimlik Gucu karti:
 * - Kapaliyken: tek bakista Evre, Birikim, Tutarlilik, gunluk puan/basari ve ince ilerleme cubugu
 * - Acildiginda: Birikim & Tutarlilik ayri gostergeleri, sonraki evre icin iki ilerleme cubugu,
 *   28 gunluk kimlik oy orani, erime/onarim durumu, 4 sutunlu karakter dengesi ve yol haritasi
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

    val animationsAllowed = rememberAnimationsAllowed()
    val stageSpec = rememberAnimatedStageVisualSpec(
        stageLevel = currentStage.level,
        animationsAllowed = animationsAllowed
    )

    val isEroding = evolution.isEroding
    val statusBadgeBg = when {
        isEroding -> MaterialTheme.colorScheme.errorContainer
        evolution.justCompletedRepair -> MaterialTheme.colorScheme.primaryContainer
        evolution.isTodayRestDay -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
    }
    val statusBadgeFg = when {
        isEroding -> MaterialTheme.colorScheme.onErrorContainer
        evolution.justCompletedRepair -> MaterialTheme.colorScheme.onPrimaryContainer
        evolution.isTodayRestDay -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
    val statusBadgeIcon = when {
        isEroding -> Icons.Rounded.TrendingDown
        evolution.justCompletedRepair -> Icons.Rounded.AutoAwesome
        evolution.isTodayRestDay -> Icons.Rounded.BatteryChargingFull
        else -> Icons.Rounded.Bolt
    }
    val scoreSign = if (evolution.todayDailyScoreRounded > 0) "+" else ""
    val statusBadgeLabel = when {
        isEroding -> "-%1/gün"
        evolution.justCompletedRepair -> "Onarıldı ✓"
        evolution.isTodayRestDay -> "Şarj"
        else -> "${scoreSign}${evolution.todayDailyScoreRounded} · %${evolution.todaySuccessPercent}"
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
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (cardStyle == CardDesignStyle.SOFT_ELEVATED) 1.5.dp else 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .identityStageSurface(
                    spec = stageSpec,
                    cornerRadius = 24.dp,
                    animationsAllowed = animationsAllowed
                )
        ) {
            // Her zaman gorunen kompakt Seviye Baslik Satiri (dokununca acilir/kapanir)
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
                                text = "${evolution.accumulationDaysRounded}g · %${evolution.consistencyPercent}",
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

            // Acilir Detay Paneli: Birikim & Tutarlilik, Iki Ilerleme Cubugu, Kimlik Oy Orani, 4 Sutun ve Yol Haritasi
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

                    // 1. Iki Temel Gosterge: Birikim ve Tutarlilik ayri ayri
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Birikim",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${evolution.accumulationDaysRounded} gün",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Tutarlılık (28g)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "%${evolution.consistencyPercent}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    // 2. Bir Sonraki Evre Icin Iki Ayri Ilerleme Cubugu (Birikim + Tutarlilik)
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    nextStage != null -> "Sonraki Evre: ${nextStage.title}"
                                    else -> "Zirve Kimlik Evresi"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (evolution.isDemotedFromPeak) {
                                Text(
                                    text = "Zirve: ${evolution.peakStage.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        // Cubuk 1: Birikim
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.testTag("rank_birikim_progress")
                        ) {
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
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { evolution.accumulationProgressToNext },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(MaterialTheme.shapes.small),
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                strokeCap = StrokeCap.Round
                            )
                        }

                        // Cubuk 2: Tutarlilik
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.testTag("rank_tutarlilik_progress")
                        ) {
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
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { evolution.consistencyProgressToNext },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(MaterialTheme.shapes.small),
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }

                    // 3. Son 28 Gunluk Kimlik Oy Orani
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rank_vote_ratio_text")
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
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 4. Erime veya Onarim Durum Bildirimi (varsa)
                    val bannerMsg = evolution.statusBannerMessage
                    if (bannerMsg != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (evolution.isEroding) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rank_erosion_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (evolution.isEroding) Icons.Rounded.TrendingDown else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (evolution.isEroding) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (evolution.isEroding && evolution.repairProgressDays > 0) {
                                        "$bannerMsg (${evolution.repairProgressDays}/7)"
                                    } else {
                                        bannerMsg
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (evolution.isEroding) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            }
                        }
                    }

                    // 5. 4 Sutunlu Karakter Dengesi (Aynen korunur)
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

                    // 6. Odul & Yol Haritasi Kisa Yolu (dokununca tam yol haritasi acilir)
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
                                        imageVector = Icons.Rounded.CardGiftcard,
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
                                        text = "Zirve: ${evolution.peakStage.title}",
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
