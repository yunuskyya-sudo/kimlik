package com.example.ui.settings

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.layout.fillMaxHeight
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.diagnostics.CrashReportManager
import com.example.ui.components.BatteryChecklistCard
import com.example.ui.components.rememberPermissionAndSettingsController
import kotlinx.coroutines.launch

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
    modifier: Modifier = Modifier,
    onOpenAppearance: () -> Unit = {}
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
    var activeTab by rememberSaveable(initialTab) { mutableStateOf(initialTab ?: SettingsSectionTab.NOTIFICATIONS) }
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

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val selectSection: (SettingsSectionTab) -> Unit = { section ->
        activeTab = section
        scope.launch { drawerState.close() }
    }
    val openAppearanceFromSidebar: () -> Unit = {
        scope.launch { drawerState.close() }
        onOpenAppearance()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val wide = maxWidth >= 720.dp
    val sidebar: @Composable () -> Unit = {
        SettingsSidebar(
            active = activeTab,
            advancedEnabled = prefs.advancedFeaturesEnabled,
            onSelect = selectSection,
            onOpenAppearance = openAppearanceFromSidebar
        )
    }
    val content: @Composable () -> Unit = {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SettingsTopBar(
            title = activeTab.label,
            showMenu = !wide,
            onMenu = { scope.launch { drawerState.open() } },
            onNavigateBack = onNavigateBack
        )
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
            item(key = "section_intro_${activeTab.name}") {
                Text(
                    text = activeTab.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            when (activeTab) {
                SettingsSectionTab.NOTIFICATIONS -> {
                    item(key = "battery_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SimpleSettingsLabel(
                                title = "Hatırlatmaların zamanında gelsin",
                                subtitle = "Aşağıdakilerin hepsi ✓ olmalı."
                            )
                            BatteryChecklistCard(controller = permissionController)
                        }
                    }
                    item(key = "default_snooze_duration") {
                        DefaultSnoozeDurationCard(
                            defaultSnoozeMinutes = prefs.defaultSnoozeMinutes,
                            onSelectMinutes = viewModel::setDefaultSnoozeMinutes
                        )
                    }
                    if (prefs.advancedFeaturesEnabled) {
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
                    } else {
                        item(key = "notifications_more_hint") {
                            AdvancedHint("Farkındalık hatırlatmaları, geçiş saatleri ve haftalık özet Gelişmiş bölümünden açılabilir.") {
                                selectSection(SettingsSectionTab.THEME)
                            }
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
                        item(key = "sample_data_management") {
                            SampleDataManagementCard(
                                onLoadSampleData = viewModel::loadSampleDataNow,
                                onRemoveSampleData = viewModel::removeSampleDataNow,
                                onClearAllData = viewModel::clearAllUserDataNow
                            )
                        }
                    }
                    item(key = "clear_all_data") {
                        ClearAllDataCard(
                            onClearAllData = viewModel::clearAllUserDataNow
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

                SettingsSectionTab.HABITS -> {
                    item(key = "archived_habits") {
                        ArchivedHabitsCard(
                            archivedHabits = archivedHabits,
                            onRestoreHabit = viewModel::restoreArchivedHabit,
                            onDeleteHabitPermanently = viewModel::deleteArchivedHabitPermanently
                        )
                    }
                    item(key = "level_showcase_entry") {
                        LevelShowcaseEntryCard(onOpenLevelShowcase = onOpenLevelShowcase)
                    }
                }

                SettingsSectionTab.THEME -> {
                    item(key = "advanced_features_toggle") {
                        AdvancedFeaturesCard(
                            enabled = prefs.advancedFeaturesEnabled,
                            onToggle = viewModel::setAdvancedFeaturesEnabled
                        )
                    }
                    if (prefs.advancedFeaturesEnabled) {
                        item(key = "personal_manifesto") {
                            PersonalManifestoCard(
                                manifestoText = prefs.personalManifesto,
                                onSaveManifesto = viewModel::setPersonalManifesto
                            )
                        }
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
                    }
                }

                SettingsSectionTab.ABOUT -> Unit
            }

            if (activeTab == SettingsSectionTab.ABOUT) item(key = "about_and_crash_report") {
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
    }
    if (wide) {
        Row(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .width(280.dp)
                    .fillMaxHeight()
            ) { sidebar() }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Box(modifier = Modifier.weight(1f)) { content() }
        }
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(modifier = Modifier.width(300.dp)) { sidebar() }
            }
        ) { content() }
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
