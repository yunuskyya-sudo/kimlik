package com.example.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitType
import com.example.domain.model.HabitDetailData
import com.example.domain.model.HabitEditDraft
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitIconPickerSection
import com.example.ui.components.HabitReminderTimesSection
import com.example.ui.components.WeekdaySchedulePicker

// Aliskanlik duzenleme sayfasi.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HabitEditBottomSheet(
    detail: HabitDetailData,
    onDismiss: () -> Unit,
    onSave: (HabitEditDraft) -> Unit
) {
    val habit = detail.habit
    var title by remember { mutableStateOf(habit.title) }
    var promptQuestion by remember { mutableStateOf(habit.promptQuestion) }
    var drivingReasons by remember { mutableStateOf(habit.drivingReasons) }
    var obstaclePlan by remember { mutableStateOf(habit.obstaclePlan) }
    var cueLocation by remember { mutableStateOf(habit.cueLocation) }
    var triggerEnv by remember { mutableStateOf(habit.triggerEnvironmentNote) }
    var temptationBundle by remember { mutableStateOf(habit.temptationBundle) }
    var motivationRitual by remember { mutableStateOf(habit.motivationRitual) }
    var avoidanceBenefit by remember { mutableStateOf(habit.avoidanceBenefitLabel) }
    var twoMinute by remember { mutableStateOf(habit.twoMinuteVersion) }
    var commitmentNote by remember { mutableStateOf(habit.commitmentNote) }
    var microReward by remember { mutableStateOf(habit.microRewardText) }
    var targetValStr by remember { mutableStateOf(habit.targetValue?.let { LocalDayHelper.formatDecimalCompact(it) }.orEmpty()) }
    var targetUnit by remember { mutableStateOf(habit.targetUnit) }
    var activeDaysMask by remember {
        mutableIntStateOf(
            habit.activeDaysMask.takeIf { (it and com.example.data.local.entity.HabitEntity.ALL_DAYS_MASK) != 0 }
                ?: com.example.data.local.entity.HabitEntity.ALL_DAYS_MASK
        )
    }
    var selectedIconKey by remember { mutableStateOf(habit.iconKey) }
    var selectedColorKey by remember { mutableStateOf(habit.colorKey) }
    val initialReminderMinutes = remember(detail.reminderSchedule) {
        detail.reminderSchedule?.fixedMinutesCsv
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it in 0..1439 }
            ?.distinct()
            ?.sorted()
            ?: listOfNotNull(habit.cueTimeMinute)
    }
    var reminderEnabled by remember(detail.reminderSchedule) {
        mutableStateOf(detail.reminderSchedule?.isEnabled == true && initialReminderMinutes.isNotEmpty())
    }
    var reminderMinutes by remember(detail.reminderSchedule) {
        mutableStateOf(initialReminderMinutes)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Alışkanlık Detaylarını Düzenle",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            HabitIconPickerSection(
                selectedKey = selectedIconKey,
                habitTitle = title,
                habitType = habit.type,
                onSelectKey = { selectedIconKey = it }
            )

            com.example.ui.components.HabitColorPickerSection(
                selectedKey = selectedColorKey,
                onSelectKey = { selectedColorKey = it }
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Alışkanlık Adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = promptQuestion,
                onValueChange = { promptQuestion = it },
                label = { Text("Kendine Sorduğun Günlük Soru") },
                placeholder = { Text("Örn. Bugün kitap okudun mu?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = drivingReasons,
                onValueChange = { drivingReasons = it },
                label = { Text("Beni Bu Alışkanlığa İten Şeyler (Nedenlerim)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = obstaclePlan,
                onValueChange = { obstaclePlan = it },
                label = { Text("Zorlandığımda B Planım (Engel Planı)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = targetValStr,
                    onValueChange = { targetValStr = it },
                    label = { Text("Sayısal Hedef") },
                    placeholder = { Text("Örn. 30") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetUnit,
                    onValueChange = { targetUnit = it },
                    label = { Text("Birim") },
                    placeholder = { Text("dk / adet") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            WeekdaySchedulePicker(
                activeDaysMask = activeDaysMask,
                onMaskChanged = { activeDaysMask = it }
            )

            val parsedTargetLive = targetValStr.replace(",", ".").toDoubleOrNull()?.takeIf { it >= 0.0 }
            if (habit.type == HabitType.GOOD || parsedTargetLive != null) {
                HabitReminderTimesSection(
                    enabled = reminderEnabled,
                    selectedMinutes = reminderMinutes,
                    activeDaysMask = activeDaysMask,
                    onEnabledChange = { reminderEnabled = it },
                    onTimesChange = { reminderMinutes = it },
                    onDaysMaskChange = { activeDaysMask = it },
                    showWeekdayPicker = false
                )
            }

            OutlinedTextField(
                value = cueLocation,
                onValueChange = { cueLocation = it },
                label = { Text("1. Yasa • Tetikleyici Konum / Zaman") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = temptationBundle,
                onValueChange = { temptationBundle = it },
                label = { Text("2. Yasa • Cazibe Paketi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = twoMinute,
                onValueChange = { twoMinute = it },
                label = { Text("3. Yasa • 2 Dakikalık Kolay Versiyon") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = microReward,
                onValueChange = { microReward = it },
                label = { Text("4. Yasa • Mikro Ödül") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = commitmentNote,
                onValueChange = { commitmentNote = it },
                label = { Text("Taahhüt / Dürtü Notu") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) { Text("Vazgeç") }
                Button(
                    onClick = {
                        val parsedTarget = targetValStr.replace(",", ".").toDoubleOrNull()?.takeIf { it >= 0.0 }
                        val canRemind = habit.type == HabitType.GOOD || parsedTarget != null
                        onSave(
                            HabitEditDraft(
                                title = title,
                                promptQuestion = promptQuestion,
                                drivingReasons = drivingReasons,
                                obstaclePlan = obstaclePlan,
                                cueLocation = cueLocation,
                                triggerEnvironmentNote = triggerEnv,
                                temptationBundle = temptationBundle,
                                motivationRitual = motivationRitual,
                                avoidanceBenefitLabel = avoidanceBenefit,
                                twoMinuteVersion = twoMinute,
                                commitmentNote = commitmentNote,
                                microRewardText = microReward,
                                targetValue = parsedTarget,
                                targetUnit = targetUnit,
                                frequencyPerWeek = Integer.bitCount(activeDaysMask and com.example.data.local.entity.HabitEntity.ALL_DAYS_MASK).coerceIn(1, 7),
                                iconKey = selectedIconKey,
                                colorKey = selectedColorKey,
                                activeDaysMask = activeDaysMask,
                                reminderEnabled = canRemind && reminderEnabled && reminderMinutes.isNotEmpty(),
                                reminderTimesMinutes = if (canRemind && reminderEnabled) reminderMinutes else emptyList(),
                                reminderDaysMask = activeDaysMask
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("habit_edit_save_btn")
                ) { Text("Kaydet") }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
