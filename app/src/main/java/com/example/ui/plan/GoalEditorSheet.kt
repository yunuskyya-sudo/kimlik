package com.example.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.GoalMetricMode
import com.example.data.local.GoalTimeframe
import com.example.data.local.HabitType
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.domain.model.GoalProgressEngine
import com.example.domain.model.LocalDayHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalEditorBottomSheet(
    existing: GoalEntity?,
    activeHabits: List<HabitEntity>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        motivationNote: String,
        timeframe: GoalTimeframe,
        metricMode: GoalMetricMode,
        linkedHabitId: Long?,
        targetValue: Double,
        unit: String,
        startEpochDay: Long,
        endEpochDay: Long
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { LocalDayHelper.todayEpochDay() }

    var isHabitLinked by remember(existing?.id) {
        mutableStateOf(
            if (existing != null) existing.linkedHabitId != null
            else activeHabits.isNotEmpty()
        )
    }
    var selectedTimeframe by remember(existing?.id) {
        mutableStateOf(existing?.timeframe ?: GoalTimeframe.MONTHLY)
    }
    var durationDays by remember(existing?.id) {
        mutableIntStateOf(
            if (existing != null) {
                (existing.endEpochDay - existing.startEpochDay + 1L).coerceAtLeast(1L).toInt()
            } else {
                GoalTimeframe.MONTHLY.defaultDays
            }
        )
    }
    val startEpochDay = remember(existing?.id) { existing?.startEpochDay ?: today }
    val endEpochDay = startEpochDay + (durationDays - 1).coerceAtLeast(0).toLong()

    var selectedHabitId by remember(existing?.id) {
        mutableStateOf(existing?.linkedHabitId ?: activeHabits.firstOrNull()?.id)
    }
    var metricMode by remember(existing?.id) {
        mutableStateOf(
            existing?.metricMode ?: run {
                val firstHabit = activeHabits.firstOrNull()
                if (isHabitLinked && firstHabit != null) {
                    suggestedMetricModeFor(firstHabit)
                } else {
                    GoalMetricMode.MANUAL_PROGRESS
                }
            }
        )
    }
    var hasManualTargetNumber by remember(existing?.id) {
        mutableStateOf(
            if (existing != null && existing.metricMode == GoalMetricMode.MANUAL_PROGRESS) {
                existing.targetValue > 1.0 || existing.unit.isNotBlank()
            } else {
                false
            }
        )
    }

    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var motivationNote by remember(existing?.id) { mutableStateOf(existing?.motivationNote.orEmpty()) }
    var targetValueText by remember(existing?.id) {
        mutableStateOf(
            if (existing != null) {
                LocalDayHelper.formatDecimalCompact(existing.targetValue)
            } else {
                val firstHabit = activeHabits.firstOrNull()
                if (isHabitLinked && firstHabit != null) {
                    LocalDayHelper.formatDecimalCompact(
                        suggestedTargetFor(firstHabit, metricMode, GoalTimeframe.MONTHLY.defaultDays)
                    )
                } else {
                    "10"
                }
            }
        )
    }
    var unitText by remember(existing?.id) {
        mutableStateOf(
            if (existing != null) {
                existing.unit
            } else {
                val firstHabit = activeHabits.firstOrNull()
                if (isHabitLinked && firstHabit != null) {
                    suggestedUnitFor(firstHabit, metricMode)
                } else {
                    ""
                }
            }
        )
    }

    fun applyHabitDefaults(habit: HabitEntity, tf: GoalTimeframe, days: Int) {
        val suggestedMode = suggestedMetricModeFor(habit)
        val suggestedTarget = suggestedTargetFor(habit, suggestedMode, days)
        val suggestedUnit = suggestedUnitFor(habit, suggestedMode)
        metricMode = suggestedMode
        targetValueText = LocalDayHelper.formatDecimalCompact(suggestedTarget)
        unitText = suggestedUnit
        if (title.isBlank() || existing == null) {
            title = suggestedTitleFor(habit, suggestedMode, tf, suggestedTarget, suggestedUnit)
        }
    }

    val habitMetricOptions = remember {
        listOf(
            GoalMetricMode.QUIT_CLEAN_DAYS,
            GoalMetricMode.REDUCE_AVG_UNDER,
            GoalMetricMode.HABIT_TOTAL_SUM,
            GoalMetricMode.HABIT_COMPLETION_DAYS
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("goal_editor_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Yeni Hedef Oluştur" else "Hedefi Düzenle",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("goal_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Sil", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // 1. Hedef Turu: Aliskanliga Bagli vs Serbest Hedef
            if (activeHabits.isNotEmpty()) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = isHabitLinked,
                        onClick = {
                            isHabitLinked = true
                            val targetHabit = activeHabits.firstOrNull { it.id == selectedHabitId } ?: activeHabits.first()
                            selectedHabitId = targetHabit.id
                            applyHabitDefaults(targetHabit, selectedTimeframe, durationDays)
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("goal_mode_habit")
                    ) {
                        Text("Alışkanlığa Bağlı")
                    }
                    SegmentedButton(
                        selected = !isHabitLinked,
                        onClick = {
                            isHabitLinked = false
                            metricMode = GoalMetricMode.MANUAL_PROGRESS
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("goal_mode_free")
                    ) {
                        Text("Serbest Hedef")
                    }
                }
            }

            // 2. Zaman Dilimi (Haftalik / Aylik / 90 Gunluk / Yillik)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Zaman Dilimi",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GoalTimeframe.entries.forEach { tf ->
                        FilterChip(
                            selected = selectedTimeframe == tf,
                            onClick = {
                                selectedTimeframe = tf
                                durationDays = tf.defaultDays
                                if (isHabitLinked) {
                                    val h = activeHabits.firstOrNull { it.id == selectedHabitId }
                                    if (h != null && (metricMode == GoalMetricMode.QUIT_CLEAN_DAYS || metricMode == GoalMetricMode.HABIT_COMPLETION_DAYS)) {
                                        targetValueText = LocalDayHelper.formatDecimalCompact(
                                            suggestedTargetFor(h, metricMode, tf.defaultDays)
                                        )
                                    }
                                }
                            },
                            label = { Text(tf.label) },
                            modifier = Modifier.testTag("goal_tf_${tf.name.lowercase()}")
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Süre: $durationDays gün",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${LocalDayHelper.formatEpochDayShort(startEpochDay)} – ${LocalDayHelper.formatEpochDayShort(endEpochDay)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilledTonalIconButton(
                                onClick = { durationDays = (durationDays - 7).coerceAtLeast(3) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "7 gün azalt", modifier = Modifier.size(16.dp))
                            }
                            FilledTonalIconButton(
                                onClick = { durationDays = (durationDays + 7).coerceAtMost(365) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "7 gün artır", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // 3. Aliskanlik Secimi & Olcum Kurali (Aliskanliga Bagliysa)
            if (isHabitLinked && activeHabits.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Bağlı Alışkanlık (otomatik ilerler)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeHabits.forEach { habit ->
                            FilterChip(
                                selected = selectedHabitId == habit.id,
                                onClick = {
                                    selectedHabitId = habit.id
                                    applyHabitDefaults(habit, selectedTimeframe, durationDays)
                                },
                                label = { Text(habit.title) },
                                modifier = Modifier.testTag("goal_pick_habit_${habit.id}")
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Ölçüm Yöntemi",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        habitMetricOptions.forEach { mode ->
                            FilterChip(
                                selected = metricMode == mode,
                                onClick = {
                                    metricMode = mode
                                    val h = activeHabits.firstOrNull { it.id == selectedHabitId }
                                    if (h != null) {
                                        targetValueText = LocalDayHelper.formatDecimalCompact(
                                            suggestedTargetFor(h, mode, durationDays)
                                        )
                                        unitText = suggestedUnitFor(h, mode)
                                    }
                                },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Text(
                        text = metricMode.shortHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // 4. Baslik & Hedef Degeri
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Hedef başlığı") },
                placeholder = { Text("Örn: Bu ay oyundan tamamen kurtulacağım") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_title_input")
            )

            if (!isHabitLinked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sayısal ilerleme hedefi ekle",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Örn: 4 kitap, 10 bölüm, 100 % (kapalıysa tek tık onay)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hasManualTargetNumber,
                        onCheckedChange = { hasManualTargetNumber = it },
                        modifier = Modifier.testTag("goal_manual_numeric_switch")
                    )
                }
            }

            if (isHabitLinked || hasManualTargetNumber) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = targetValueText,
                        onValueChange = { targetValueText = it },
                        label = {
                            Text(
                                if (metricMode == GoalMetricMode.REDUCE_AVG_UNDER) "Günlük üst limit (≤)"
                                else "Hedef sayı"
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goal_target_input")
                    )
                    OutlinedTextField(
                        value = unitText,
                        onValueChange = { unitText = it },
                        label = { Text("Birim") },
                        placeholder = { Text("gün / adet / sayfa") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goal_unit_input")
                    )
                }
            }

            OutlinedTextField(
                value = motivationNote,
                onValueChange = { motivationNote = it },
                label = { Text("Neden bu hedef önemli? (isteğe bağlı)") },
                placeholder = { Text("Zorlandığında kendine hatırlatacağın cümle...") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_motivation_input")
            )

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val effectiveMode = if (isHabitLinked && selectedHabitId != null) {
                        metricMode
                    } else {
                        GoalMetricMode.MANUAL_PROGRESS
                    }
                    val parsedTarget = targetValueText.replace(",", ".").toDoubleOrNull()
                    val finalTarget = when {
                        effectiveMode == GoalMetricMode.MANUAL_PROGRESS && !hasManualTargetNumber -> 1.0
                        parsedTarget != null -> parsedTarget
                        else -> 1.0
                    }
                    val finalUnit = if (effectiveMode == GoalMetricMode.MANUAL_PROGRESS && !hasManualTargetNumber) {
                        ""
                    } else {
                        unitText
                    }
                    onSave(
                        title,
                        motivationNote,
                        selectedTimeframe,
                        effectiveMode,
                        if (effectiveMode == GoalMetricMode.MANUAL_PROGRESS) null else selectedHabitId,
                        finalTarget,
                        finalUnit,
                        startEpochDay,
                        endEpochDay
                    )
                },
                enabled = title.isNotBlank(),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_save_btn")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (existing == null) "Hedefi Oluştur" else "Değişiklikleri Kaydet")
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun suggestedMetricModeFor(habit: HabitEntity): GoalMetricMode = when {
    habit.type == HabitType.BAD && habit.targetValue != null -> GoalMetricMode.REDUCE_AVG_UNDER
    habit.type == HabitType.BAD -> GoalMetricMode.QUIT_CLEAN_DAYS
    habit.targetValue != null -> GoalMetricMode.HABIT_TOTAL_SUM
    else -> GoalMetricMode.HABIT_COMPLETION_DAYS
}

private fun suggestedTargetFor(habit: HabitEntity, mode: GoalMetricMode, days: Int): Double = when (mode) {
    GoalMetricMode.QUIT_CLEAN_DAYS -> days.toDouble()
    GoalMetricMode.REDUCE_AVG_UNDER -> habit.targetValue ?: 10.0
    GoalMetricMode.HABIT_TOTAL_SUM -> (habit.targetValue ?: 10.0) * days
    GoalMetricMode.HABIT_COMPLETION_DAYS ->
        ((days * habit.frequencyPerWeek) / 7).coerceIn(1, days).toDouble()
    GoalMetricMode.MANUAL_PROGRESS -> 1.0
}

private fun suggestedUnitFor(habit: HabitEntity, mode: GoalMetricMode): String = when (mode) {
    GoalMetricMode.QUIT_CLEAN_DAYS -> "temiz gün"
    GoalMetricMode.REDUCE_AVG_UNDER -> habit.targetUnit.ifBlank { "adet" }
    GoalMetricMode.HABIT_TOTAL_SUM -> habit.targetUnit.ifBlank { "birim" }
    GoalMetricMode.HABIT_COMPLETION_DAYS -> "gün"
    GoalMetricMode.MANUAL_PROGRESS -> ""
}

private fun suggestedTitleFor(
    habit: HabitEntity,
    mode: GoalMetricMode,
    timeframe: GoalTimeframe,
    target: Double,
    unit: String
): String {
    val prefix = when (timeframe) {
        GoalTimeframe.WEEKLY -> "Bu hafta"
        GoalTimeframe.MONTHLY -> "Bu ay"
        GoalTimeframe.QUARTER_90 -> "90 günde"
        GoalTimeframe.YEARLY -> "Bu yıl"
    }
    return when (mode) {
        GoalMetricMode.QUIT_CLEAN_DAYS -> "$prefix ${habit.title} alışkanlığından kurtulacağım"
        GoalMetricMode.REDUCE_AVG_UNDER ->
            "$prefix ${habit.title} (≤ ${LocalDayHelper.formatDecimalCompact(target)} $unit/gün)"
        GoalMetricMode.HABIT_TOTAL_SUM ->
            "$prefix ${LocalDayHelper.formatDecimalCompact(target)} $unit ${habit.title}"
        GoalMetricMode.HABIT_COMPLETION_DAYS ->
            "$prefix ${LocalDayHelper.formatDecimalCompact(target)} gün ${habit.title}"
        GoalMetricMode.MANUAL_PROGRESS -> habit.title
    }
}
