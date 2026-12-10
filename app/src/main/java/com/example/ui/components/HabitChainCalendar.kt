package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChainCellState
import com.example.domain.model.ChainDayCell

/**
 * GitHub katki grafigi tarzinda son 28 gunluk Gorsel Zincir Takvimi (Compose Canvas).
 * Tamamlanan, 2 dk versiyon, kacinma ve Toparlanma Kalkani gunlerini sakin tonlarla gosterir.
 */
@Composable
fun HabitChainCalendar(
    cells: List<ChainDayCell>,
    modifier: Modifier = Modifier,
    showLegend: Boolean = false
) {
    val fullColor = MaterialTheme.colorScheme.primary
    val twoMinColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
    val avoidedColor = MaterialTheme.colorScheme.secondary
    val recoveryColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val todayRingColor = MaterialTheme.colorScheme.onSurface

    val completedCount = cells.count {
        it.state == ChainCellState.COMPLETED_FULL ||
            it.state == ChainCellState.COMPLETED_TWO_MIN ||
            it.state == ChainCellState.AVOIDED
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .semantics {
                    contentDescription = "Son 28 günde $completedCount gün tamamlandı"
                }
        ) {
            if (cells.isEmpty()) return@Canvas
            val columns = 14
            val rows = 2
            val gapPx = 4.dp.toPx()
            val cellWidth = (size.width - gapPx * (columns - 1)) / columns
            val cellHeight = (size.height - gapPx * (rows - 1)) / rows
            val cellSide = minOf(cellWidth, cellHeight)
            val totalGridWidth = columns * cellSide + (columns - 1) * gapPx
            val startX = (size.width - totalGridWidth) / 2f
            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            cells.takeLast(28).forEachIndexed { index, cell ->
                val col = index % columns
                val row = index / columns
                val left = startX + col * (cellSide + gapPx)
                val top = row * (cellSide + gapPx)

                val fill = when (cell.state) {
                    ChainCellState.COMPLETED_FULL -> fullColor
                    ChainCellState.COMPLETED_TWO_MIN -> twoMinColor
                    ChainCellState.AVOIDED -> avoidedColor
                    ChainCellState.RECOVERY_PROTECTED -> recoveryColor
                    ChainCellState.EMPTY -> emptyColor
                }

                drawRoundRect(
                    color = fill,
                    topLeft = Offset(left, top),
                    size = Size(cellSide, cellSide),
                    cornerRadius = corner
                )

                if (cell.isToday) {
                    drawRoundRect(
                        color = todayRingColor,
                        topLeft = Offset(left + 1.dp.toPx(), top + 1.dp.toPx()),
                        size = Size(cellSide - 2.dp.toPx(), cellSide - 2.dp.toPx()),
                        cornerRadius = corner,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }

        if (showLegend) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Son 28 gün",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$completedCount / 28 gün aktif",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
