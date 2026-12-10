package com.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ReminderMode
import com.example.domain.export.AwarenessExcelExporter
import com.example.domain.model.LocalDayHelper
import com.example.notification.NotificationHelper
import com.example.ui.components.AppearanceStudioSheet
import com.example.ui.components.BatteryChecklistCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val schedule by viewModel.awarenessSchedule.collectAsStateWithLifecycle()
    val estimatedDailyCount by viewModel.estimatedDailyCount.collectAsStateWithLifecycle()
    val awarenessEntries by viewModel.allAwarenessEntries.collectAsStateWithLifecycle()
    val habitLogs by viewModel.allHabitLogs.collectAsStateWithLifecycle()
    val localBackups by viewModel.localBackups.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showStudio by remember { mutableStateOf(false) }
    var customFixedTimeDraft by remember { mutableStateOf("") }

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeStatusMessage()
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SnackbarHost(hostState = snackbarHostState)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge
                )
            }

            // 1. Excel (CSV) Disari Aktarma Merkezi (Farkindalik + Aliskanliklar + Tam Rapor)
            item(key = "excel_export") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Verilerimi Excel (CSV) Olarak Dışa Aktar",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "Tüm verilerin Türkçe karakter destekli (UTF-8 BOM) ve Excel'de sütunları otomatik ayrılacak biçimde hazırlanır. Günlük 20 veya 100+ kayıt dahil sınır yoktur.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                val res = AwarenessExcelExporter.exportAndShareCsv(context, awarenessEntries, "tum")
                                scope.launch {
                                    res.onSuccess { file ->
                                        snackbarHostState.showSnackbar("Farkındalık Excel dosyası hazır: ${file.name}")
                                    }.onFailure {
                                        snackbarHostState.showSnackbar("Dışa aktarma başarısız oldu.")
                                    }
                                }
                            },
                            enabled = awarenessEntries.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_export_awareness_excel_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Farkındalık Kayıtlarını Excel'e Aktar (${awarenessEntries.size})")
                        }

                        FilledTonalButton(
                            onClick = {
                                val res = AwarenessExcelExporter.exportHabitLogsAndShareCsv(context, habitLogs)
                                scope.launch {
                                    res.onSuccess { file ->
                                        snackbarHostState.showSnackbar("Alışkanlık Excel dosyası hazır: ${file.name}")
                                    }.onFailure {
                                        snackbarHostState.showSnackbar("Dışa aktarma başarısız oldu.")
                                    }
                                }
                            },
                            enabled = habitLogs.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_export_habits_excel_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Alışkanlık & Kimlik Oylarını Excel'e Aktar (${habitLogs.size})")
                        }

                        OutlinedButton(
                            onClick = {
                                val res = AwarenessExcelExporter.exportFullBackupCsv(
                                    context = context,
                                    awarenessEntries = awarenessEntries,
                                    habitLogs = habitLogs
                                )
                                scope.launch {
                                    res.onSuccess { file ->
                                        snackbarHostState.showSnackbar("Tam Excel raporu hazır: ${file.name}")
                                    }.onFailure {
                                        snackbarHostState.showSnackbar("Dışa aktarma başarısız oldu.")
                                    }
                                }
                            },
                            enabled = awarenessEntries.isNotEmpty() || habitLogs.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_export_full_excel_btn")
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tek Dosyada Tam Excel Raporu (${awarenessEntries.size + habitLogs.size} satır)")
                        }
                    }
                }
            }

            // 1b. Telefon Yedekleme & Geri Yukleme (Otomatik + Manuel + Dosyaya Kaydet)
            item(key = "phone_backup") {
                PhoneBackupCard(
                    autoBackupEnabled = prefs.autoBackupEnabled,
                    lastBackupAtMillis = prefs.lastBackupAtMillis,
                    localBackups = localBackups,
                    isBusy = isBackupBusy,
                    onToggleAutoBackup = viewModel::setAutoBackupEnabled,
                    onCreateLocalBackupNow = viewModel::createLocalPhoneBackupNow,
                    onExportToUri = viewModel::exportBackupToPhoneUri,
                    onRestoreFromUri = viewModel::restoreFromPhoneUri,
                    onRestoreFromLocal = viewModel::restoreFromLocalBackup,
                    onDeleteLocal = viewModel::deleteLocalBackup,
                    onShareError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
            }

            // 2. Yuksek Frekansli Simdiki An & Farkindalik Planlayicisi (2, 20 veya 100/gun!)
            item(key = "reminders") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                Text("Şimdiki An Farkındalık Planı", style = MaterialTheme.typography.titleMedium)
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
                                onCheckedChange = { newVal ->
                                    viewModel.updateAwarenessSchedule { it.copy(isEnabled = newVal) }
                                },
                                modifier = Modifier.testTag("settings_reminder_toggle")
                            )
                        }

                        // Hizli Simdiki An Yogunluk Profilleri (2, 8, 20, 50, 100 / gun)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Hızlı Bilinç Yoğunluğu Seç (Tek Dokunuş):",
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
                                        onClick = { viewModel.applyPresencePreset(count) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("preset_presence_$count")
                                    )
                                }
                            }
                        }

                        if (enabled) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = mode == ReminderMode.AWARENESS_INTERVAL,
                                    onClick = { viewModel.updateAwarenessSchedule { it.copy(mode = ReminderMode.AWARENESS_INTERVAL) } },
                                    label = { Text("Dakika Aralıklı") }
                                )
                                FilterChip(
                                    selected = mode == ReminderMode.AWARENESS_RANDOM,
                                    onClick = { viewModel.updateAwarenessSchedule { it.copy(mode = ReminderMode.AWARENESS_RANDOM) } },
                                    label = { Text("Rastgele (1-100)") }
                                )
                                FilterChip(
                                    selected = mode == ReminderMode.AWARENESS_FIXED,
                                    onClick = { viewModel.updateAwarenessSchedule { it.copy(mode = ReminderMode.AWARENESS_FIXED) } },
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
                                                onClick = {
                                                    viewModel.updateAwarenessSchedule { it.copy(intervalMinutes = mins) }
                                                },
                                                label = { Text(if (mins < 60) "$mins dk" else "${mins / 60} sa") }
                                            )
                                        }
                                    }
                                    Slider(
                                        value = intervalMinutes.toFloat(),
                                        onValueChange = { v ->
                                            val snapped = (v.toInt() / 5 * 5).coerceAtLeast(5)
                                            viewModel.updateAwarenessSchedule { it.copy(intervalMinutes = snapped) }
                                        },
                                        valueRange = 5f..240f
                                    )
                                }

                                ReminderMode.AWARENESS_RANDOM -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Günde $randomCount kez rastgele (katmanlı dağılım)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = "Seçilen saat aralığında tüm güne dengeli yayılır; her bildirim sonrası sonraki pencere otomatik zincirlenir.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Slider(
                                        value = randomCount.toFloat(),
                                        onValueChange = { c ->
                                            val count = c.toInt().coerceIn(1, 100)
                                            viewModel.updateAwarenessSchedule {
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
                                    Text(
                                        text = "Seçili sabit saatler (${fixedList.size}):",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        fixedList.forEach { m ->
                                            InputChip(
                                                selected = true,
                                                onClick = { viewModel.removeFixedTimeSlot(m) },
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
                                                    viewModel.addFixedTimeSlot(min)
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

                            // Aktif pencere & sessiz saatler ozeti
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.medium,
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
                                                viewModel.updateAwarenessSchedule {
                                                    it.copy(startMinute = newStart, quietEndMinute = newStart)
                                                }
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
                                                viewModel.updateAwarenessSchedule {
                                                    it.copy(endMinute = newEnd, quietStartMinute = newEnd + 30)
                                                }
                                            },
                                            valueRange = 17f..23f,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Text(
                                        text = "Sessiz Saatler (Rahatsız Etme): ${LocalDayHelper.formatMinuteOfDay(quietStart)} – ${LocalDayHelper.formatMinuteOfDay(quietEnd)}",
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
                                    customPrompt = "Şimdiki ana dön: Şu an ne yapıyorsun, ne hissediyorsun?"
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

            // 3. Gorunum & Tema Studyosu
            item(key = "appearance_studio") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_appearance_section),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tema: ${if (prefs.dynamicColorEnabled) "Dynamic Color" else prefs.colorPalette.displayName} • " +
                                "Düzen: ${prefs.habitLayoutStyle.displayName} • " +
                                "Kart: ${prefs.cardDesignStyle.displayName} • " +
                                "Mod: ${prefs.themePreference.displayLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = { showStudio = true },
                            modifier = Modifier.testTag("settings_open_studio_btn")
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Görünüm & Tema Stüdyosunu Aç")
                        }
                    }
                }
            }

            // 4. Gizlilik & Guvenlik
            item(key = "privacy") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.settings_privacy_section),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ekran Görüntüsünü Engelle", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Hassas düşünce kayıtlarını ekran görüntüsü ve son uygulamalardan gizler.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.screenPrivacyEnabled,
                                onCheckedChange = viewModel::setScreenPrivacy,
                                modifier = Modifier.testTag("settings_flag_secure_switch")
                            )
                        }
                    }
                }
            }

            // 5. Ornek Veriler & Temiz Baslangic
            item(key = "sample_data") {
                SampleDataManagementCard(
                    onLoadSampleData = viewModel::loadSampleDataNow,
                    onRemoveSampleData = viewModel::removeSampleDataNow,
                    onClearAllData = viewModel::clearAllUserDataNow
                )
            }

            // 6. Pil & Bildirim Kontrol Listesi
            item(key = "battery_section") {
                Text(
                    text = stringResource(R.string.settings_battery_section),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                BatteryChecklistCard()
            }

            // 7. Sorumluluk Notu
            item(key = "disclaimer") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.settings_disclaimer_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.settings_disclaimer_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStudio) {
        AppearanceStudioSheet(
            preferences = prefs,
            onSelectLayout = viewModel::setHabitLayoutStyle,
            onSelectPalette = viewModel::setColorPalette,
            onSelectCardStyle = viewModel::setCardDesignStyle,
            onSelectThemeMode = viewModel::setThemePreference,
            onToggleDynamicColor = viewModel::setDynamicColor,
            onDismiss = { showStudio = false }
        )
    }
}

private fun parseHourMinute(raw: String): Int? {
    val parts = raw.trim().split(":", ".")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}
