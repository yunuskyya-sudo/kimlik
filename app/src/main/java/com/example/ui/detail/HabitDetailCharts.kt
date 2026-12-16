package com.example.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChainCellState
import com.example.domain.model.ChainDayCell
import com.example.domain.model.LocalDayHelper
import com.example.domain.model.NumericLogPoint
import com.example.domain.model.ScorePoint
import com.example.domain.model.WeekdayStat
import com.example.domain.model.WeeklyBarStat
import kotlin.math.max
import kotlin.math.roundToInt

private enum class ScoreRange(val label: String, val days: Int?) {
    DAYS_30("30 Gün", 30),
    DAYS_90("90 Gün", 90),
    ALL("Tümü", null)
}

@Composable
fun HabitScoreTrendChart(
    scoreHistory: List<ScorePoint>,
    isBadHabit: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedRange by remember { mutableStateOf(ScoreRange.DAYS_90) }
    val visiblePoints = remember(scoreHistory, selectedRange) {
        val limit = selectedRange.days
        if (limit == null || scoreHistory.size <= limit) scoreHistory
        else scoreHistory.takeLast(limit)
    }

    val lineColor = if (isBadHabit) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLowest

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_detail_score_chart"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Alışkanlık Gücü Eğrisi",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tutarlılığın zaman içindeki bileşik etkisi (%0–%100)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScoreRange.entries.forEach { range ->
                    FilterChip(
                        selected = selectedRange == range,
                        onClick = { selectedRange = range },
                        label = { Text(range.label) },
                        modifier = Modifier.testTag("score_range_${range.name.lowercase()}")
                    )
                }
            }

            if (visiblePoints.size < 2) {
                Text(
                    text = "Eğriyi görmek için en az 2 günlük veri gerekiyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .height(156.dp)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("%100", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("%50", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("%0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(156.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val padV = 8.dp.toPx()
                        val usableH = (h - padV * 2f).coerceAtLeast(1f)

                        // Yatay kilavuz cizgileri (0, 50, 100)
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = padV + usableH * (1f - frac)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                            )
                        }

                        val stepX = if (visiblePoints.size > 1) w / (visiblePoints.size - 1) else w
                        val linePath = Path()
                        val fillPath = Path()

                        visiblePoints.forEachIndexed { index, pt ->
                            val x = index * stepX
                            val clamped = (pt.scorePercent / 100f).coerceIn(0f, 1f)
                            val y = padV + usableH * (1f - clamped)
                            if (index == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, padV + usableH)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                        }
                        fillPath.lineTo(w, padV + usableH)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.24f),
                                    lineColor.copy(alpha = 0.02f)
                                ),
                                startY = padV,
                                endY = padV + usableH
                            )
                        )

                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // Son gun vurgulama noktasi
                        val lastPt = visiblePoints.last()
                        val lastY = padV + usableH * (1f - (lastPt.scorePercent / 100f).coerceIn(0f, 1f))
                        drawCircle(
                            color = surfaceBg,
                            radius = 5.5.dp.toPx(),
                            center = Offset(w, lastY)
                        )
                        drawCircle(
                            color = lineColor,
                            radius = 4.dp.toPx(),
                            center = Offset(w, lastY)
                        )
                    }
                }

                // Alt tarih etiketleri
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 36.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val mid = visiblePoints[visiblePoints.size / 2]
                    Text(
                        text = LocalDayHelper.formatEpochDayShort(visiblePoints.first().epochDay),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = LocalDayHelper.formatEpochDayShort(mid.epochDay),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = LocalDayHelper.formatEpochDayShort(visiblePoints.last().epochDay),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun NumericProgressChart(
    points: List<NumericLogPoint>,
    targetValue: Double?,
    unit: String,
    average: Double?,
    bestValue: Double?,
    isBadHabit: Boolean,
    modifier: Modifier = Modifier
) {
    val visible = remember(points) { points.takeLast(21) }
    val goodColor = MaterialTheme.colorScheme.primary
    val overLimitColor = MaterialTheme.colorScheme.error
    val targetLineColor = MaterialTheme.colorScheme.tertiary

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_detail_numeric_chart"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Sayısal Ölçüm Grafiği (Son ${visible.size} Kayıt)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (targetValue != null) {
                    MetricMiniPill(
                        label = "Hedef",
                        value = "${if (isBadHabit) "≤ " else "≥ "}${LocalDayHelper.formatDecimalCompact(targetValue)} $unit",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (average != null) {
                    MetricMiniPill(
                        label = "30g Ort.",
                        value = "${LocalDayHelper.formatDecimalCompact(average)} $unit",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (bestValue != null) {
                    MetricMiniPill(
                        label = if (isBadHabit) "En Düşük" else "En Yüksek",
                        value = "${LocalDayHelper.formatDecimalCompact(bestValue)} $unit",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (visible.isEmpty()) {
                Text(
                    text = "Henüz sayısal ölçüm girilmedi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxVal = max(
                    visible.maxOf { it.value },
                    targetValue ?: 1.0
                ).coerceAtLeast(1.0) * 1.12

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val slotW = w / visible.size
                    val barW = (slotW * 0.62f).coerceAtLeast(4.dp.toPx())

                    // Hedef referans cizgisi
                    if (targetValue != null && targetValue > 0.0) {
                        val targetY = h * (1f - (targetValue / maxVal).toFloat().coerceIn(0f, 1f))
                        drawLine(
                            color = targetLineColor,
                            start = Offset(0f, targetY),
                            end = Offset(w, targetY),
                            strokeWidth = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    }

                    visible.forEachIndexed { idx, pt ->
                        val frac = (pt.value / maxVal).toFloat().coerceIn(0.03f, 1f)
                        val barH = (h * frac).coerceAtLeast(0f)
                        val left = idx * slotW + (slotW - barW) / 2f
                        val top = (h - barH).coerceAtLeast(0f)
                        val color = if (pt.meetsTarget) goodColor else overLimitColor.copy(alpha = 0.78f)
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(left, top),
                            size = Size(barW.coerceAtLeast(0f), barH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = LocalDayHelper.formatEpochDayShort(visible.first().epochDay),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ChartLegendDot(color = goodColor, label = "Hedef içi")
                        ChartLegendDot(color = overLimitColor.copy(alpha = 0.78f), label = if (isBadHabit) "Limit üstü" else "Hedef altı")
                    }
                    Text(
                        text = LocalDayHelper.formatEpochDayShort(visible.last().epochDay),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklyMomentumChart(
    weeks: List<WeeklyBarStat>,
    isBadHabit: Boolean,
    modifier: Modifier = Modifier
) {
    val activeColor = if (isBadHabit) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_detail_weekly_chart"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val targetDays = weeks.firstOrNull()?.targetDays ?: 7
            Text(
                text = "Son 12 Hafta İvmesi",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Haftalık hedef: $targetDays gün • Her sütun o haftaki tamamlanan gün sayısı",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                if (weeks.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas
                val w = size.width
                val h = size.height
                val slotW = w / weeks.size
                val barW = (slotW * 0.56f).coerceAtLeast(6.dp.toPx())
                val maxDays = 7f

                weeks.forEachIndexed { idx, wk ->
                    val left = idx * slotW + (slotW - barW) / 2f
                    // Arka plan 7 gunluk kanal
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barW.coerceAtLeast(0f), h.coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                    val filledH = (h * (wk.completedDays / maxDays).coerceIn(0f, 1f)).coerceAtLeast(0f)
                    if (filledH > 0f) {
                        val color = if (wk.completedDays >= wk.targetDays) activeColor else activeColor.copy(alpha = 0.52f)
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(left, (h - filledH).coerceAtLeast(0f)),
                            size = Size(barW.coerceAtLeast(0f), filledH),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                    }
                }
            }

            if (weeks.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(weeks.first().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(weeks[weeks.size / 2].label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Bu hafta (${weeks.last().completedDays}/7)", style = MaterialTheme.typography.labelSmall, color = activeColor, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun WeekdayPerformanceChart(
    stats: List<WeekdayStat>,
    strongest: WeekdayStat?,
    weakest: WeekdayStat?,
    isBadHabit: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isBadHabit) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val mutedAccent = accent.copy(alpha = 0.42f)
    val track = MaterialTheme.colorScheme.surfaceContainerHigh

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_detail_weekday_chart"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Haftanın Günlerine Göre Performans",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                stats.forEach { stat ->
                    val isTop = strongest != null && stat.dayIndex == strongest.dayIndex && stat.successPercent > 0
                    val barFraction = (stat.successPercent / 100f).coerceIn(0.05f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "%${stat.successPercent}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isTop) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isTop) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(84.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(track),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((84 * barFraction).dp.coerceAtLeast(0.dp))
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isTop) accent else mutedAccent)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stat.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (strongest != null && weakest != null && strongest.dayIndex != weakest.dayIndex) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "En güçlü günün ${strongest.shortLabel} (%${strongest.successPercent}), en çok zorlandığın gün ${weakest.shortLabel} (%${weakest.successPercent}). ${weakest.shortLabel} günleri için 2 dakikalık kolay versiyonu hazır tut.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NinetyDayHeatmapCard(
    cells: List<ChainDayCell>,
    modifier: Modifier = Modifier,
    onClickDay: ((Long) -> Unit)? = null
) {
    val columns = remember(cells) { cells.chunked(7) }
    val scrollState = rememberScrollState()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_detail_heatmap"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Son 91 Günlük Isı Haritası",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (onClickDay != null) {
                            "13 haftalık zincir • Düzenlemek için herhangi bir güne dokun"
                        } else {
                            "13 haftalık zincir geçmişi"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (cells.isNotEmpty()) {
                    Text(
                        text = "${LocalDayHelper.formatEpochDayShort(cells.first().epochDay)} – Bugün",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                columns.forEach { weekCol ->
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        weekCol.forEach { cell ->
                            val fillColor = when (cell.state) {
                                ChainCellState.COMPLETED_FULL -> MaterialTheme.colorScheme.primary
                                ChainCellState.COMPLETED_TWO_MIN -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                                ChainCellState.AVOIDED -> MaterialTheme.colorScheme.secondary
                                ChainCellState.SKIPPED -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                ChainCellState.RECOVERY_PROTECTED -> MaterialTheme.colorScheme.tertiaryContainer
                                ChainCellState.EMPTY -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(fillColor)
                                    .then(
                                        if (cell.isToday) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                        } else Modifier
                                    )
                                    .then(
                                        if (onClickDay != null) {
                                            Modifier.clickable { onClickDay(cell.epochDay) }
                                        } else Modifier
                                    )
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendDot(color = MaterialTheme.colorScheme.primary, label = "Tam")
                ChartLegendDot(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f), label = "2 dk / Kısmi")
                ChartLegendDot(color = MaterialTheme.colorScheme.secondary, label = "Kaçınıldı")
                ChartLegendDot(color = MaterialTheme.colorScheme.surfaceContainerHigh, label = "Boş")
            }
        }
    }
}

@Composable
private fun MetricMiniPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(9.dp)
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
