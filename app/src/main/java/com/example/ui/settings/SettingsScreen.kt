package com.example.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TextButton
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
import com.example.domain.diagnostics.CrashReportManager
import com.example.domain.model.LocalDayHelper
import com.example.notification.NotificationHelper
import com.example.ui.components.BatteryChecklistCard
import com.example.ui.components.rememberPermissionAndSettingsController
import kotlinx.coroutines.launch

enum class SettingsSectionTab(val label: String, val testTag: String) {
    THEME("Tema", "settings_tab_theme"),
    ACCOUNT("Hesap", "settings_tab_account"),
    NOTIFICATIONS("Bildirim", "settings_tab_notifications"),
    DATA("Veri", "settings_tab_data")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenAllDataHub: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenWeeklySummary: () -> Unit = {},
    onOpenLevelShowcase: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null,
    initialTab: SettingsSectionTab? = null,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val schedule by viewModel.awarenessSchedule.collectAsStateWithLifecycle()
    val estimatedDailyCount by viewModel.estimatedDailyCount.collectAsStateWithLifecycle()
    val awarenessEntries by viewModel.allAwarenessEntries.collectAsStateWithLifecycle()
    val habitLogs by viewModel.allHabitLogs.collectAsStateWithLifecycle()
    val personalNotes by viewModel.allPersonalNotes.collectAsStateWithLifecycle()
    val reflections by viewModel.allReflections.collectAsStateWithLifecycle()
    val archivedHabits by viewModel.archivedHabits.collectAsStateWithLifecycle()
    val localImportFiles by viewModel.localImportFiles.collectAsStateWithLifecycle()
    val localBackups by viewModel.localBackups.collectAsStateWithLifecycle()
    val importMergeMode by viewModel.importMergeMode.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var activeTab by rememberSaveable(initialTab) { mutableStateOf(initialTab ?: SettingsSectionTab.THEME) }
    var showImportHubSheet by remember { mutableStateOf(false) }
    var pickerUnavailableReason by remember { mutableStateOf<String?>(null) }
    var crashReportRefreshKey by remember { mutableStateOf(0) }
    val latestCrashReport = remember(crashReportRefreshKey) { CrashReportManager.readCrashReport(context) }

    // Ekran seviyesinde (LazyColumn disinda) tek bir bildirim izni ve sistem ayarlari denetleyicisi:
    val permissionController = rememberPermissionAndSettingsController(
        onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
    )

    // 3 kademeli guvenli dosya secici (LazyColumn disinda ust seviyede kayitli):
    // 1. OpenDocument -> 2. GetContent -> 3. StartActivityForResult (Intent.createChooser)
    val openImportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            showImportHubSheet = false
            pickerUnavailableReason = null
            viewModel.importExcelFromUri(uri)
        }
    }
    val openImportGetContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            showImportHubSheet = false
            pickerUnavailableReason = null
            viewModel.importExcelFromUri(uri)
        }
    }
    val openImportChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = SafeFilePickerHelper.extractUriFromResult(result.data)
        if (uri != null) {
            showImportHubSheet = false
            pickerUnavailableReason = null
            viewModel.importExcelFromUri(uri)
        }
    }
    val saveTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.saveSampleExcelTemplateToUri(uri)
    }

    val launchSafeImportPicker: () -> Unit = {
        val errorMsg = SafeFilePickerHelper.launchThreeStepPicker(
            openDocumentLauncher = { openImportDocumentLauncher.launch(arrayOf("*/*")) },
            getContentLauncher = { openImportGetContentLauncher.launch("*/*") },
            chooserLauncher = {
                openImportChooserLauncher.launch(SafeFilePickerHelper.buildChooserIntent("Dosya seç"))
            },
            sourceName = "SettingsScreen"
        )
        if (errorMsg != null) {
            pickerUnavailableReason = errorMsg
            viewModel.refreshLocalImportFiles()
            showImportHubSheet = true
            scope.launch { snackbarHostState.showSnackbar(errorMsg) }
        }
    }

    val openImportHub: () -> Unit = {
        pickerUnavailableReason = null
        viewModel.refreshLocalImportFiles()
        showImportHubSheet = true
    }

    val launchSafeSaveTemplate: () -> Unit = {
        val saveErr = runCatching {
            com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
            saveTemplateLauncher.launch(
                com.example.domain.export.UnifiedExcelManager.suggestedTemplateFileName()
            )
        }.exceptionOrNull()
        if (saveErr != null) {
            android.util.Log.e(
                SafeFilePickerHelper.LOG_TAG,
                "[SettingsScreen] CreateDocument basarisiz: ${saveErr.javaClass.simpleName}: ${saveErr.message}",
                saveErr
            )
            viewModel.exportSampleExcelTemplate(context)
        }
    }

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
                .widthIn(max = 660.dp)
                .testTag("settings_lazy_list"),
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
                    if (onNavigateBack != null) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("settings_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Geri dön"
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (prefs.advancedFeaturesEnabled) "Tüm ayarlar" else "Görünüm, bildirimler, yedek ve güvenlik",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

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
                                text = if (prefs.loginEnabled) "Kilit Açık" else "Kilit Kapalı",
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

            if (!prefs.advancedFeaturesEnabled) {
                // SADE AYARLAR: tek sayfa, dort net bolum. Diger her sey "Gelismis ozellikler" altinda.
                item(key = "simple_label_appearance") { SimpleSettingsLabel("Görünüm") }
                item(key = "theme_studio") {
                    SettingsThemeStudioSection(
                        preferences = prefs,
                        onSelectThemeMode = viewModel::setThemePreference,
                        onSelectPalette = viewModel::setColorPalette,
                        onToggleDynamicColor = viewModel::setDynamicColor,
                        onSelectLayout = viewModel::setHabitLayoutStyle,
                        onSelectCardStyle = viewModel::setCardDesignStyle,
                        onSelectVisualStyle = viewModel::setHabitVisualStyle
                    )
                }

                item(key = "simple_label_notifications") {
                    SimpleSettingsLabel(
                        title = "Bildirimler",
                        subtitle = "Hatırlatmaların zamanında gelmesi için aşağıdakilerin hepsi ✓ olmalı."
                    )
                }
                item(key = "battery_section") {
                    BatteryChecklistCard(controller = permissionController)
                }
                item(key = "default_snooze_duration") {
                    DefaultSnoozeDurationCard(
                        defaultSnoozeMinutes = prefs.defaultSnoozeMinutes,
                        onSelectMinutes = viewModel::setDefaultSnoozeMinutes
                    )
                }

                item(key = "simple_label_data") {
                    SimpleSettingsLabel(
                        title = "Yedek ve veri",
                        subtitle = "Verilerin yalnızca bu telefonda durur. Düzenli yedek al."
                    )
                }
                item(key = "phone_backup_card") {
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
                item(key = "archive_device_migration") {
                    ArchiveDeviceMigrationCard(
                        totalRecords = habitLogs.size + personalNotes.size + reflections.size + awarenessEntries.size,
                        isBusy = isBackupBusy,
                        mergeMode = importMergeMode,
                        onExportAll = { viewModel.exportAllDataToExcel(context) },
                        onOpenImportHub = openImportHub,
                        onPickSaveTemplate = launchSafeSaveTemplate
                    )
                }
                if (archivedHabits.isNotEmpty()) {
                    item(key = "archived_habits") {
                        ArchivedHabitsCard(
                            archivedHabits = archivedHabits,
                            onRestoreHabit = viewModel::restoreArchivedHabit,
                            onDeleteHabitPermanently = viewModel::deleteArchivedHabitPermanently
                        )
                    }
                }

                item(key = "simple_label_security") { SimpleSettingsLabel("Güvenlik") }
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
                        onToggleScreenPrivacy = viewModel::setScreenPrivacy,
                        biometricUnlockEnabled = prefs.biometricUnlockEnabled,
                        onToggleBiometricUnlock = viewModel::setBiometricUnlockEnabled,
                        isLegacyPasswordLock = prefs.isLegacyPasswordLock,
                        legacyLockPromptDismissed = prefs.legacyLockPromptDismissed,
                        lockPinHash = prefs.lockPinHash,
                        onSetupPinLock = viewModel::setupPinLock,
                        onEnableBiometricLockOnly = viewModel::enableBiometricLockOnly,
                        onDismissLegacyPrompt = viewModel::dismissLegacyLockPrompt
                    )
                }

                item(key = "simple_label_more") {
                    SimpleSettingsLabel(
                        title = "Daha fazlası",
                        subtitle = "Renk paletleri, farkındalık hatırlatmaları, kart düzenleri ve diğer araçlar."
                    )
                }
                item(key = "advanced_features_toggle") {
                    AdvancedFeaturesCard(
                        enabled = prefs.advancedFeaturesEnabled,
                        onToggle = viewModel::setAdvancedFeaturesEnabled
                    )
                }
            } else {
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
                                onSelectCardStyle = viewModel::setCardDesignStyle,
                                onSelectVisualStyle = viewModel::setHabitVisualStyle
                            )
                        }

                        item(key = "level_showcase_entry") {
                            LevelShowcaseEntryCard(onOpenLevelShowcase = onOpenLevelShowcase)
                        }

                        item(key = "advanced_features_toggle") {
                            AdvancedFeaturesCard(
                                enabled = prefs.advancedFeaturesEnabled,
                                onToggle = viewModel::setAdvancedFeaturesEnabled
                            )
                        }
                    }

                    SettingsSectionTab.ACCOUNT -> {
                        item(key = "personal_manifesto") {
                            PersonalManifestoCard(
                                manifestoText = prefs.personalManifesto,
                                onSaveManifesto = viewModel::setPersonalManifesto
                            )
                        }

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
                                onToggleScreenPrivacy = viewModel::setScreenPrivacy,
                                biometricUnlockEnabled = prefs.biometricUnlockEnabled,
                                onToggleBiometricUnlock = viewModel::setBiometricUnlockEnabled,
                                isLegacyPasswordLock = prefs.isLegacyPasswordLock,
                                legacyLockPromptDismissed = prefs.legacyLockPromptDismissed,
                                lockPinHash = prefs.lockPinHash,
                                onSetupPinLock = viewModel::setupPinLock,
                                onEnableBiometricLockOnly = viewModel::enableBiometricLockOnly,
                                onDismissLegacyPrompt = viewModel::dismissLegacyLockPrompt
                            )
                        }
                    }

                    SettingsSectionTab.NOTIFICATIONS -> {
                        item(key = "motivation_and_ethical_notifications") {
                            MotivationAndEthicalNotificationsCard(
                                celebrationsEnabled = prefs.celebrationsEnabled,
                                weeklySummaryEnabled = prefs.weeklySummaryEnabled,
                                smartEveningEnabled = prefs.smartEveningReminderEnabled,
                                smartEveningMinute = prefs.smartEveningReminderMinute,
                                onToggleCelebrations = viewModel::setCelebrationsEnabled,
                                onToggleWeeklySummary = viewModel::setWeeklySummaryEnabled,
                                onToggleSmartEvening = viewModel::setSmartEveningReminderEnabled,
                                onSelectSmartEveningMinute = viewModel::setSmartEveningReminderMinute,
                                onOpenWeeklySummary = onOpenWeeklySummary
                            )
                        }

                        item(key = "default_snooze_duration") {
                            DefaultSnoozeDurationCard(
                                defaultSnoozeMinutes = prefs.defaultSnoozeMinutes,
                                onSelectMinutes = viewModel::setDefaultSnoozeMinutes
                            )
                        }

                        item(key = "persistent_sound_notifications") {
                            PersistentSoundNotificationsCard(
                                enabled = prefs.persistentRepeatNotificationsEnabled,
                                repeatIntervalMinutes = prefs.notificationRepeatIntervalMinutes,
                                onToggleEnabled = viewModel::setPersistentRepeatNotificationsEnabled,
                                onSelectInterval = viewModel::setNotificationRepeatIntervalMinutes,
                                onSendTest = { viewModel.triggerPersistentTestNotification(context) },
                                onRequestNotificationPermission = { onGranted ->
                                    permissionController.requestNotificationPermission(onGranted)
                                }
                            )
                        }

                        item(key = "transition_reminders") {
                            TransitionRemindersCard(
                                enabled1730 = prefs.transition1730Enabled,
                                enabled2230 = prefs.transition2230Enabled,
                                onToggle1730 = viewModel::setTransition1730Enabled,
                                onToggle2230 = viewModel::setTransition2230Enabled,
                                onRequestNotificationPermission = { onGranted ->
                                    permissionController.requestNotificationPermission(onGranted)
                                }
                            )
                        }

                        item(key = "awareness_reminders") {
                            AwarenessReminderPlannerCard(
                                schedule = schedule,
                                estimatedDailyCount = estimatedDailyCount,
                                persistentEnabled = prefs.persistentRepeatNotificationsEnabled,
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
                                BatteryChecklistCard(controller = permissionController)
                            }
                        }
                    }

                    SettingsSectionTab.DATA -> {
                        item(key = "phone_backup_card") {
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

                        item(key = "archive_device_migration") {
                            ArchiveDeviceMigrationCard(
                                totalRecords = habitLogs.size + personalNotes.size + reflections.size + awarenessEntries.size,
                                isBusy = isBackupBusy,
                                mergeMode = importMergeMode,
                                onExportAll = { viewModel.exportAllDataToExcel(context) },
                                onOpenImportHub = openImportHub,
                                onPickSaveTemplate = launchSafeSaveTemplate
                            )
                        }

                        item(key = "sample_data_management") {
                            SampleDataManagementCard(
                                onLoadSampleData = viewModel::loadSampleDataNow,
                                onRemoveSampleData = viewModel::removeSampleDataNow,
                                onClearAllData = viewModel::clearAllUserDataNow
                            )
                        }

                        if (prefs.advancedFeaturesEnabled) {
                            item(key = "unified_data_viewer") {
                                UnifiedDataHubCard(
                                    habitLogsCount = habitLogs.size,
                                    notesCount = personalNotes.size + reflections.size,
                                    awarenessCount = awarenessEntries.size,
                                    onOpenAllDataHub = onOpenAllDataHub,
                                    onOpenInsights = onOpenInsights
                                )
                            }
                        }

                        item(key = "archived_habits") {
                            ArchivedHabitsCard(
                                archivedHabits = archivedHabits,
                                onRestoreHabit = viewModel::restoreArchivedHabit,
                                onDeleteHabitPermanently = viewModel::deleteArchivedHabitPermanently
                            )
                        }

                        item(key = "clear_all_data") {
                            ClearAllDataCard(
                                onClearAllData = viewModel::clearAllUserDataNow
                            )
                        }

                    }
                }
            }

            item(key = "about_and_crash_report") {
                AboutAndCrashReportCard(
                    crashReportText = latestCrashReport,
                    onCopyReport = { report ->
                        val clipboard = context.applicationContext
                            .getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Kimlik & İz Hata Raporu", report))
                        scope.launch { snackbarHostState.showSnackbar("Hata raporu panoya kopyalandı.") }
                    },
                    onShareReport = { report ->
                        CrashReportManager.launchShareReport(context, report)
                            .onFailure { err ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Paylaşım başlatılamadı: ${err.javaClass.simpleName}"
                                    )
                                }
                            }
                    },
                    onClearReport = {
                        CrashReportManager.clearCrashReport(context)
                        crashReportRefreshKey++
                        scope.launch { snackbarHostState.showSnackbar("Son hata raporu temizlendi.") }
                    }
                )
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showImportHubSheet) {
        DataImportHubSheet(
            isBusy = isBackupBusy,
            localFiles = localImportFiles,
            pickerUnavailableReason = pickerUnavailableReason,
            mergeMode = importMergeMode,
            onSelectMergeMode = viewModel::setImportMergeMode,
            onPickSystemFile = launchSafeImportPicker,
            onImportRawText = viewModel::importRawPastedText,
            onImportLocalFile = viewModel::importLocalFile,
            onDismiss = { showImportHubSheet = false }
        )
    }
}

@Composable
private fun AdvancedFeaturesCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_advanced_features_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Gelişmiş Özellikler",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Renk paletleri, kart düzenleri, Plan & Hedefler, yıllık ısı haritası, çapraz grafikler, arama ve odak sayacını gösterir. Kapatınca hiçbir veri silinmez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("settings_advanced_features_switch")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DefaultSnoozeDurationCard(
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
private fun PersistentSoundNotificationsCard(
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
private fun MotivationAndEthicalNotificationsCard(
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

@Composable
private fun UnifiedDataHubCard(
    habitLogsCount: Int,
    notesCount: Int,
    awarenessCount: Int,
    onOpenAllDataHub: () -> Unit,
    onOpenInsights: () -> Unit
) {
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tüm Verilerim (Tek Ekran)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$habitLogsCount alışkanlık · $notesCount not · $awarenessCount farkındalık kaydı",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onOpenAllDataHub,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_open_all_data_btn")
            ) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tüm Verilerimi Gör")
            }
            OutlinedButton(
                onClick = onOpenInsights,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_open_insights_btn")
            ) {
                Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Haftalık Rapor & Analizler")
            }
        }
    }
}

@Composable
private fun ArchiveDeviceMigrationCard(
    totalRecords: Int,
    isBusy: Boolean,
    mergeMode: com.example.domain.export.ImportMergeMode,
    onExportAll: () -> Unit,
    onOpenImportHub: () -> Unit,
    onPickSaveTemplate: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_archive_migration_card")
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
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Arşiv / Cihaz Taşıma (CSV & JSON)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "Günlük kullanımda dosya gerekmez. Arşivlemek veya yeni cihaza geçmek için tüm verilerini CSV olarak dışa aktarabilir ya da içe aktarabilirsin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onExportAll,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_export_all_data_btn")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (totalRecords > 0) "Tüm Verileri CSV Dışa Aktar ($totalRecords kayıt)"
                    else "Tüm Verileri CSV Dışa Aktar"
                )
            }

            FilledTonalButton(
                onClick = onOpenImportHub,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_import_excel_btn")
            ) {
                val modeLabel = if (mergeMode == com.example.domain.export.ImportMergeMode.ADD_SKIP_EXISTING) {
                    "Ekle (Atla)"
                } else {
                    "Değiştir (Yedekle)"
                }
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isBusy) "Veriler Yükleniyor..." else "CSV / JSON Veri Yükle · $modeLabel")
            }

            TextButton(
                onClick = onPickSaveTemplate,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_download_excel_template_btn")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Örnek CSV Şablonu İndir")
            }
        }
    }
}

@Composable
private fun ClearAllDataCard(
    onClearAllData: () -> Unit
) {
    var showConfirm by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Verileri Sıfırla",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Tüm alışkanlıkları, notları ve farkındalık kayıtlarını kalıcı olarak temizler.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { showConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_clear_all_data_btn")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tüm Verileri Sıfırla")
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Tüm Veriler Silinsin mi?") },
            text = { Text("Alışkanlıklar, günlük kayıtlar, notlar ve farkındalık geçmişi kalıcı olarak silinir. Önce Excel olarak dışa aktarman önerilir.") },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirm = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_clear_all_data_btn")
                ) {
                    Text("Evet, Sıfırla")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AwarenessReminderPlannerCard(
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

@Composable
private fun LevelShowcaseEntryCard(
    onOpenLevelShowcase: () -> Unit
) {
    Card(
        onClick = onOpenLevelShowcase,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_open_level_showcase_btn")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Seviye Vitrini",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Tüm alışkanlık seviyelerini, kimlik evrelerini ve animasyonları örnek veriyle dene",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Seviye Vitrini ekranını aç",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AboutAndCrashReportCard(
    crashReportText: String?,
    onCopyReport: (String) -> Unit,
    onShareReport: (String) -> Unit,
    onClearReport: () -> Unit
) {
    var showCrashDialog by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_about_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Hakkında",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Surface(
                onClick = { showCrashDialog = true },
                shape = RoundedCornerShape(14.dp),
                color = if (crashReportText != null) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    if (crashReportText != null) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_last_crash_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        tint = if (crashReportText != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Son hata raporu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (crashReportText != null) {
                                "Kayıtlı çökme raporu var · Görüntülemek için dokun"
                            } else {
                                "Kayıtlı hata yok"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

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

    if (showCrashDialog) {
        AlertDialog(
            onDismissRequest = { showCrashDialog = false },
            title = { Text("Son hata raporu") },
            text = {
                if (crashReportText == null) {
                    Text(
                        text = "Kayıtlı bir çökme raporu bulunmuyor.",
                        modifier = Modifier.testTag("crash_report_empty_text")
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp, max = 200.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = crashReportText,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.testTag("crash_report_content_text")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onCopyReport(crashReportText) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crash_report_copy_btn")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Kopyala")
                            }
                            OutlinedButton(
                                onClick = { onShareReport(crashReportText) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crash_report_share_btn")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Paylaş")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (crashReportText != null) {
                    TextButton(
                        onClick = {
                            onClearReport()
                            showCrashDialog = false
                        },
                        modifier = Modifier.testTag("crash_report_clear_btn")
                    ) {
                        Text("Temizle", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCrashDialog = false },
                    modifier = Modifier.testTag("crash_report_close_btn")
                ) {
                    Text("Kapat")
                }
            }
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


@Composable
private fun SimpleSettingsLabel(title: String, subtitle: String? = null) {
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
