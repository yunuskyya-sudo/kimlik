package com.example.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

@Composable
fun IdentityRankHeroCard(
    evolution: IdentityEvolutionSnapshot,
    completedToday: Int,
    totalHabits: Int,
    bestActiveStreak: Int,
    monkModeStartEpochDay: Long,
    customNextReward: String,
    cardStyle: CardDesignStyle,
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
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    )

    val isDecaying = evolution.decayState == DecayState.DECAYING
    val statusBadgeBg = when (evolution.decayState) {
        DecayState.DECAYING -> MaterialTheme.colorScheme.errorContainer
        DecayState.REST_DAY_SHIELD -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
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
        DecayState.REST_DAY_SHIELD -> "Şarj Kalkanı"
        DecayState.TWO_MIN_SHIELD -> "2 Dk Kalkanı"
        DecayState.GRACE_DAY_1 -> "1. Gün Kalkanı"
        DecayState.DECAYING -> "Aşınma (${evolution.consecutiveMissedDays}g)"
        DecayState.ACTIVE_MOMENTUM -> if (evolution.todayCapReached) {
            "Tavan Tamam ✓"
        } else {
            "+${evolution.todayEarnedPower}/${evolution.todayDailyCap}"
        }
    }

    Card(
        onClick = onOpenRoadmap,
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
                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (cardStyle == CardDesignStyle.SOFT_ELEVATED) 2.dp else 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Ust Satir: Kimlik Evresi Rozeti + Canli Guc + Asinma/Kalkan Durumu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = stageIcon(currentStage),
                            contentDescription = "Evre ${currentStage.romanNumeral}",
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = statusBadgeBg,
                    border = BorderStroke(1.dp, statusBadgeFg.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = statusBadgeIcon,
                            contentDescription = null,
                            tint = statusBadgeFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = statusBadgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusBadgeFg
                        )
                    }
                }
            }

            // 2. Evre Ilerleme Cubugu (+ Eger zirveden dusulduyse Toparlanma Ivmesi notu)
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
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                )
            }

            // 3. 4 Sutunlu Karakter Dengesi (Beden • Zihin • Cerceve • Istikrar)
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

            // 4. Yuksek Getirili Odul + 7 Gun Kalicilik Kilidi Seridi
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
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
                                text = "• Yüksek Getirili Ödül",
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
                        contentDescription = "Kimlik evrimi ve denge panelini aç",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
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
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
        Text(
            text = "%${pillar.percent}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
