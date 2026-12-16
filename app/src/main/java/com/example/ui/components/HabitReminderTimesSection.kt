package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.LocalDayHelper

val HABIT_REMINDER_PRESET_MINUTES: List<Int> = listOf(
    7 * 60 + 15,  // 07:15
    8 * 60 + 30,  // 08:30
    17 * 60 + 30, // 17:30
    20 * 60 + 30, // 20:30
    22 * 60       // 22:00
)

/**
 * Aliskanlik olusturma ve duzenleme ekranlarinda ortak kullanilan "Hatirlatma saatleri" bolumu:
 * - Bir veya birden fazla saat (Material 3 TimePicker)
 * - Hazir oneri cipleri (07:15, 08:30, 17:30, 20:30, 22:00)
 * - Haftanin gunleri secimi (WeekdaySchedulePicker)
 * Not: Yalnizca Insa ve Azaltma (sayili) aliskanliklarda gosterilir.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitReminderTimesSection(
    enabled: Boolean,
    selectedMinutes: List<Int>,
    activeDaysMask: Int,
    onEnabledChange: (Boolean) -> Unit,
    onTimesChange: (List<Int>) -> Unit,
    onDaysMaskChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showWeekdayPicker: Boolean = true
) {
    var showTimePickerDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_reminder_times_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Hatırlatma saatleri",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (enabled && selectedMinutes.isNotEmpty()) {
                                selectedMinutes.sorted().joinToString(" · ") { LocalDayHelper.formatMinuteOfDay(it) }
                            } else {
                                "Değer girilene kadar kalıcı hatırlatma"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { checked ->
                        onEnabledChange(checked)
                        if (checked && selectedMinutes.isEmpty()) {
                            onTimesChange(listOf(8 * 60 + 30))
                        }
                    },
                    modifier = Modifier.testTag("habit_reminder_enable_switch")
                )
            }

            if (enabled) {
                // Secili saatler listesi (kaldirilabilir InputChip)
                if (selectedMinutes.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        selectedMinutes.sorted().forEach { minute ->
                            val label = LocalDayHelper.formatMinuteOfDay(minute)
                            InputChip(
                                selected = true,
                                onClick = {
                                    val remaining = selectedMinutes.filter { it != minute }
                                    onTimesChange(remaining)
                                    if (remaining.isEmpty()) onEnabledChange(false)
                                },
                                label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "$label saatini kaldır",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("habit_reminder_selected_$minute")
                            )
                        }
                    }
                }

                // Hazir oneri cipleri (07:15, 08:30, 17:30, 20:30, 22:00)
                Text(
                    text = "Hazır öneriler",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HABIT_REMINDER_PRESET_MINUTES.forEach { preset ->
                        val isSelected = preset in selectedMinutes
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val next = if (isSelected) {
                                    selectedMinutes.filter { it != preset }
                                } else {
                                    (selectedMinutes + preset).distinct().sorted().take(6)
                                }
                                onTimesChange(next)
                            },
                            label = { Text(LocalDayHelper.formatMinuteOfDay(preset)) },
                            modifier = Modifier.testTag("habit_reminder_preset_$preset")
                        )
                    }
                }

                // Saat secici acma dugmesi
                OutlinedButton(
                    onClick = { showTimePickerDialog = true },
                    modifier = Modifier.testTag("habit_reminder_add_time_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAlarm,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Saat ekle")
                }

                if (showWeekdayPicker) {
                    WeekdaySchedulePicker(
                        activeDaysMask = activeDaysMask,
                        onMaskChanged = onDaysMaskChange
                    )
                }
            }
        }
    }

    if (showTimePickerDialog) {
        val initialMin = selectedMinutes.lastOrNull() ?: (17 * 60 + 30)
        val timePickerState = rememberTimePickerState(
            initialHour = initialMin / 60,
            initialMinute = initialMin % 60,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = { Text("Hatırlatma saati seç") },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = timePickerState.hour * 60 + timePickerState.minute
                        onTimesChange((selectedMinutes + picked).distinct().sorted().take(6))
                        if (!enabled) onEnabledChange(true)
                        showTimePickerDialog = false
                    },
                    modifier = Modifier.testTag("habit_time_picker_confirm_btn")
                ) {
                    Text("Ekle", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }
}
