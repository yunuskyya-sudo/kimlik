package com.example.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.domain.model.LocalDayHelper
import kotlin.math.roundToInt

/**
 * Aliskanlik detay ekraninda gecmis gunleri takvim uzerinden secip
 * yaptim / 2 dk / yapmadim / sayisal deger olarak guncellemeyi saglayan kart.
 */
@Composable
fun InteractiveMonthlyHistoryCard(
    habit: HabitEntity,
    logsByDay: Map<Long, HabitLogEntity>,
    isNumeric: Boolean,
    onSelectDay: (epochDay: Long) -> Unit,
    modifier: Modifier = Modifier,
    todayEpochDay: Long = LocalDayHelper.todayEpochDay()
) {
    val (todayYear, todayMonth) = remember(todayEpochDay) {
        LocalDayHelper.yearMonthFromEpochDay(todayEpochDay)
    }
    var displayYear by remember(todayYear) { mutableIntStateOf(todayYear) }
    var displayMonth by remember(todayMonth) { mutableIntStateOf(todayMonth) }

    val canGoForward = displayYear < todayYear || (displayYear == todayYear && displayMonth < todayMonth)
    val daysInMonth = remember(displayYear, displayMonth) {
        LocalDayHelper.daysInMonth(displayYear, displayMonth)
    }
    val firstDayEpoch = remember(displayYear, displayMonth) {
        LocalDayHelper.epochDayOf(displayYear, displayMonth, 1)
    }
    val leadingBlanks = remember(firstDayEpoch) {
        LocalDayHelper.dayOfWeekIndexFromEpochDay(firstDayEpoch)
    }
    val isBad = habit.type == HabitType.BAD

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_detail_past_calendar_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Baslik
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Geçmiş Günleri Düzenle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Unuttuğun bir güne dokunarak durum veya değer gir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Hizli son gun kisayollari (Dun, 2 Gun Once, 3 Gun Once)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    1L to "Dün",
                    2L to "2 Gün Önce",
                    3L to "3 Gün Önce"
                ).forEach { (offset, label) ->
                    val targetDay = todayEpochDay - offset
                    val existing = logsByDay[targetDay]
                    val dotColor = resolveDayDotColor(existing)
                    Surface(
                        onClick = { onSelectDay(targetDay) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("past_shortcut_day_$offset")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Ay degistirici
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (displayMonth == 0) {
                            displayYear -= 1
                            displayMonth = 11
                        } else {
                            displayMonth -= 1
                        }
                    },
                    modifier = Modifier.testTag("past_calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Önceki ay"
                    )
                }

                Text(
                    text = LocalDayHelper.formatMonthYearTurkish(displayYear, displayMonth),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("past_calendar_month_label")
                )

                IconButton(
                    onClick = {
                        if (canGoForward) {
                            if (displayMonth == 11) {
                                displayYear += 1
                                displayMonth = 0
                            } else {
                                displayMonth += 1
                            }
                        }
                    },
                    enabled = canGoForward,
                    modifier = Modifier.testTag("past_calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Sonraki ay"
                    )
                }
            }

            // Hafta gun basliklari (Pzt..Paz)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz").forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Ay takvimi izgarasi
            val totalCells = leadingBlanks + daysInMonth
            val rows = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (rowIdx in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (colIdx in 0 until 7) {
                            val cellIndex = rowIdx * 7 + colIdx
                            val dayOfMonth = cellIndex - leadingBlanks + 1
                            if (dayOfMonth !in 1..daysInMonth) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                )
                            } else {
                                val epochDay = firstDayEpoch + (dayOfMonth - 1L)
                                val isFuture = epochDay > todayEpochDay
                                val isToday = epochDay == todayEpochDay
                                val log = logsByDay[epochDay]
                                CalendarDayCellTile(
                                    dayOfMonth = dayOfMonth,
                                    log = log,
                                    isBadHabit = isBad,
                                    isNumeric = isNumeric,
                                    isToday = isToday,
                                    isFuture = isFuture,
                                    onClick = { onSelectDay(epochDay) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("history_day_cell_$epochDay")
                                )
                            }
                        }
                    }
                }
            }

            // Aciklama seridi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HistoryLegendItem(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    label = if (isBad) "Korundu" else "Yaptım"
                )
                if (!isBad) {
                    HistoryLegendItem(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        label = "2 dk"
                    )
                }
                HistoryLegendItem(
                    color = MaterialTheme.colorScheme.errorContainer,
                    label = if (isBad) "Bozuldu" else "Yapılmadı"
                )
                HistoryLegendItem(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    label = "Boş"
                )
            }
        }
    }
}

@Composable
private fun CalendarDayCellTile(
    dayOfMonth: Int,
    log: HabitLogEntity?,
    isBadHabit: Boolean,
    isNumeric: Boolean,
    isToday: Boolean,
    isFuture: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isFuture -> Color.Transparent
        log == null -> MaterialTheme.colorScheme.surfaceContainerLow
        log.status == HabitLogStatus.FULL || log.status == HabitLogStatus.AVOIDED ->
            MaterialTheme.colorScheme.primaryContainer
        log.status == HabitLogStatus.TWO_MINUTE ->
            MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
    }

    val fgColor = when {
        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
        log == null -> MaterialTheme.colorScheme.onSurface
        log.status == HabitLogStatus.FULL || log.status == HabitLogStatus.AVOIDED ->
            MaterialTheme.colorScheme.onPrimaryContainer
        log.status == HabitLogStatus.TWO_MINUTE ->
            MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onErrorContainer
    }

    val borderStroke = when {
        isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        isFuture -> null
        log == null -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        else -> null
    }

    val subLabel = when {
        isFuture -> ""
        log?.measuredValue != null -> LocalDayHelper.formatDecimalCompact(log.measuredValue)
        log?.status == HabitLogStatus.FULL -> "✓"
        log?.status == HabitLogStatus.AVOIDED -> "✓"
        log?.status == HabitLogStatus.TWO_MINUTE -> "2d"
        log?.status == HabitLogStatus.SKIPPED -> "×"
        else -> "·"
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .then(
                if (borderStroke != null) {
                    Modifier.border(borderStroke, RoundedCornerShape(10.dp))
                } else Modifier
            )
            .then(
                if (!isFuture) Modifier.clickable(onClick = onClick) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isToday || log != null) FontWeight.Bold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1
            )
            if (subLabel.isNotEmpty()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (log == null) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    } else {
                        fgColor.copy(alpha = 0.9f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
private fun resolveDayDotColor(log: HabitLogEntity?): Color = when (log?.status) {
    HabitLogStatus.FULL, HabitLogStatus.AVOIDED -> MaterialTheme.colorScheme.primary
    HabitLogStatus.TWO_MINUTE -> MaterialTheme.colorScheme.secondary
    HabitLogStatus.SKIPPED -> MaterialTheme.colorScheme.error
    null -> MaterialTheme.colorScheme.outlineVariant
}

@Composable
private fun HistoryLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Secilen gecmis gun (veya bugun) icin durum (Yaptim / 2 dk / Yapmadim / Korundu / Bozuldu),
 * sayisal olcum (adet, dk, sayfa vb.), gunluk not kaydetme ve kaydi temizleme alt sayfasi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastDayEditBottomSheet(
    habit: HabitEntity,
    epochDay: Long,
    existingLog: HabitLogEntity?,
    isNumeric: Boolean,
    onDismiss: () -> Unit,
    onSaveStatus: (status: HabitLogStatus, note: String) -> Unit,
    onSaveNumeric: (value: Double, note: String) -> Unit,
    onClearDay: () -> Unit,
    todayEpochDay: Long = LocalDayHelper.todayEpochDay()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isBad = habit.type == HabitType.BAD
    val targetValue = habit.targetValue
    val unit = habit.targetUnit.ifBlank { "" }

    val defaultStatus = existingLog?.status ?: if (isBad) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
    var selectedStatus by remember(epochDay, existingLog) { mutableStateOf(defaultStatus) }
    var valueText by remember(epochDay, existingLog) {
        mutableStateOf(
            existingLog?.measuredValue?.let { LocalDayHelper.formatDecimalCompact(it) } ?: ""
        )
    }
    var noteText by remember(epochDay, existingLog) { mutableStateOf(existingLog?.note.orEmpty()) }
    var validationError by remember(epochDay) { mutableStateOf<String?>(null) }

    val relativeLabel = when (val diff = todayEpochDay - epochDay) {
        0L -> "Bugün"
        1L -> "Dün"
        else -> "$diff gün önce"
    }

    fun submitNumeric() {
        val parsed = valueText.trim().replace(',', '.').toDoubleOrNull()
        if (parsed == null || parsed < 0.0) {
            validationError = "Lütfen 0 veya üzeri geçerli bir sayı gir."
            return
        }
        validationError = null
        onSaveNumeric(parsed, noteText.trim())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("past_day_edit_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Tarih ve aliskanlik basligi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = LocalDayHelper.formatEpochDayFull(epochDay),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = relativeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (isNumeric) {
                val parsedPreview = valueText.trim().replace(',', '.').toDoubleOrNull()
                val step = if (targetValue != null && targetValue < 5.0) 0.5 else 1.0

                // Sayisal girdi + - / + adimlayicilar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            val current = valueText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
                            val next = (current - step).coerceAtLeast(0.0)
                            valueText = LocalDayHelper.formatDecimalCompact(next)
                            validationError = null
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("past_day_numeric_minus")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Değeri azalt")
                    }

                    OutlinedTextField(
                        value = valueText,
                        onValueChange = {
                            valueText = it
                            validationError = null
                        },
                        label = {
                            Text(
                                if (unit.isNotBlank()) "Değer ($unit)" else "Ölçülen değer"
                            )
                        },
                        placeholder = {
                            Text(
                                targetValue?.let {
                                    "Hedef: ${LocalDayHelper.formatDecimalCompact(it)} $unit".trim()
                                } ?: "0"
                            )
                        },
                        singleLine = true,
                        isError = validationError != null,
                        supportingText = validationError?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitNumeric() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("past_day_numeric_input")
                    )

                    FilledTonalIconButton(
                        onClick = {
                            val current = valueText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
                            val next = current + step
                            valueText = LocalDayHelper.formatDecimalCompact(next)
                            validationError = null
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("past_day_numeric_plus")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Değeri artır")
                    }
                }

                // Hizli deger kisayollari
                val presets = remember(targetValue, isBad) {
                    buildList {
                        add(0.0)
                        if (targetValue != null && targetValue > 0.0) {
                            val half = (targetValue / 2.0).roundToInt().toDouble().takeIf { it > 0.0 && it < targetValue }
                            if (half != null) add(half)
                            add(targetValue)
                            if (isBad) {
                                add(targetValue + 5.0)
                            }
                        }
                    }.distinct()
                }
                if (presets.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            val label = "${LocalDayHelper.formatDecimalCompact(preset)} $unit".trim()
                            FilterChip(
                                selected = parsedPreview != null && parsedPreview == preset,
                                onClick = {
                                    valueText = LocalDayHelper.formatDecimalCompact(preset)
                                    validationError = null
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("past_day_preset_${preset.toInt()}")
                            )
                        }
                    }
                }

                // Canli puanlama onizlemesi
                if (parsedPreview != null) {
                    val previewText = when {
                        isBad && targetValue != null && parsedPreview < targetValue ->
                            "Limit altı • Korundu (+10 puan, +1 Kimlik Oyu)"
                        isBad && targetValue != null && parsedPreview == targetValue ->
                            "Tam limitte • Korundu (+6 puan, +1 Kimlik Oyu)"
                        isBad && targetValue != null ->
                            "Limit üstü (her 5 aşım -2, azalma varsa +3 İlerleme bonusu)"
                        targetValue != null && parsedPreview >= targetValue ->
                            "Hedefe ulaşıldı • Yaptım (+10 puan, +1 Kimlik Oyu)"
                        parsedPreview > 0.0 ->
                            "Hedef altı / 2 dk adım (+6 puan, +1 Kimlik Oyu)"
                        else ->
                            "0 değer • Yapılmadı olarak işlenecek"
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            } else {
                // Evet / 2 dk / Hayir veya Korudum / Bozuldu secenekleri
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isBad) {
                        PastDayStatusChoiceRow(
                            title = "Korudum",
                            subtitle = "Kural korundu (+10 puan, +1 Kimlik Oyu)",
                            icon = Icons.Rounded.Shield,
                            selected = selectedStatus == HabitLogStatus.AVOIDED,
                            isDestructive = false,
                            onClick = { selectedStatus = HabitLogStatus.AVOIDED },
                            modifier = Modifier.testTag("past_day_status_avoided")
                        )
                        PastDayStatusChoiceRow(
                            title = "Bozuldu",
                            subtitle = "İlk kayma -5 • Üst üste -10",
                            icon = Icons.Rounded.Close,
                            selected = selectedStatus == HabitLogStatus.SKIPPED,
                            isDestructive = true,
                            onClick = { selectedStatus = HabitLogStatus.SKIPPED },
                            modifier = Modifier.testTag("past_day_status_skipped")
                        )
                    } else {
                        PastDayStatusChoiceRow(
                            title = "Yaptım",
                            subtitle = "Tam hedef tamamlandı (+10 puan, +1 Kimlik Oyu)",
                            icon = Icons.Rounded.Check,
                            selected = selectedStatus == HabitLogStatus.FULL,
                            isDestructive = false,
                            onClick = { selectedStatus = HabitLogStatus.FULL },
                            modifier = Modifier.testTag("past_day_status_full")
                        )
                        PastDayStatusChoiceRow(
                            title = "2 dk Adım",
                            subtitle = habit.twoMinuteVersion.ifBlank { "Kısa versiyon yapıldı (+6 puan, +1 Kimlik Oyu)" },
                            icon = Icons.Rounded.Bolt,
                            selected = selectedStatus == HabitLogStatus.TWO_MINUTE,
                            isDestructive = false,
                            onClick = { selectedStatus = HabitLogStatus.TWO_MINUTE },
                            modifier = Modifier.testTag("past_day_status_two_min")
                        )
                        PastDayStatusChoiceRow(
                            title = "Yapmadım",
                            subtitle = "İlk kaçırma 0 • Üst üste 2. gün -5",
                            icon = Icons.Rounded.Close,
                            selected = selectedStatus == HabitLogStatus.SKIPPED,
                            isDestructive = true,
                            onClick = { selectedStatus = HabitLogStatus.SKIPPED },
                            modifier = Modifier.testTag("past_day_status_skipped")
                        )
                    }
                }
            }

            // Opsiyonel gunluk not
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Günlük not (isteğe bağlı)") },
                placeholder = { Text("O günle ilgili kısa bir not bırakabilirsin...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("past_day_note_input")
            )

            // Kaydet & Kaydi Temizle butonlari
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (existingLog != null) {
                    OutlinedButton(
                        onClick = onClearDay,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("past_day_clear_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Temizle")
                    }
                }

                Button(
                    onClick = {
                        if (isNumeric) {
                            submitNumeric()
                        } else {
                            onSaveStatus(selectedStatus, noteText.trim())
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("past_day_save_btn")
                ) {
                    Text("Kaydet ve Yeniden Hesapla")
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PastDayStatusChoiceRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    isDestructive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        selected && isDestructive -> MaterialTheme.colorScheme.errorContainer
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = when {
        selected && isDestructive -> MaterialTheme.colorScheme.onErrorContainer
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when {
        selected && isDestructive -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = contentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
