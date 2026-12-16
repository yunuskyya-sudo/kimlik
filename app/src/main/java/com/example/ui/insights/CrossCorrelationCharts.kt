package com.example.ui.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.AwarenessImpactComparison
import com.example.data.repository.CrossMetricAnalyticsData
import com.example.data.repository.EmotionSlipItem
import com.example.data.repository.MoodHabitComparisonBucket
import com.example.data.repository.SleepOrAnchorImpact
import com.example.domain.model.LocalDayHelper

/**
 * Capraz Analizler (Korelasyonlar):
 * Ruh hali, uyku/ritim ve farkindalik kayitlarinin aliskanlik tamamlama orani ve
 * kayma anlari uzerindeki etkisini gorsel grafiklerle karsilastirir.
 */
@Composable
fun CrossMetricCorrelationCard(
    crossMetrics: CrossMetricAnalyticsData,
    modifier: Modifier = Modifier
) {
    val hasAnyChart = crossMetrics.moodBuckets.isNotEmpty() ||
        crossMetrics.awarenessImpact != null ||
        crossMetrics.sleepOrAnchorImpact != null ||
        crossMetrics.emotionBreakdown.isNotEmpty()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cross_metric_analytics_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Çapraz Analizler",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (crossMetrics.analyzedDaysCount > 0) {
                            "Son ${crossMetrics.analyzedDaysCount} gün: Ruh hali, uyku & farkındalık etkisi"
                        } else {
                            "Ruh hali, uyku ve farkındalık vs. alışkanlık grafikleri"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!hasAnyChart) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Birkaç gün alışkanlık ve farkındalık kaydı girdikten sonra; ruh halinin, uykunun ve farkındalık anlarının tamamlama oranını ve kayma riskini nasıl etkilediği burada grafiklerle karşılaştırılır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                // Legend (Tamamlama vs Kayma)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartLegendDot(
                        color = MaterialTheme.colorScheme.primary,
                        label = "Tamamlama %"
                    )
                    ChartLegendDot(
                        color = MaterialTheme.colorScheme.error,
                        label = "Kayma Günü %"
                    )
                }

                // 1. Ruh Hali -> Tamamlama & Kayma Gruplanmis Bar Grafigi
                if (crossMetrics.moodBuckets.isNotEmpty()) {
                    MoodComparisonChartSection(buckets = crossMetrics.moodBuckets)
                }

                // 2. Farkindalik Kaydi Etkisi
                crossMetrics.awarenessImpact?.let { impact ->
                    if (crossMetrics.moodBuckets.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                    AwarenessImpactSection(impact = impact)
                }

                // 3. Uyku / Ritim -> Ertesi Gun Etkisi
                crossMetrics.sleepOrAnchorImpact?.let { sleepImpact ->
                    if (crossMetrics.moodBuckets.isNotEmpty() || crossMetrics.awarenessImpact != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                    SleepOrAnchorImpactSection(impact = sleepImpact)
                }

                // 4. Duygulara Gore Kayma & Tamamlama Grafigi
                if (crossMetrics.emotionBreakdown.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    EmotionBreakdownChartSection(emotions = crossMetrics.emotionBreakdown)
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MoodComparisonChartSection(
    buckets: List<MoodHabitComparisonBucket>
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val slipColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Psychology,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = "Ruh Hali → Alışkanlık & Kayma",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Dikey gruplanmis cift sutun grafigi (Canvas)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(116.dp)
                ) {
                    if (size.width <= 0f || size.height <= 0f) return@Canvas
                    val count = buckets.size.coerceAtLeast(1)
                    val groupWidth = size.width / count
                    val barWidth = (groupWidth * 0.24f).coerceIn(14.dp.toPx(), 28.dp.toPx())
                    val barGap = 6.dp.toPx()
                    val maxBarHeight = (size.height - 8.dp.toPx()).coerceAtLeast(0f)
                    if (maxBarHeight <= 0f) return@Canvas
                    val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                    buckets.forEachIndexed { idx, bucket ->
                        val centerX = groupWidth * idx + groupWidth / 2f
                        val leftBarX = centerX - barWidth - barGap / 2f
                        val rightBarX = centerX + barGap / 2f

                        // Arka plan izleri
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(leftBarX, 4.dp.toPx()),
                            size = Size(barWidth.coerceAtLeast(0f), maxBarHeight),
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(rightBarX, 4.dp.toPx()),
                            size = Size(barWidth.coerceAtLeast(0f), maxBarHeight),
                            cornerRadius = corner
                        )

                        // Tamamlama cubugu
                        val compH = (maxBarHeight * (bucket.completionPercent / 100f))
                            .coerceIn(0f, maxBarHeight)
                            .coerceAtLeast(6.dp.toPx().coerceAtMost(maxBarHeight))
                        drawRoundRect(
                            color = primaryColor,
                            topLeft = Offset(leftBarX, 4.dp.toPx() + (maxBarHeight - compH)),
                            size = Size(barWidth.coerceAtLeast(0f), compH),
                            cornerRadius = corner
                        )

                        // Kayma cubugu
                        val slipH = (maxBarHeight * (bucket.slipRatePercent / 100f))
                            .coerceIn(0f, maxBarHeight)
                            .coerceAtLeast(6.dp.toPx().coerceAtMost(maxBarHeight))
                        drawRoundRect(
                            color = slipColor,
                            topLeft = Offset(rightBarX, 4.dp.toPx() + (maxBarHeight - slipH)),
                            size = Size(barWidth.coerceAtLeast(0f), slipH),
                            cornerRadius = corner
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    buckets.forEach { bucket ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = bucket.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "%${bucket.completionPercent} / %${bucket.slipRatePercent}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${bucket.daysCount} gün",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AwarenessImpactSection(
    impact: AwarenessImpactComparison
) {
    val deltaCompletion = impact.withAwarenessCompletionPct - impact.withoutAwarenessCompletionPct
    val sign = if (deltaCompletion >= 0) "+" else ""

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "Farkındalık Kaydı Etkisi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (deltaCompletion >= 0) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer
                }
            ) {
                Text(
                    text = "$sign%$deltaCompletion",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (deltaCompletion >= 0) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        DualMetricBarRow(
            title = "Farkındalık girilen günler (${impact.withAwarenessDays}g)",
            completionPct = impact.withAwarenessCompletionPct,
            slipPct = impact.withAwarenessSlipPct
        )
        DualMetricBarRow(
            title = "Kayıt girilmeyen günler (${impact.withoutAwarenessDays}g)",
            completionPct = impact.withoutAwarenessCompletionPct,
            slipPct = impact.withoutAwarenessSlipPct
        )
    }
}

@Composable
private fun SleepOrAnchorImpactSection(
    impact: SleepOrAnchorImpact
) {
    val delta = impact.nextDayCompletionWhenDonePct - impact.nextDayCompletionWhenMissedPct
    val sign = if (delta >= 0) "+" else ""

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = if (impact.isSleep) {
                        "Uyku → Ertesi Gün Performansı"
                    } else {
                        "${impact.sourceTitle} → Ertesi Gün Etkisi"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (delta >= 0) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer
                }
            ) {
                Text(
                    text = "$sign%$delta",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (delta >= 0) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        DualMetricBarRow(
            title = "\"${impact.sourceTitle}\" tamamlandığında ertesi gün",
            completionPct = impact.nextDayCompletionWhenDonePct,
            slipPct = impact.nextDaySlipWhenDonePct
        )
        DualMetricBarRow(
            title = "Aksadığında ertesi gün",
            completionPct = impact.nextDayCompletionWhenMissedPct,
            slipPct = impact.nextDaySlipWhenMissedPct
        )
    }
}

@Composable
private fun EmotionBreakdownChartSection(
    emotions: List<EmotionSlipItem>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Duygulara Göre Alışkanlık & Kayma",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        emotions.forEach { item ->
            DualMetricBarRow(
                title = "${item.emotionName} (${item.occurrences}x • ort. ${LocalDayHelper.formatDecimalCompact(item.avgIntensity)}/5)",
                completionPct = item.avgCompletionPercent,
                slipPct = item.slipDayPercent
            )
        }
    }
}

@Composable
private fun DualMetricBarRow(
    title: String,
    completionPct: Int,
    slipPct: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Tam %$completionPct • Kayma %$slipPct",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }

        // Tamamlama cubugu
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((completionPct / 100f).coerceIn(0.02f, 1f))
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }

        // Kayma cubugu
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((slipPct / 100f).coerceIn(0.02f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.85f))
            )
        }
    }
}
