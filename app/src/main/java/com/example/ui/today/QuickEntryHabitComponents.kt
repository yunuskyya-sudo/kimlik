package com.example.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.ChainCellState
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitIconBadge

/**
 * HIZLI GIRIS LISTESI (Direkt Evet/Hayir butonlari veya Sayisal Deger Girisi):
 * Kullanici listeden cikmadan tek dokunusla Evet/Hayir isaretleyebilir veya
 * sayisal aliskanliklara (- / + veya rakam tiklayarak) direkt deger girebilir.
 * Satirin sol/baslik kismina dokunmak Aliskanlik Detay ekranini acar.
 */
@Composable
fun QuickEntryHabitRow(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    isHighlighted: Boolean,
    onOpenDetail: () -> Unit,
    onMarkYes: () -> Unit,
    onMarkNo: () -> Unit,
    onStepNumeric: (Double) -> Unit,
    onOpenNumericDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBad = item.habit.type == HabitType.BAD
    val isNumeric = item.habit.targetValue != null
    val isYesToday = item.todayStatus == HabitLogStatus.FULL ||
        item.todayStatus == HabitLogStatus.AVOIDED ||
        item.todayStatus == HabitLogStatus.TWO_MINUTE
    val isNoToday = item.todayStatus == HabitLogStatus.SKIPPED

    val containerColor = when (cardStyle) {
        CardDesignStyle.SOFT_ELEVATED -> if (isYesToday) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerLowest
        CardDesignStyle.CRISP_OUTLINED -> MaterialTheme.colorScheme.surface
        CardDesignStyle.TONAL_LAYERED -> if (isYesToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f) else MaterialTheme.colorScheme.surfaceContainer
    }
    val border = when {
        isHighlighted -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        cardStyle == CardDesignStyle.CRISP_OUTLINED -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
        cardStyle == CardDesignStyle.SOFT_ELEVATED -> BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        else -> null
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_entry_habit_${item.habit.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = border,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (cardStyle == CardDesignStyle.SOFT_ELEVATED) 1.5.dp else 0.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HabitIconBadge(
                iconKey = item.habit.iconKey,
                habitTitle = item.habit.title,
                habitType = item.habit.type,
                isCompleted = isYesToday,
                size = 38.dp,
                iconSize = 20.dp,
                modifier = Modifier.clickable(onClick = onOpenDetail)
            )

            // Sol bolge: Detaya gitmek icin tiklanabilir baslik + 7 gunluk iz + not isareti
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenDetail),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.habit.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Detayı aç",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 7 gunluk mini noktalar
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        item.chainCells.takeLast(7).forEach { cell ->
                            val dotColor = when (cell.state) {
                                ChainCellState.COMPLETED_FULL -> MaterialTheme.colorScheme.primary
                                ChainCellState.COMPLETED_TWO_MIN -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                                ChainCellState.AVOIDED -> MaterialTheme.colorScheme.secondary
                                ChainCellState.RECOVERY_PROTECTED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                                ChainCellState.EMPTY -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }

                    val targetMeta = if (isNumeric && item.habit.targetValue != null) {
                        val t = LocalDayHelper.formatDecimalCompact(item.habit.targetValue)
                        "${if (isBad) "≤" else "≥"}$t ${item.habit.targetUnit}".trim()
                    } else {
                        if (isBad) "${item.totalAvoidanceDays}g" else "${item.activeStreakDays}g seri"
                    }
                    Text(
                        text = targetMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (item.todayNote.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "Bugün not var",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Sag bolge: Sayisal deger girisi VEYA direkt Evet/Hayir butonlari
            if (isNumeric) {
                InlineNumericStepper(
                    item = item,
                    onStepNumeric = onStepNumeric,
                    onOpenNumericDialog = onOpenNumericDialog
                )
            } else {
                DirectYesNoButtons(
                    habitId = item.habit.id,
                    isBad = isBad,
                    isYes = isYesToday,
                    isNo = isNoToday,
                    onYes = onMarkYes,
                    onNo = onMarkNo
                )
            }
        }
    }
}

@Composable
fun DirectYesNoButtons(
    habitId: Long,
    isBad: Boolean,
    isYes: Boolean,
    isNo: Boolean,
    onYes: () -> Unit,
    onNo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // EVET (✓)
        val yesBg = when {
            isYes && isBad -> MaterialTheme.colorScheme.secondary
            isYes -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val yesFg = when {
            isYes && isBad -> MaterialTheme.colorScheme.onSecondary
            isYes -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(yesBg)
                .clickable(onClick = onYes)
                .testTag("quick_yes_$habitId"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Evet",
                tint = yesFg,
                modifier = Modifier.size(21.dp)
            )
        }

        // HAYIR (✕)
        val noBg = if (isNo) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh
        val noFg = if (isNo) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(noBg)
                .clickable(onClick = onNo)
                .testTag("quick_no_$habitId"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Hayır",
                tint = noFg,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun InlineNumericStepper(
    item: HabitDashboardItem,
    onStepNumeric: (Double) -> Unit,
    onOpenNumericDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentVal = item.todayMeasuredValue ?: 0.0
    val step = if (item.habit.targetUnit.contains("dakika", ignoreCase = true)) 5.0 else 1.0
    val hasValue = item.todayMeasuredValue != null
    val isBad = item.habit.type == HabitType.BAD
    val target = item.habit.targetValue
    val meetsTarget = hasValue && when {
        target == null -> currentVal > 0.0
        isBad -> currentVal <= target
        else -> currentVal >= target
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (meetsTarget) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        val next = (currentVal - step).coerceAtLeast(0.0)
                        onStepNumeric(next)
                    }
                    .testTag("quick_num_minus_${item.habit.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Değeri azalt",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onOpenNumericDialog)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("quick_num_value_${item.habit.id}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (hasValue) LocalDayHelper.formatDecimalCompact(currentVal) else "Gir",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (meetsTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                if (item.habit.targetUnit.isNotBlank()) {
                    Text(
                        text = item.habit.targetUnit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        val next = currentVal + step
                        onStepNumeric(next)
                    }
                    .testTag("quick_num_plus_${item.habit.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Değeri artır",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickNumericInputDialog(
    item: HabitDashboardItem,
    onDismiss: () -> Unit,
    onConfirm: (value: Double, note: String) -> Unit
) {
    val unit = item.habit.targetUnit.ifBlank { "adet" }
    val target = item.habit.targetValue
    var valueText by remember(item.habit.id) {
        mutableStateOf(
            item.todayMeasuredValue?.let { LocalDayHelper.formatDecimalCompact(it) }.orEmpty()
        )
    }
    var noteText by remember(item.habit.id) { mutableStateOf(item.todayNote) }

    val quickPresets = remember(target, unit) {
        when {
            unit.contains("dakika", ignoreCase = true) -> listOf(10.0, 20.0, 30.0, 45.0, 60.0)
            target != null && target <= 3.0 -> listOf(0.0, 1.0, 2.0, 3.0)
            target != null && target >= 10.0 -> listOf(5.0, 10.0, 12.0, 15.0, 20.0)
            else -> listOf(1.0, 2.0, 5.0, 10.0)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.habit.title, style = MaterialTheme.typography.titleLarge)
                if (target != null) {
                    val sign = if (item.habit.type == HabitType.BAD) "≤" else "≥"
                    Text(
                        text = "Günlük hedef: $sign ${LocalDayHelper.formatDecimalCompact(target)} $unit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text("Bugünkü değer ($unit)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_numeric_value_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPresets.forEach { preset ->
                        val label = "${LocalDayHelper.formatDecimalCompact(preset)} $unit"
                        FilterChip(
                            selected = valueText.replace(",", ".").toDoubleOrNull() == preset,
                            onClick = { valueText = LocalDayHelper.formatDecimalCompact(preset) },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Günlük not (isteğe bağlı)") },
                    placeholder = { Text("Bugün nasıl geçti?") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_numeric_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = valueText.replace(",", ".").toDoubleOrNull()
                    if (parsed != null) {
                        onConfirm(parsed, noteText)
                    }
                },
                enabled = valueText.replace(",", ".").toDoubleOrNull() != null,
                modifier = Modifier.testTag("dialog_numeric_save_btn")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
