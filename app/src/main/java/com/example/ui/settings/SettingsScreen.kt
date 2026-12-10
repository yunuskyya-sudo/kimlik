package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ReminderMode
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.domain.export.AwarenessExcelExporter
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.HabitLogExportRow
import com.example.domain.model.LocalDayHelper
import com.example.notification.NotificationHelper
import com.example.ui.components.BatteryChecklistCard
import kotlinx.coroutines.launch

private enum class SettingsSectionTab(val label: String, val testTag: String) {
    THEME("Tema", "settings_tab_theme"),
    ACCOUNT("Hesap", "settings_tab_account"),
    NOTIFICATIONS("Bildirim", "settings_tab_notifications"),
    DATA("Veri", "settings_tab_data")
}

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
    val archivedHabits by viewModel.archivedHabits.collectAsStateWithLifecycle()
    val localBackups by viewModel.localBackups.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(SettingsSectionTab.THEME) }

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
                .widthIn(max = 660.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Ust Baslik + Oturum Durum Rozeti
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tema, oturum, bildirim ve veri merkezi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Hizli Oturum Durum Rozeti (Hesap sekmesine tek dokunusla gider)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (prefs.loginEnabled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            if (prefs.loginEnabled) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { activeTab = SettingsSectionTab.ACCOUNT }
                            .testTag("settings_header_session_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (prefs.loginEnabled) Icons.Rounded.VerifiedUser else Icons.Rounded.Person,
                                contentDescription = null,
                                tint = if (prefs.loginEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (prefs.loginEnabled && prefs.loginUsername.isNotBlank()) {
                                    "@${prefs.loginUsername}"
                                } else {
                                    "Giriş Kur"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (prefs.loginEnabled) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }

            // 4 Sekmeli Profesyonel Ayarlar Gezinme Cubugu
            item(key = "section_tabs") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionTab.entries.forEachIndexed { index, tab ->
                        SegmentedButton(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = SettingsSectionTab.entries.size
                            ),
                            icon = {},
                            modifier = Modifier.testTag(tab.testTag)
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                SettingsSectionTab.THEME -> {
                    item(key = "theme_studio") {
                        SettingsThemeStudioSection(
                            preferences = prefs,
                            onSelectThemeMode = viewModel::setThemePreference,
                            onSelectPalette = viewModel::setColorPalette,
                            onToggleDynamicColor = viewModel::setDynamicColor,
                            onSelectLayout = viewModel::setHabitLayoutStyle,
                            onSelectCardStyle = viewModel::setCardDesignStyle
                        )
                    }
                }

                SettingsSectionTab.ACCOUNT -> {
                    item(key = "account_and_privacy") {
                        AccountAndPrivacySection(
                            loginEnabled = prefs.loginEnabled,
                            loginUsername = prefs.loginUsername,
                            loginPasswordHash = prefs.loginPasswordHash,
                            screenPrivacyEnabled = prefs.screenPrivacyEnabled,
                            onCreateLoginAccount = viewModel::setupLoginAccount,
                            onLogout = viewModel::logoutSession,
                            onChangePassword = viewModel::updateLoginPassword,
                            onDisableLoginAccount = viewModel::disableLoginAccount,
                            onToggleScreenPrivacy = viewModel::setScreenPrivacy
                        )
                    }
                }

                SettingsSectionTab.NOTIFICATIONS -> {
                    item(key = "transition_reminders") {
                        TransitionRemindersCard(
                            enabled1730 = prefs.transition1730Enabled,
                            enabled2230 = prefs.transition2230Enabled,
                            onToggle1730 = viewModel::setTransition1730Enabled,
                            onToggle2230 = viewModel::setTransition2230Enabled,
                            onPermissionDeniedMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }

                    item(key = "awareness_reminders") {
                        AwarenessReminderPlannerCard(
                            schedule = schedule,
                            estimatedDailyCount = estimatedDailyCount,
                            onUpdateSchedule = viewModel::updateAwarenessSchedule,
                            onApplyPresencePreset = viewModel::applyPresencePreset,
                            onAddFixedSlot = viewModel::addFixedTimeSlot,
                            onRemoveFixedSlot = viewModel::removeFixedTimeSlot
                        )
                    }

                    item(key = "battery_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.settings_battery_section),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            BatteryChecklistCard()
                        }
                    }
                }

                SettingsSectionTab.DATA -> {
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

                    item(key = "excel_export") {
                        ExcelExportCard(
                            awarenessEntries = awarenessEntries,
                            habitLogs = habitLogs,
                            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                    }

                    item(key = "archived_habits") {
                        ArchivedHabitsCard(
                            archivedHabits = archivedHabits,
                            onRestoreHabit = viewModel::restoreArchivedHabit
                        )
                    }

                    item(key = "sample_data") {
                        SampleDataManagementCard(
                            onImportPersonalHabits = viewModel::importPersonalHabitsNow,
                            onLoadSampleData = viewModel::loadSampleDataNow,
                            onRemoveSampleData = viewModel::removeSampleDataNow,
                            onClearAllData = viewModel::clearAllUserDataNow
                        )
                    }

                    item(key = "disclaimer") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = RoundedCornerShape(22.dp),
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

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ExcelExportCard(
    awarenessEntries: List<AwarenessEntrySummary>,
    habitLogs: List<HabitLogExportRow>,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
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
                    text = "Excel (CSV) Dışa Aktarma",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "Tüm kayıtların Türkçe karakter destekli (UTF-8 BOM) ve Excel'de sütunları otomatik ayrılacak biçimde dışa aktarılır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = {
                    val res = AwarenessExcelExporter.exportAndShareCsv(context, awarenessEntries, "tum")
                    res.onSuccess { file -> onMessage("Farkındalık Excel dosyası hazır: ${file.name}") }
                        .onFailure { onMessage("Dışa aktarma başarısız oldu.") }
                },
                enabled = awarenessEntries.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_export_awareness_excel_btn")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Farkındalık Kayıtları (${awarenessEntries.size})")
            }

            FilledTonalButton(
                onClick = {
                    val res = AwarenessExcelExporter.exportHabitLogsAndShareCsv(context, habitLogs)
                    res.onSuccess { file -> onMessage("Alışkanlık Excel dosyası hazır: ${file.name}") }
                        .onFailure { onMessage("Dışa aktarma başarısız oldu.") }
                },
                enabled = habitLogs.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_export_habits_excel_btn")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Alışkanlık & Kimlik Oyları (${habitLogs.size})")
            }

            OutlinedButton(
                onClick = {
                    val res = AwarenessExcelExporter.exportFullBackupCsv(
                        context = context,
                        awarenessEntries = awarenessEntries,
                        habitLogs = habitLogs
                    )
                    res.onSuccess { file -> onMessage("Tam Excel raporu hazır: ${file.name}") }
                        .onFailure { onMessage("Dışa aktarma başarısız oldu.") }
                },
                enabled = awarenessEntries.isNotEmpty() || habitLogs.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_export_full_excel_btn")
            ) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tek Dosyada Tam Rapor (${awarenessEntries.size + habitLogs.size} satır)")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AwarenessReminderPlannerCard(
    schedule: ReminderScheduleEntity?,
    estimatedDailyCount: Int,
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

private fun parseHourMinute(raw: String): Int? {
    val parts = raw.trim().split(":", ".")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}
