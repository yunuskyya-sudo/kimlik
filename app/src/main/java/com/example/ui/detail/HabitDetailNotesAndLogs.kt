package com.example.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitLogStatus
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.domain.model.LocalDayHelper

// Detay ekrani: gunluk notlar ve son kayitlar.

@Composable
internal fun DailyNotesSectionCard(
    habitLogs: List<HabitLogEntity>,
    reflections: List<ReflectionNoteEntity>,
    unit: String,
    onAddTodayNote: () -> Unit,
    onEditDayNote: (epochDay: Long, existingNote: String) -> Unit
) {
    val notedLogs = remember(habitLogs) { habitLogs.filter { it.note.isNotBlank() } }
    var showGeneralReflections by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_detail_daily_notes_card"),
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Günlük Notlarım",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(
                    onClick = onAddTodayNote,
                    modifier = Modifier.testTag("habit_detail_add_today_note_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Not Ekle")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showGeneralReflections,
                    onClick = { showGeneralReflections = false },
                    label = { Text("Bu Alışkanlık (${notedLogs.size})") }
                )
                FilterChip(
                    selected = showGeneralReflections,
                    onClick = { showGeneralReflections = true },
                    label = { Text("Günün Genel Notları (${reflections.size})") }
                )
            }

            if (!showGeneralReflections) {
                if (notedLogs.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Bu alışkanlık için henüz günlük not eklemedin. Bugüne not eklemek veya geçmiş bir güne tıklayıp not düşmek için yukarıdaki 'Not Ekle' butonunu kullanabilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    notedLogs.take(15).forEach { log ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditDayNote(log.dateEpochDay, log.note) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = LocalDayHelper.formatEpochDayShort(log.dateEpochDay),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val statusChip = when {
                                        log.measuredValue != null -> "${LocalDayHelper.formatDecimalCompact(log.measuredValue)} ${unit.ifBlank { "" }}".trim()
                                        log.status == HabitLogStatus.FULL -> "Tamamlandı"
                                        log.status == HabitLogStatus.AVOIDED -> "Kaçınıldı"
                                        log.status == HabitLogStatus.TWO_MINUTE -> "2 dk"
                                        else -> "Not"
                                    }
                                    Text(
                                        text = statusChip,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = log.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                if (reflections.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Farkındalık sekmesinde 'Günde Bir Satır' yansıma notu yazdığında tüm gün notların burada da görünür.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    reflections.take(15).forEach { ref ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = LocalDayHelper.formatEpochDayShort(ref.dateEpochDay),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = ref.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DailyNoteEditorDialog(
    epochDay: Long,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(epochDay, initialNote) { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${LocalDayHelper.formatEpochDayShort(epochDay)} • Günlük Not",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Günlük notun") },
                placeholder = { Text("Bugün seni ne etkiledi, neyi fark ettin?") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_note_editor_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                modifier = Modifier.testTag("daily_note_editor_save_btn")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@Composable
internal fun RecentLogsCard(
    logs: List<HabitLogEntity>,
    unit: String,
    isBadHabit: Boolean,
    onClickLogForNote: (HabitLogEntity) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val shown = if (expanded) logs else logs.take(10)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_detail_recent_logs"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Geçmiş Günlük Kayıtlar (${logs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Herhangi bir güne dokunarak durumu, değeri veya günlük notu düzenleyebilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (shown.isEmpty()) {
                Text(
                    text = "Henüz kayıtlı geçmiş bulunmuyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                shown.forEachIndexed { idx, log ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onClickLogForNote(log) }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = LocalDayHelper.formatEpochDayShort(log.dateEpochDay),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (log.note.isNotBlank()) {
                                Text(
                                    text = log.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "+ Not ekle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                )
                            }
                        }

                        val badgeText = when {
                            log.measuredValue != null -> "${LocalDayHelper.formatDecimalCompact(log.measuredValue)} ${unit.ifBlank { "" }}".trim()
                            log.status == HabitLogStatus.FULL -> "Tamamlandı"
                            log.status == HabitLogStatus.AVOIDED -> "Kaçınıldı"
                            log.status == HabitLogStatus.TWO_MINUTE -> "2 dk"
                            else -> "Yapılmadı"
                        }
                        val positive = log.status == HabitLogStatus.FULL || log.status == HabitLogStatus.AVOIDED
                        val partial = log.status == HabitLogStatus.TWO_MINUTE
                        Surface(
                            color = when {
                                positive -> MaterialTheme.colorScheme.primaryContainer
                                partial -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    positive -> MaterialTheme.colorScheme.onPrimaryContainer
                                    partial -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (logs.size > 10) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(if (expanded) "Daha az göster" else "Tümünü göster (${logs.size})")
                    }
                }
            }
        }
    }
}
