package com.example.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.domain.model.HabitDetailData
import com.example.domain.model.LocalDayHelper
import com.example.data.preferences.CardDesignStyle
import com.example.ui.components.HabitMasteryBadge
import com.example.ui.components.resolveHabitMasteryPalette

// Detay ekrani: guc karti ve bugunun hizli kaydi.

@Composable
internal fun HabitStrengthHeroCard(detail: HabitDetailData) {
    val isBad = detail.habit.type == HabitType.BAD
    val mastery = detail.mastery
    val palette = resolveHabitMasteryPalette(
        tier = mastery.tier,
        isBad = isBad,
        isNoToday = false,
        cardStyle = CardDesignStyle.SOFT_ELEVATED
    )
    val ringColor = if (palette.isDarkSurface) {
        palette.titleColor
    } else if (isBad) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val trackColor = if (palette.isDarkSurface) {
        palette.titleColor.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = palette.containerColor),
        border = BorderStroke(palette.borderWidthDp.dp, palette.borderColor)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Dairesel Aliskanlik Gucu Gostergesi
                Box(
                    modifier = Modifier.size(82.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 8.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * (detail.strengthScorePercent / 100f).coerceIn(0f, 1f),
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "%${detail.strengthScorePercent}",
                            style = MaterialTheme.typography.titleLarge,
                            color = ringColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Güç",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtitleColor
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HabitMasteryBadge(
                            mastery = mastery,
                            badgeBg = palette.badgeBg,
                            badgeFg = palette.badgeFg
                        )
                        Text(
                            text = if (isBad) "Bırakma" else "İyi",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtitleColor
                        )
                    }

                    Text(
                        text = mastery.summaryLine,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.titleColor
                    )

                    Text(
                        text = if (mastery.nextTier != null) {
                            "${mastery.tier.shortHint} • ${mastery.nextTier.title} için ${mastery.daysToNextTier} gün"
                        } else {
                            "Otomatikleşmiş kimlik alışkanlığı!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.subtitleColor
                    )

                    if (detail.habit.targetValue != null) {
                        Text(
                            text = "Hedef: ${if (isBad) "≤ " else ""}${LocalDayHelper.formatDecimalCompact(detail.habit.targetValue)} ${detail.habit.targetUnit}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.subtitleColor
                        )
                    }

                    mastery.primaryCoachingMessage?.let { notice ->
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (mastery.isEroding) {
                                MaterialTheme.colorScheme.error
                            } else {
                                palette.titleColor
                            }
                        )
                    }

                    if (detail.isInRecoveryMode && mastery.primaryCoachingMessage == null) {
                        Text(
                            text = "Toparlanma Kalkanı aktif: Bugün yaparsan serin korunur!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            // 4'lu KPI Izgarasi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiBox(
                    icon = if (isBad) Icons.Rounded.Shield else Icons.Rounded.LocalFireDepartment,
                    label = "Mevcut Seri",
                    value = "${detail.currentStreakDays}g",
                    modifier = Modifier.weight(1f)
                )
                KpiBox(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "En Uzun",
                    value = "${detail.longestStreakDays}g",
                    modifier = Modifier.weight(1f)
                )
                KpiBox(
                    icon = Icons.Rounded.CheckCircle,
                    label = "Toplam",
                    value = "${detail.totalCompletions}",
                    modifier = Modifier.weight(1f)
                )
                KpiBox(
                    icon = Icons.Rounded.VerifiedUser,
                    label = "Son 30g",
                    value = "%${detail.last30DaysSuccessPercent}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun KpiBox(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TodayQuickLogCard(
    detail: HabitDetailData,
    isNumeric: Boolean,
    onTogglePrimary: () -> Unit,
    onToggleNo: () -> Unit,
    onToggleTwoMinute: () -> Unit,
    onSaveNumeric: (Double, String) -> Unit,
    onSaveTodayNote: (String) -> Unit,
    onOpenUrgeAwareness: () -> Unit
) {
    val habit = detail.habit
    val isBad = habit.type == HabitType.BAD
    val todayLog = detail.todayLog
    val isDoneToday = todayLog != null && todayLog.status != HabitLogStatus.SKIPPED
    val isSkippedToday = todayLog?.status == HabitLogStatus.SKIPPED
    val haptic = LocalHapticFeedback.current

    Card(
        modifier = Modifier.fillMaxWidth(),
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
                Text(
                    text = "Bugünkü Durum",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = when {
                        isNumeric && todayLog?.measuredValue != null && isSkippedToday -> MaterialTheme.colorScheme.errorContainer
                        isNumeric && todayLog?.measuredValue != null -> MaterialTheme.colorScheme.primaryContainer
                        isDoneToday -> MaterialTheme.colorScheme.primaryContainer
                        isSkippedToday -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = when {
                            isNumeric && todayLog?.measuredValue != null ->
                                "${LocalDayHelper.formatDecimalCompact(todayLog.measuredValue)} ${habit.targetUnit}".trim()
                            isNumeric -> "Değer bekleniyor"
                            todayLog?.status == HabitLogStatus.FULL -> "Tamamlandı"
                            todayLog?.status == HabitLogStatus.AVOIDED -> "Başarıyla Kaçınıldı"
                            todayLog?.status == HabitLogStatus.TWO_MINUTE -> "2 dk Yapıldı"
                            todayLog?.status == HabitLogStatus.SKIPPED -> "Hayır / Yapılmadı"
                            else -> "Bekliyor"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isNumeric && todayLog?.measuredValue != null && isSkippedToday -> MaterialTheme.colorScheme.onErrorContainer
                            isNumeric && todayLog?.measuredValue != null -> MaterialTheme.colorScheme.onPrimaryContainer
                            isDoneToday -> MaterialTheme.colorScheme.onPrimaryContainer
                            isSkippedToday -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (isNumeric) {
                val unit = habit.targetUnit.ifBlank { "adet" }
                val step = if (habit.targetUnit.contains("dakika", ignoreCase = true)) 5.0 else 1.0
                val quickPresets = remember { listOf(5.0, 15.0, 30.0) }

                var valueText by remember(habit.id) {
                    mutableStateOf(
                        todayLog?.measuredValue?.let { LocalDayHelper.formatDecimalCompact(it) }.orEmpty()
                    )
                }
                var noteText by remember(habit.id) { mutableStateOf(todayLog?.note.orEmpty()) }
                var lastSavedPair by remember(habit.id) {
                    mutableStateOf(todayLog?.measuredValue to todayLog?.note.orEmpty().trim())
                }
                var autoSavedIndicator by remember(habit.id) {
                    mutableStateOf(todayLog?.measuredValue != null)
                }

                // Odak zamanlayicisi gibi disaridan guncelleme gelirse esitle
                LaunchedEffect(todayLog?.measuredValue) {
                    val externalVal = todayLog?.measuredValue
                    if (externalVal != null && externalVal != lastSavedPair.first) {
                        valueText = LocalDayHelper.formatDecimalCompact(externalVal)
                        lastSavedPair = externalVal to lastSavedPair.second
                        autoSavedIndicator = true
                    }
                }

                fun persistNumericNow(value: Double, note: String) {
                    val clamped = value.coerceAtLeast(0.0)
                    val cleanNote = note.trim()
                    val pair = clamped to cleanNote
                    if (pair != lastSavedPair) {
                        lastSavedPair = pair
                        autoSavedIndicator = true
                        onSaveNumeric(clamped, cleanNote)
                    }
                }

                // Yazdikca otomatik kaydet (kaydet butonuna gerek yok)
                LaunchedEffect(valueText, noteText) {
                    val parsed = valueText.replace(",", ".").toDoubleOrNull() ?: return@LaunchedEffect
                    val candidate = parsed.coerceAtLeast(0.0) to noteText.trim()
                    if (candidate == lastSavedPair) return@LaunchedEffect
                    delay(280)
                    persistNumericNow(parsed, noteText)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            val current = valueText.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val next = (current - step).coerceAtLeast(0.0)
                            valueText = LocalDayHelper.formatDecimalCompact(next)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            persistNumericNow(next, noteText)
                        },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("habit_detail_numeric_minus_btn")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Azalt")
                    }

                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { valueText = it },
                        label = { Text("Bugünkü değer ($unit)") },
                        placeholder = {
                            habit.targetValue?.let {
                                Text("Hedef: ${if (isBad) "≤ " else ""}${LocalDayHelper.formatDecimalCompact(it)}")
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                valueText.replace(",", ".").toDoubleOrNull()?.let { parsed ->
                                    persistNumericNow(parsed, noteText)
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("habit_detail_numeric_input")
                    )

                    FilledTonalButton(
                        onClick = {
                            val current = valueText.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val next = current + step
                            valueText = LocalDayHelper.formatDecimalCompact(next)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            persistNumericNow(next, noteText)
                        },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("habit_detail_numeric_plus_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Artır")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPresets.forEach { preset ->
                        val label = "${LocalDayHelper.formatDecimalCompact(preset)} $unit"
                        FilterChip(
                            selected = valueText.replace(",", ".").toDoubleOrNull() == preset,
                            onClick = {
                                valueText = LocalDayHelper.formatDecimalCompact(preset)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                persistNumericNow(preset, noteText)
                            },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Bugünkü notun (isteğe bağlı)") },
                    placeholder = { Text("Bugün nasıl geçti?") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_detail_numeric_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.testTag("habit_detail_autosave_indicator")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (autoSavedIndicator) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (autoSavedIndicator) "Otomatik kaydedildi" else "Değer girdiğinde otomatik kaydedilir",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (autoSavedIndicator) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isBad) {
                        OutlinedButton(
                            onClick = onOpenUrgeAwareness,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Dürtü")
                        }
                    }
                }
            } else {
                var quickNote by remember(habit.id) { mutableStateOf(todayLog?.note.orEmpty()) }
                var lastSavedNote by remember(habit.id) { mutableStateOf(todayLog?.note.orEmpty().trim()) }
                var noteAutoSaved by remember(habit.id) { mutableStateOf(false) }

                LaunchedEffect(todayLog?.note) {
                    val external = todayLog?.note.orEmpty().trim()
                    if (external != lastSavedNote) {
                        quickNote = todayLog?.note.orEmpty()
                        lastSavedNote = external
                    }
                }

                LaunchedEffect(quickNote) {
                    val clean = quickNote.trim()
                    if (clean == lastSavedNote) return@LaunchedEffect
                    delay(400)
                    lastSavedNote = clean
                    noteAutoSaved = true
                    onSaveTodayNote(clean)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTogglePrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("habit_detail_primary_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDoneToday) Icons.Rounded.Check else if (isBad) Icons.Rounded.Shield else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                isDoneToday -> "Evet ✓"
                                isBad -> "Kaçındım"
                                else -> "Evet"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleNo,
                        modifier = Modifier.testTag("habit_detail_no_toggle")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hayır")
                    }

                    if (!isBad && !isDoneToday) {
                        OutlinedButton(
                            onClick = onToggleTwoMinute,
                            modifier = Modifier.testTag("habit_detail_two_min_toggle")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("2dk")
                        }
                    } else if (isBad) {
                        OutlinedButton(onClick = onOpenUrgeAwareness) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Evet/Hayir aliskanliklari icin otomatik kaydedilen gunluk not alani
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = quickNote,
                        onValueChange = { quickNote = it },
                        label = { Text("Bugünkü günlük notun") },
                        placeholder = { Text("Bugün nasıl hissettin, ne kolaylaştırdı?") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val clean = quickNote.trim()
                                if (clean != lastSavedNote) {
                                    lastSavedNote = clean
                                    noteAutoSaved = true
                                    onSaveTodayNote(clean)
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("habit_detail_yesno_note_input")
                    )
                    Text(
                        text = if (noteAutoSaved) "✓ Not otomatik kaydedildi" else "Yazdıkça otomatik kaydedilir",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (noteAutoSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
