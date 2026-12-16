package com.example

import android.app.Application
import com.example.data.local.DefaultCatalogSeeder
import com.example.data.local.KimlikIzDatabase
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.AwarenessRepositoryImpl
import com.example.data.repository.HabitRepositoryImpl
import com.example.data.repository.PlanAndInsightsRepository
import com.example.data.repository.ReminderRepositoryImpl
import com.example.domain.repository.AwarenessRepository
import com.example.domain.repository.HabitRepository
import com.example.domain.repository.ReminderRepository
import com.example.notification.NotificationHelper
import com.example.notification.ReminderScheduler
import com.example.notification.RescheduleRemindersWorker
import com.example.widget.HabitWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(private val application: Application) {
    val database: KimlikIzDatabase by lazy { KimlikIzDatabase.getInstance(application) }
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(application) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(application) }

    private val triggerReschedule: () -> Unit = {
        RescheduleRemindersWorker.enqueueImmediate(application)
    }

    private val triggerWidgetUpdate: () -> Unit = {
        HabitWidgetUpdater.requestUpdate(application)
    }

    val habitRepository: HabitRepository by lazy {
        HabitRepositoryImpl(
            habitDao = database.habitDao(),
            reminderDao = database.reminderDao(),
            onRescheduleRequested = triggerReschedule,
            onHabitsChanged = triggerWidgetUpdate,
            onHabitLogged = { habitId ->
                NotificationHelper.cancelHabitReminderAndRepeat(application, habitId)
            }
        )
    }

    val awarenessRepository: AwarenessRepository by lazy {
        AwarenessRepositoryImpl(
            awarenessDao = database.awarenessDao(),
            habitDao = database.habitDao(),
            onAwarenessLogged = {
                NotificationHelper.cancelAwarenessReminderAndRepeat(application)
            }
        )
    }

    val reminderRepository: ReminderRepository by lazy {
        ReminderRepositoryImpl(
            reminderDao = database.reminderDao(),
            onRescheduleRequested = triggerReschedule
        )
    }

    val planAndInsightsRepository: PlanAndInsightsRepository by lazy {
        PlanAndInsightsRepository(
            planAndReviewDao = database.planAndReviewDao(),
            habitDao = database.habitDao(),
            awarenessDao = database.awarenessDao(),
            preferencesStore = preferencesStore,
            onHabitsChanged = triggerWidgetUpdate
        )
    }

    suspend fun loadSampleData(onlyIfEmpty: Boolean = false): Boolean {
        val seeded = com.example.data.local.SampleDataSeeder.seedSampleData(database, onlyIfEmpty)
        preferencesStore.setInitialSampleHandled(true)
        return seeded
    }

    suspend fun removeOnlySampleData(): com.example.data.local.SampleDataSeeder.SampleRemovalResult {
        preferencesStore.setInitialSampleHandled(true)
        val result = com.example.data.local.SampleDataSeeder.removeOnlySampleData(database)
        triggerReschedule()
        return result
    }

    suspend fun clearAllUserData() {
        preferencesStore.setInitialSampleHandled(true)
        com.example.data.local.SampleDataSeeder.clearAllUserData(database)
        triggerReschedule()
    }

    suspend fun importExcelFromUri(
        uri: android.net.Uri,
        mergeMode: com.example.domain.export.ImportMergeMode = com.example.domain.export.ImportMergeMode.ADD_SKIP_EXISTING
    ): Result<com.example.domain.export.ExcelImportSummary> {
        if (mergeMode == com.example.domain.export.ImportMergeMode.REPLACE_WITH_BACKUP) {
            val backupRes = createLocalPhoneBackup(isAutomatic = false)
            if (backupRes.isFailure) {
                return Result.failure(
                    backupRes.exceptionOrNull()
                        ?: IllegalStateException("Değiştirme öncesi otomatik yedek oluşturulamadı.")
                )
            }
        }

        val jsonHandled = runCatching {
            val bytes = com.example.domain.export.UnifiedExcelManager.readUriBytesSafely(application, uri)
            if (com.example.domain.export.UnifiedExcelManager.looksLikeJsonBackup(bytes)) {
                val restored = com.example.domain.backup.LocalPhoneBackupManager.restoreFromUri(
                    context = application,
                    uri = uri,
                    database = database,
                    preferencesStore = preferencesStore
                )
                restored.map { summary ->
                    com.example.domain.export.ExcelImportSummary(
                        habitsImported = summary.habitsCount,
                        logsImported = summary.habitLogsCount,
                        notesImported = 0,
                        awarenessImported = summary.awarenessCount
                    )
                }
            } else {
                null
            }
        }.getOrNull()

        val result = jsonHandled ?: com.example.domain.export.UnifiedExcelManager.importFromUri(
            context = application,
            uri = uri,
            database = database,
            mergeMode = mergeMode
        )
        if (result.isSuccess) {
            runCatching { triggerWidgetUpdate() }
            runCatching { triggerReschedule() }
        }
        return result
    }

    suspend fun importFromRawText(
        rawText: String,
        mergeMode: com.example.domain.export.ImportMergeMode = com.example.domain.export.ImportMergeMode.ADD_SKIP_EXISTING
    ): Result<com.example.domain.export.ExcelImportSummary> {
        val trimmed = rawText.removePrefix("\uFEFF").trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Yüklenecek veri metni boş."))
        }
        if (mergeMode == com.example.domain.export.ImportMergeMode.REPLACE_WITH_BACKUP) {
            val backupRes = createLocalPhoneBackup(isAutomatic = false)
            if (backupRes.isFailure) {
                return Result.failure(
                    backupRes.exceptionOrNull()
                        ?: IllegalStateException("Değiştirme öncesi otomatik yedek oluşturulamadı.")
                )
            }
        }
        val bytes = trimmed.toByteArray(Charsets.UTF_8)
        val result = if (com.example.domain.export.UnifiedExcelManager.looksLikeJsonBackup(bytes)) {
            com.example.domain.backup.LocalPhoneBackupManager.restoreFromJsonText(
                context = application,
                jsonText = trimmed,
                database = database,
                preferencesStore = preferencesStore
            ).map { summary ->
                com.example.domain.export.ExcelImportSummary(
                    habitsImported = summary.habitsCount,
                    logsImported = summary.habitLogsCount,
                    notesImported = 0,
                    awarenessImported = summary.awarenessCount
                )
            }
        } else {
            runCatching {
                com.example.domain.export.UnifiedExcelManager.importFromCsvText(
                    database = database,
                    csvText = trimmed,
                    mergeMode = mergeMode
                )
            }
        }
        if (result.isSuccess) {
            runCatching { triggerWidgetUpdate() }
            runCatching { triggerReschedule() }
        }
        return result
    }

    suspend fun importFromLocalFile(
        file: java.io.File,
        mergeMode: com.example.domain.export.ImportMergeMode = com.example.domain.export.ImportMergeMode.ADD_SKIP_EXISTING
    ): Result<com.example.domain.export.ExcelImportSummary> {
        if (mergeMode == com.example.domain.export.ImportMergeMode.REPLACE_WITH_BACKUP) {
            val backupRes = createLocalPhoneBackup(isAutomatic = false)
            if (backupRes.isFailure) {
                return Result.failure(
                    backupRes.exceptionOrNull()
                        ?: IllegalStateException("Değiştirme öncesi otomatik yedek oluşturulamadı.")
                )
            }
        }
        val jsonHandled = runCatching {
            val bytes = file.readBytes()
            if (com.example.domain.export.UnifiedExcelManager.looksLikeJsonBackup(bytes)) {
                com.example.domain.backup.LocalPhoneBackupManager.restoreFromFile(
                    context = application,
                    filePath = file.absolutePath,
                    database = database,
                    preferencesStore = preferencesStore
                ).map { summary ->
                    com.example.domain.export.ExcelImportSummary(
                        habitsImported = summary.habitsCount,
                        logsImported = summary.habitLogsCount,
                        notesImported = 0,
                        awarenessImported = summary.awarenessCount
                    )
                }
            } else {
                null
            }
        }.getOrNull()

        val result = jsonHandled ?: com.example.domain.export.UnifiedExcelManager.importFromFile(
            file = file,
            database = database,
            mergeMode = mergeMode
        )
        if (result.isSuccess) {
            runCatching { triggerWidgetUpdate() }
            runCatching { triggerReschedule() }
        }
        return result
    }

    fun listLocalImportableFiles(): List<com.example.domain.export.LocalImportableFile> {
        return com.example.domain.export.UnifiedExcelManager.listLocalImportableFiles(application)
    }

    suspend fun exportAllDataExcelShare(
        context: android.content.Context,
        awarenessEntries: List<com.example.domain.model.AwarenessEntrySummary>
    ): Result<java.io.File> {
        return com.example.domain.export.UnifiedExcelManager.exportAllAndShareCsv(
            context = context,
            database = database,
            awarenessEntries = awarenessEntries
        )
    }

    fun exportSampleExcelTemplateShare(
        context: android.content.Context
    ): Result<java.io.File> {
        return com.example.domain.export.UnifiedExcelManager.exportSampleTemplateAndShare(context)
    }

    suspend fun writeSampleExcelTemplateToUri(
        uri: android.net.Uri
    ): Result<Unit> {
        return com.example.domain.export.UnifiedExcelManager.writeSampleTemplateToUri(
            context = application,
            uri = uri
        )
    }

    suspend fun createLocalPhoneBackup(isAutomatic: Boolean = false): Result<com.example.domain.backup.LocalBackupInfo> {
        return com.example.domain.backup.LocalPhoneBackupManager.createLocalPhoneBackup(
            context = application,
            database = database,
            preferencesStore = preferencesStore,
            isAutomatic = isAutomatic
        )
    }

    suspend fun writeBackupToUri(uri: android.net.Uri): Result<Unit> {
        return com.example.domain.backup.LocalPhoneBackupManager.writeBackupToUri(
            context = application,
            uri = uri,
            database = database,
            preferencesStore = preferencesStore
        )
    }

    suspend fun listLocalPhoneBackups(): List<com.example.domain.backup.LocalBackupInfo> {
        return com.example.domain.backup.LocalPhoneBackupManager.listLocalBackups(application)
    }

    suspend fun restoreFromLocalBackupFile(filePath: String): Result<com.example.domain.backup.RestoreSummary> {
        return com.example.domain.backup.LocalPhoneBackupManager.restoreFromFile(
            context = application,
            filePath = filePath,
            database = database,
            preferencesStore = preferencesStore
        )
    }

    suspend fun restoreFromBackupUri(uri: android.net.Uri): Result<com.example.domain.backup.RestoreSummary> {
        return com.example.domain.backup.LocalPhoneBackupManager.restoreFromUri(
            context = application,
            uri = uri,
            database = database,
            preferencesStore = preferencesStore
        )
    }

    suspend fun deleteLocalBackupFile(filePath: String): Boolean {
        return com.example.domain.backup.LocalPhoneBackupManager.deleteLocalBackup(filePath)
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        if (enabled) {
            com.example.domain.backup.AutoLocalBackupWorker.ensureDailyPeriodic(application)
        } else {
            com.example.domain.backup.AutoLocalBackupWorker.cancelPeriodic(application)
        }
    }
}

class KimlikIzApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        com.example.domain.diagnostics.CrashReportManager.install(this)
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        RescheduleRemindersWorker.ensureDailyPeriodic(this)
        appScope.launch {
            DefaultCatalogSeeder.seedIfNeeded(container.database)
            val prefs = container.preferencesStore.preferencesFlow.first()
            if (prefs.autoBackupEnabled) {
                com.example.domain.backup.AutoLocalBackupWorker.ensureDailyPeriodic(this@KimlikIzApplication)
            }
        }
    }
}
