package com.example.ui.today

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.IdentityEvolutionSnapshot
import com.example.domain.model.NextStageForecast
import com.example.ui.components.IdentityStageBadgeChip
import com.example.ui.components.identityStageSurface
import com.example.ui.components.rememberAnimatedStageVisualSpec
import com.example.ui.components.rememberAnimationsAllowed

/**
 * Asama 5 & 6: "Bir sonraki evre" karti.
 * - Gunluk % halkasi artik yalnizca NowHabitCard'da yer alir (cift % halkasi kaldirildi).
 * - "Sonraki: [Evre] · tahmini [N] gun" + ince ilerleme cubugu korunur.
 * - Kart duzeni, boyutlari, metin sayisi ve dugmeleri Evre I-VII boyunca ayni kalir;
 *   yalnizca mevcut evreye (currentStage) gore renk yogunlugu, isik, derinlik ve hareket artar.
 */
@Composable
fun NextStageHeroCard(
    evolution: IdentityEvolutionSnapshot,
    forecast: NextStageForecast,
    showFullDayBadge: Boolean,
    onOpenRoadmap: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val currentStage = evolution.currentStage
    val nextStage = evolution.nextStage
    val animationsAllowed = rememberAnimationsAllowed()
    val stageSpec = rememberAnimatedStageVisualSpec(
        stageLevel = currentStage.level,
        animationsAllowed = animationsAllowed
    )

    val combinedProgress = if (nextStage != null) {
        val accP = (evolution.accumulationDays / nextStage.minAccumulationDays.coerceAtLeast(1).toDouble())
            .toFloat()
            .coerceIn(0f, 1f)
        val consP = (evolution.consistencyPercent / nextStage.minConsistencyPercent.coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)
        ((accP + consP) / 2f).coerceIn(0f, 1f)
    } else {
        1f
    }

    val nextStageSummaryLine = if (nextStage != null) {
        val days = forecast.estimatedDaysRemaining
        if (days != null && days > 0) {
            "Sonraki: ${nextStage.title} · tahmini $days gün"
        } else {
            "Sonraki: ${nextStage.title} · ${forecast.etaHeadline}"
        }
    } else {
        "${currentStage.title} · Zirve evre"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .identityStageSurface(
                spec = stageSpec,
                cornerRadius = 22.dp,
                animationsAllowed = animationsAllowed
            )
            .clickable(onClick = onOpenRoadmap)
            .testTag("next_stage_hero_card")
    ) {
        if (compact) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IdentityStageBadgeChip(
                        romanNumeral = currentStage.romanNumeral,
                        stageTitle = currentStage.title,
                        stageLevel = currentStage.level
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Seviye panelini aç",
                        tint = stageSpec.secondaryContent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = nextStageSummaryLine,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = stageSpec.primaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("next_stage_eta_text")
                )
                LinearProgressIndicator(
                    progress = { combinedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Ust satir: Evre rozeti + Tam gun rozeti + yon oku (gunluk % halkasi artik NowHabitCard'da)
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
                    IdentityStageBadgeChip(
                        romanNumeral = currentStage.romanNumeral,
                        stageTitle = currentStage.title,
                        stageLevel = currentStage.level
                    )
                    if (showFullDayBadge) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("today_full_day_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Tam gün",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Tam gün",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Seviye panelini aç",
                    tint = stageSpec.secondaryContent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = nextStageSummaryLine,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = stageSpec.primaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("next_stage_eta_text")
                )
                LinearProgressIndicator(
                    progress = { combinedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )
            }

            // Iki ilerleme cubugu: Birikim x/y, Tutarlilik %x/%y
            if (nextStage != null) {
                val accMet = evolution.accumulationDays >= nextStage.minAccumulationDays
                val consMet = evolution.consistencyPercent >= nextStage.minConsistencyPercent
                val accProgress = (evolution.accumulationDays / nextStage.minAccumulationDays.coerceAtLeast(1).toDouble())
                    .toFloat()
                    .coerceIn(0f, 1f)
                val consProgress = (evolution.consistencyPercent / nextStage.minConsistencyPercent.coerceAtLeast(1).toFloat())
                    .coerceIn(0f, 1f)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CriterionProgressRow(
                        label = "Birikim",
                        valueText = "${evolution.accumulationDaysRounded}/${nextStage.minAccumulationDays} gün",
                        progress = accProgress,
                        isMet = accMet,
                        labelColor = stageSpec.secondaryContent,
                        valueColor = stageSpec.primaryContent
                    )
                    CriterionProgressRow(
                        label = "Tutarlılık",
                        valueText = "%${evolution.consistencyPercent}/%${nextStage.minConsistencyPercent}",
                        progress = consProgress,
                        isMet = consMet,
                        labelColor = stageSpec.secondaryContent,
                        valueColor = stageSpec.primaryContent
                    )
                }
            }

            // Tek somut oneri (varsa)
            forecast.actionableSuggestionText?.let { suggestion ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("next_stage_suggestion_text")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CriterionProgressRow(
    label: String,
    valueText: String,
    progress: Float,
    isMet: Boolean,
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = labelColor
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isMet) "$valueText ✓" else valueText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isMet) MaterialTheme.colorScheme.primary else valueColor
                )
                if (isMet) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Karşılandı",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (isMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round
        )
    }
}
