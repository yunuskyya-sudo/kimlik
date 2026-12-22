package com.example.ui.settings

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ReminderMode
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.domain.model.LocalDayHelper
import com.example.notification.NotificationHelper

// Ayarlar > Bildirimler kartlari.

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DefaultSnoozeDurationCard(
    defaultSnoozeMinutes: Int,
    onSelectMinutes: (Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_default_snooze_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Varsayılan erteleme süresi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Alışkanlık bildiriminde \"Ertele\" açıldığında varsayılan seçili süre.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(10, 15, 30, 60).forEach { mins ->
                    FilterChip(
                        selected = defaultSnoozeMinutes == mins,
                        onClick = { onSelectMinutes(mins) },
                        label = { Text(if (mins == 60) "1 saat" else "$mins dk") },
                        modifier = Modifier.testTag("settings_default_snooze_$mins")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersistentSoundNotificationsCard(
    enabled: Boolean,
    repeatIntervalMinutes: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectInterval: (Int) -> Unit,
    onSendTest: () -> Unit,
    onRequestNotificationPermission: (onGranted: () -> Unit) -> Unit
) {
    fun runWithPermission(action: () -> Unit) {
        onRequestNotificationPermission(action)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Sesli & Kalıcı Tekrarlı Bildirim",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Değer veya kayıt girmediğin sürece bildirim ekrandan kapanmaz, art arda sesli hatırlatır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = enabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            runWithPermission { onToggleEnabled(true) }
                        } else {
                            onToggleEnabled(false)
                        }
                    },
                    modifier = Modifier.testTag("settings_persistent_repeat_switch")
                )
            }

            if (enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Art Arda Tekrar Aralığı (Değer girilene kadar):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2, 5, 10, 15).forEach { mins ->
                            FilterChip(
                                selected = repeatIntervalMinutes == mins,
                                onClick = { onSelectInterval(mins) },
                                label = { Text("$mins dk") },
                                modifier = Modifier.testTag("settings_repeat_interval_$mins")
                            )
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = { runWithPermission(onSendTest) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_test_persistent_notif_btn")
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Test Sesli & Kalıcı Bildirim Gönder")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MotivationAndEthicalNotificationsCard(
    celebrationsEnabled: Boolean,
    weeklySummaryEnabled: Boolean,
    smartEveningEnabled: Boolean,
    smartEveningMinute: Int,
    onToggleCelebrations: (Boolean) -> Unit,
    onToggleWeeklySummary: (Boolean) -> Unit,
    onToggleSmartEvening: (Boolean) -> Unit,
    onSelectSmartEveningMinute: (Int) -> Unit,
    onOpenWeeklySummary: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_motivation_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Motivasyon & Akıllı Bildirimler",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Günde en fazla 3 bildirim • 23:00–07:00 sessiz • Baskısız ve olumlu dil",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Kutlamalar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kutlamalar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Yeni bir evreye yükseldiğinde kutlama ekranı göster",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = celebrationsEnabled,
                    onCheckedChange = onToggleCelebrations,
                    modifier = Modifier.testTag("settings_toggle_celebrations")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // 2. Haftalik ozet
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Haftalık özet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Pazar 20:00'de haftanın puan grafiği ve gelecek hafta önerisi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = weeklySummaryEnabled,
                    onCheckedChange = onToggleWeeklySummary,
                    modifier = Modifier.testTag("settings_toggle_weekly_summary")
                )
            }

            OutlinedButton(
                onClick = onOpenWeeklySummary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_open_weekly_summary_btn")
            ) {
                Text("Haftalık Özeti Şimdi Gör")
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // 3. Akilli hatirlatma
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Akıllı hatırlatma",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Yalnızca bugün işaretlenmemiş alışkanlık varsa akşam hatırlatır",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = smartEveningEnabled,
                    onCheckedChange = onToggleSmartEvening,
                    modifier = Modifier.testTag("settings_toggle_smart_evening")
                )
            }

            if (smartEveningEnabled) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(20 * 60, 20 * 60 + 30, 21 * 60, 21 * 60 + 30, 22 * 60).forEach { minute ->
                        FilterChip(
                            selected = smartEveningMinute == minute,
                            onClick = { onSelectSmartEveningMinute(minute) },
                            label = { Text(com.example.domain.model.LocalDayHelper.formatMinuteOfDay(minute)) },
                            modifier = Modifier.testTag("settings_smart_time_$minute")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AwarenessReminderPlannerCard(
    schedule: ReminderScheduleEntity?,
    estimatedDailyCount: Int,
    persistentEnabled: Boolean,
    onUpdateSchedule: ((ReminderScheduleEntity) -> ReminderScheduleEntity) -> Unit,
    onApplyPresencePreset: (Int) -> Unit,
    onAddFixedSlot: (Int) -> Unit,
    onRemoveFixedSlot: (Int) -> Unit
) {
    val context = LocalContext.current
    var customFixedTimeDraft by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val enabled = schedule?.isEnabled ?: false
            val mode = schedule?.mode ?: ReminderMode.AWARENESS_INTERVAL
            val intervalMinutes = (schedule?.intervalMinutes ?: 60).coerceIn(5, 360)
            val randomCount = (schedule?.randomCountPerDay ?: 20).coerceIn(1, 100)
            val startMin = schedule?.startMinute ?: (8 * 60)
            val endMin = schedule?.endMinute ?: (22 * 60)
            val quietStart = schedule?.quietStartMinute ?: (22 * 60 + 30)
            val quietEnd = schedule?.quietEndMinute ?: (7 * 60 + 30)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Şimdiki An Farkındalık Planı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (enabled) {
                            "Aktif: Günde ~$estimatedDailyCount bildirim • ${LocalDayHelper.formatMinuteOfDay(startMin)}–${LocalDayHelper.formatMinuteOfDay(endMin)}"
                        } else {
                            "Kapalı • Günde 2, 20 veya 100 kez şimdiki ana dönmek için aç"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { newVal -> onUpdateSchedule { it.copy(isEnabled = newVal) } },
                    modifier = Modifier.testTag("settings_reminder_toggle")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Hızlı Bilinç Yoğunluğu Seç:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        2 to "2 / gün",
                        8 to "8 / gün",
                        20 to "20 / gün",
                        50 to "50 / gün",
                        100 to "100 / gün"
                    ).forEach { (count, label) ->
                        FilterChip(
                            selected = enabled && estimatedDailyCount in (count - 1)..(count + 2),
                            onClick = { onApplyPresencePreset(count) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("preset_presence_$count")
                        )
                    }
                }
            }

            if (enabled) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == ReminderMode.AWARENESS_INTERVAL,
                        onClick = { onUpdateSchedule { it.copy(mode = ReminderMode.AWARENESS_INTERVAL) } },
                        label = { Text("Dakika Aralıklı") }
                    )
                    FilterChip(
                        selected = mode == ReminderMode.AWARENESS_RANDOM,
                        onClick = { onUpdateSchedule { it.copy(mode = ReminderMode.AWARENESS_RANDOM) } },
                        label = { Text("Rastgele (1-100)") }
                    )
                    FilterChip(
                        selected = mode == ReminderMode.AWARENESS_FIXED,
                        onClick = { onUpdateSchedule { it.copy(mode = ReminderMode.AWARENESS_FIXED) } },
                        label = { Text("Sabit Saatler") }
                    )
                }

                when (mode) {
                    ReminderMode.AWARENESS_INTERVAL -> {
                        Text(
                            text = "Her $intervalMinutes dakikada bir (~$estimatedDailyCount kez/gün)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(10, 15, 20, 30, 45, 60, 120, 180).forEach { mins ->
                                FilterChip(
                                    selected = intervalMinutes == mins,
                                    onClick = { onUpdateSchedule { it.copy(intervalMinutes = mins) } },
                                    label = { Text(if (mins < 60) "$mins dk" else "${mins / 60} sa") }
                                )
                            }
                        }
                        Slider(
                            value = intervalMinutes.toFloat(),
                            onValueChange = { v ->
                                val snapped = (v.toInt() / 5 * 5).coerceAtLeast(5)
                                onUpdateSchedule { it.copy(intervalMinutes = snapped) }
                            },
                            valueRange = 5f..240f
                        )
                    }

                    ReminderMode.AWARENESS_RANDOM -> {
                        Text(
                            text = "Günde $randomCount kez rastgele (katmanlı dağılım)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Slider(
                            value = randomCount.toFloat(),
                            onValueChange = { c ->
                                val count = c.toInt().coerceIn(1, 100)
                                onUpdateSchedule {
                                    it.copy(
                                        randomCountPerDay = count,
                                        minGapMinutes = if (count >= 50) 5 else if (count >= 20) 15 else 45
                                    )
                                }
                            },
                            valueRange = 1f..100f
                        )
                    }

                    ReminderMode.AWARENESS_FIXED -> {
                        val fixedList = (schedule?.fixedMinutesCsv.orEmpty())
                            .split(",")
                            .mapNotNull { it.trim().toIntOrNull() }
                            .filter { it in 0..1439 }
                            .distinct()
                            .sorted()
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            fixedList.forEach { m ->
                                InputChip(
                                    selected = true,
                                    onClick = { onRemoveFixedSlot(m) },
                                    label = { Text(LocalDayHelper.formatMinuteOfDay(m)) },
                                    trailingIcon = {
                                        Icon(Icons.Rounded.Close, contentDescription = "Kaldır", modifier = Modifier.size(14.dp))
                                    }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customFixedTimeDraft,
                                onValueChange = { customFixedTimeDraft = it },
                                placeholder = { Text("Saat ekle (örn. 11:30)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = {
                                    parseHourMinute(customFixedTimeDraft)?.let { min ->
                                        onAddFixedSlot(min)
                                        customFixedTimeDraft = ""
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Saat ekle", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    else -> Unit
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Aktif Pencere: ${LocalDayHelper.formatMinuteOfDay(startMin)} – ${LocalDayHelper.formatMinuteOfDay(endMin)}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Başlangıç:", style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterVertically))
                            Slider(
                                value = (startMin / 60).toFloat(),
                                onValueChange = { h ->
                                    val newStart = (h.toInt().coerceIn(5, 13)) * 60
                                    onUpdateSchedule { it.copy(startMinute = newStart, quietEndMinute = newStart) }
                                },
                                valueRange = 5f..13f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bitiş:", style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterVertically))
                            Slider(
                                value = (endMin / 60).toFloat(),
                                onValueChange = { h ->
                                    val newEnd = (h.toInt().coerceIn(17, 23)) * 60
                                    onUpdateSchedule { it.copy(endMinute = newEnd, quietStartMinute = newEnd + 30) }
                                },
                                valueRange = 17f..23f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "Sessiz Saatler: ${LocalDayHelper.formatMinuteOfDay(quietStart)} – ${LocalDayHelper.formatMinuteOfDay(quietEnd)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    NotificationHelper.showAwarenessReminder(
                        context = context,
                        customPrompt = "Şimdiki ana dön: Şu an ne yapıyorsun, ne hissediyorsun?",
                        persistent = persistentEnabled
                    )
                },
                modifier = Modifier.testTag("settings_test_notification_btn")
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Test Farkındalık Bildirimi Gönder")
            }
        }
    }
}

internal fun parseHourMinute(raw: String): Int? {
    val parts = raw.trim().split(":", ".")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

@Composable
internal fun SimpleSettingsLabel(title: String, subtitle: String? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
