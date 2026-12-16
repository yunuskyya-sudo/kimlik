package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HabitLogStatus
import com.example.domain.model.ChainCellState
import com.example.domain.model.ChainDayCell
import com.example.domain.model.LocalDayHelper

/**
 * Profesyonel 28 gunluk zincir gorunumu:
 * Sol tarafta gecmis 27 gunun sade matrisi, sag tarafta digerlerinden belirgin bicimde
 * daha buyuk ve cerceveli "BUGUN" odak kutusu yer alir.
 */
@Composable
fun HabitChainCalendar(
    cells: List<ChainDayCell>,
    modifier: Modifier = Modifier,
    showLegend: Boolean = false,
    todayStatus: HabitLogStatus? = null,
    todayMeasuredValue: Double? = null,
    targetUnit: String = "",
    isBad: Boolean = false,
    onTodayBoxClick: (() -> Unit)? = null
) {
    val fullColor = MaterialTheme.colorScheme.primary
    val twoMinColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
    val avoidedColor = MaterialTheme.colorScheme.secondary
    val skippedColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    val recoveryColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val completedCount = cells.count {
        it.state == ChainCellState.COMPLETED_FULL ||
            it.state == ChainCellState.COMPLETED_TWO_MIN ||
            it.state == ChainCellState.AVOIDED
    }

    val last28 = cells.takeLast(28)
    val pastCells = last28.filter { !it.isToday }.takeLast(27)
    val todayCell = last28.lastOrNull { it.isToday }

    // Effective status falls back to todayCell.state when todayStatus isn't explicitly passed
    val resolvedStatus = todayStatus ?: when (todayCell?.state) {
        ChainCellState.COMPLETED_FULL -> HabitLogStatus.FULL
        ChainCellState.COMPLETED_TWO_MIN -> HabitLogStatus.TWO_MINUTE
        ChainCellState.AVOIDED -> HabitLogStatus.AVOIDED
        ChainCellState.SKIPPED -> HabitLogStatus.SKIPPED
        else -> null
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sol: Gecmis 27 gunluk kompakt matris (9 sutun x 3 satir)
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .semantics {
                        contentDescription = "Son 28 günde $completedCount gün tamamlandı"
                    }
            ) {
                if (pastCells.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas
                val columns = 9
                val rows = 3
                val gapPx = 5.dp.toPx()
                val cellWidth = (size.width - gapPx * (columns - 1)) / columns
                val cellHeight = (size.height - gapPx * (rows - 1)) / rows
                val cellSide = minOf(cellWidth, cellHeight).coerceAtLeast(0f)
                if (cellSide <= 0f) return@Canvas
                val totalGridHeight = rows * cellSide + (rows - 1) * gapPx
                val startY = ((size.height - totalGridHeight) / 2f).coerceAtLeast(0f)
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                pastCells.forEachIndexed { index, cell ->
                    val col = index % columns
                    val row = index / columns
                    val left = col * (cellSide + gapPx)
                    val top = startY + row * (cellSide + gapPx)

                    val fill = when (cell.state) {
                        ChainCellState.COMPLETED_FULL -> fullColor
                        ChainCellState.COMPLETED_TWO_MIN -> twoMinColor
                        ChainCellState.AVOIDED -> avoidedColor
                        ChainCellState.SKIPPED -> skippedColor
                        ChainCellState.RECOVERY_PROTECTED -> recoveryColor
                        ChainCellState.EMPTY -> emptyColor
                    }

                    drawRoundRect(
                        color = fill,
                        topLeft = Offset(left, top),
                        size = Size(cellSide, cellSide),
                        cornerRadius = corner
                    )
                }
            }

            // Sag: Diger gunlerden belirgin bicimde daha buyuk, profesyonel "BUGUN" kutusu
            ProminentTodayFocusBox(
                todayStatus = resolvedStatus,
                todayMeasuredValue = todayMeasuredValue,
                targetUnit = targetUnit,
                isBad = isBad,
                onClick = onTodayBoxClick
            )
        }

        if (showLegend) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Geçmiş 27 gün + Bugün",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$completedCount / 28 gün aktif",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ProminentTodayFocusBox(
    todayStatus: HabitLogStatus?,
    todayMeasuredValue: Double?,
    targetUnit: String,
    isBad: Boolean,
    onClick: (() -> Unit)?
) {
    val isYes = todayStatus == HabitLogStatus.FULL ||
        todayStatus == HabitLogStatus.AVOIDED ||
        todayStatus == HabitLogStatus.TWO_MINUTE
    val isNo = todayStatus == HabitLogStatus.SKIPPED

    val bgColor = when {
        isYes && isBad -> MaterialTheme.colorScheme.secondary
        isYes -> MaterialTheme.colorScheme.primary
        isNo -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fgColor = when {
        isYes && isBad -> MaterialTheme.colorScheme.onSecondary
        isYes -> MaterialTheme.colorScheme.onPrimary
        isNo -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when {
        isYes && isBad -> MaterialTheme.colorScheme.secondary
        isYes -> MaterialTheme.colorScheme.primary
        isNo -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.8.dp, borderColor),
        shadowElevation = if (isYes || isNo) 2.dp else 0.dp,
        modifier = Modifier
            .width(76.dp)
            .height(60.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "BUGÜN",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = fgColor.copy(alpha = if (isYes || isNo) 0.85f else 0.7f),
                maxLines = 1
            )

            when {
                todayMeasuredValue != null -> {
                    Text(
                        text = LocalDayHelper.formatDecimalCompact(todayMeasuredValue),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = fgColor,
                        maxLines = 1
                    )
                    Text(
                        text = targetUnit.ifBlank { if (isYes) "Kaydedildi" else "Girildi" },
                        fontSize = 9.sp,
                        color = fgColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                isYes -> {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Bugün yapıldı",
                        tint = fgColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = when {
                            todayStatus == HabitLogStatus.TWO_MINUTE -> "2 dk"
                            isBad -> "Korundu"
                            else -> "Evet"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = fgColor,
                        maxLines = 1
                    )
                }

                isNo -> {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Bugün yapılmadı",
                        tint = fgColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Hayır",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = fgColor,
                        maxLines = 1
                    )
                }

                else -> {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Bekliyor",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
