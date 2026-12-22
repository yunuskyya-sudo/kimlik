package com.example.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.ReminderMode
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitLayoutStyle
import com.example.data.preferences.HabitVisualStyle
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserPreferences
import com.example.domain.backup.LocalBackupInfo
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.HabitLogExportRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val preferencesStore = container.preferencesStore
    private val reminderRepository = container.reminderRepository
    private val reminderScheduler = container.reminderScheduler

    val preferences: StateFlow<UserPreferences> = preferencesStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val awarenessSchedule: StateFlow<ReminderScheduleEntity?> = reminderRepository.observePrimaryAwarenessSchedule()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val estimatedDailyCount: StateFlow<Int> = awarenessSchedule
        .map { schedule -> if (schedule != null) reminderScheduler.estimateDailyAwarenessCount(schedule) else 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Sinirsiz tum farkindalik kayitlari (Excel disari aktarim icin)
    val allAwarenessEntries: StateFlow<List<AwarenessEntrySummary>> = container.awarenessRepository.observeAllEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tum aliskanlik ve kimlik oyu gecmisi (Tek buton veri goruntuleyici + Excel)
    val allHabitLogs: StateFlow<List<HabitLogExportRow>> = container.habitRepository.observeAllHabitLogsForExport()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tum kisisel notlar (Tek buton veri goruntuleyici + Excel)
    val allPersonalNotes: StateFlow<List<PersonalNoteEntity>> = container.planAndInsightsRepository.observeAllNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tum gun sonu yansima notlari
    val allReflections: StateFlow<List<ReflectionNoteEntity>> = container.awarenessRepository.observeRecentReflections(365)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Arsivlenmis aliskanliklar (Geri Alma ekrani icin)
    val archivedHabits: StateFlow<List<HabitEntity>> = container.habitRepository.observeArchivedHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _localBackups = MutableStateFlow<List<LocalBackupInfo>>(emptyList())
    val localBackups: StateFlow<List<LocalBackupInfo>> = _localBackups.asStateFlow()

    private val _localImportFiles = MutableStateFlow<List<com.example.domain.export.LocalImportableFile>>(emptyList())
    val localImportFiles: StateFlow<List<com.example.domain.export.LocalImportableFile>> = _localImportFiles.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    private val _importMergeMode = MutableStateFlow(com.example.domain.export.ImportMergeMode.ADD_SKIP_EXISTING)
    val importMergeMode: StateFlow<com.example.domain.export.ImportMergeMode> = _importMergeMode.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        refreshLocalBackups()
        refreshLocalImportFiles()
    }

    fun setImportMergeMode(mode: com.example.domain.export.ImportMergeMode) {
        _importMergeMode.value = mode
    }

    fun refreshLocalBackups() {
        viewModelScope.launch {
            _localBackups.value = container.listLocalPhoneBackups()
        }
    }

    fun refreshLocalImportFiles() {
        viewModelScope.launch {
            _localImportFiles.value = container.listLocalImportableFiles()
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { preferencesStore.setThemePreference(pref) }
    }

    fun setColorPalette(palette: AppColorPalette) {
        viewModelScope.launch { preferencesStore.setColorPalette(palette) }
    }

    fun setHabitLayoutStyle(style: HabitLayoutStyle) {
        viewModelScope.launch { preferencesStore.setHabitLayoutStyle(style) }
    }

    fun setCardDesignStyle(style: CardDesignStyle) {
        viewModelScope.launch { preferencesStore.setCardDesignStyle(style) }
    }

    fun setTodayCardStyle(style: com.example.data.preferences.TodayCardStyle) {
        viewModelScope.launch { preferencesStore.setTodayCardStyle(style) }
    }

    fun setLevelEffects(mode: com.example.data.preferences.LevelEffectsMode) {
        viewModelScope.launch { preferencesStore.setLevelEffects(mode) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setHapticFeedbackEnabled(enabled) }
    }

    fun resetAppearanceDefaults() {
        viewModelScope.launch {
            preferencesStore.setThemePreference(ThemePreference.SYSTEM)
            preferencesStore.setDynamicColorEnabled(false)
            preferencesStore.setColorPalette(AppColorPalette.GLOBAL_SLATE)
            preferencesStore.setHabitVisualStyle(HabitVisualStyle.TREE)
            preferencesStore.setLevelEffects(com.example.data.preferences.LevelEffectsMode.SUBTLE)
            preferencesStore.setTodayCardStyle(com.example.data.preferences.TodayCardStyle.COMPACT)
            preferencesStore.setHapticFeedbackEnabled(true)
        }
    }

    fun setHabitVisualStyle(style: HabitVisualStyle) {
        viewModelScope.launch { preferencesStore.setHabitVisualStyle(style) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setDynamicColorEnabled(enabled) }
    }

    fun setScreenPrivacy(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setScreenPrivacyEnabled(enabled) }
    }

    fun setAdvancedFeaturesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAdvancedFeaturesEnabled(enabled)
            _statusMessage.value = if (enabled) {
                "Gelişmiş özellikler açıldı. Eski görünümler ve araçlar erişilebilir."
            } else {
                "Sade odak modu aktif. Verilerin korunur."
            }
        }
    }

    fun setTransition1730Enabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setTransition1730Enabled(enabled)
            reminderScheduler.scheduleTransitionReminders(
                enabled1730 = enabled,
                enabled2230 = preferences.value.transition2230Enabled
            )
            _statusMessage.value = if (enabled) {
                "17:30 Alan Değişimi bildirimi aktif edildi."
            } else {
                "17:30 Alan Değişimi bildirimi kapatıldı."
            }
        }
    }

    fun setTransition2230Enabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setTransition2230Enabled(enabled)
            reminderScheduler.scheduleTransitionReminders(
                enabled1730 = preferences.value.transition1730Enabled,
                enabled2230 = enabled
            )
            _statusMessage.value = if (enabled) {
                "22:30 Dijital Kapanış & Ayna bildirimi aktif edildi."
            } else {
                "22:30 Dijital Kapanış bildirimi kapatıldı."
            }
        }
    }

    fun setPersistentRepeatNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setPersistentRepeatNotificationsEnabled(enabled)
            _statusMessage.value = if (enabled) {
                "Sesli ve değer girilene kadar kapanmayan tekrarlı bildirimler açıldı."
            } else {
                "Tekrarlı kalıcı bildirim modu kapatıldı."
            }
        }
    }

    fun setNotificationRepeatIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesStore.setNotificationRepeatIntervalMinutes(minutes)
            _statusMessage.value = "Tekrar hatırlatma aralığı $minutes dakika olarak ayarlandı."
        }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesStore.setDefaultSnoozeMinutes(minutes)
            _statusMessage.value = "Varsayılan erteleme süresi $minutes dakika olarak ayarlandı."
        }
    }

    fun setCelebrationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setCelebrationsEnabled(enabled)
            _statusMessage.value = if (enabled) "Evre atlama kutlamaları açıldı." else "Evre atlama kutlamaları kapatıldı."
        }
    }

    fun setWeeklySummaryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setWeeklySummaryEnabled(enabled)
            reminderScheduler.scheduleSundayWeeklySummary(enabled)
            _statusMessage.value = if (enabled) {
                "Pazar 20:00 haftalık özet bildirimi açıldı."
            } else {
                "Haftalık özet bildirimi kapatıldı."
            }
        }
    }

    fun setSmartEveningReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setSmartEveningReminderEnabled(enabled)
            reminderScheduler.scheduleEveningSmartReminder(
                enabled = enabled,
                minuteOfDay = preferences.value.smartEveningReminderMinute
            )
            _statusMessage.value = if (enabled) {
                "Akşam akıllı hatırlatma açıldı (yalnızca işaretlenmemiş alışkanlık varsa)."
            } else {
                "Akşam akıllı hatırlatma kapatıldı."
            }
        }
    }

    fun setSmartEveningReminderMinute(minuteOfDay: Int) {
        viewModelScope.launch {
            preferencesStore.setSmartEveningReminderMinute(minuteOfDay)
            reminderScheduler.scheduleEveningSmartReminder(
                enabled = preferences.value.smartEveningReminderEnabled,
                minuteOfDay = minuteOfDay
            )
            _statusMessage.value = "Akıllı hatırlatma saati ${com.example.domain.model.LocalDayHelper.formatMinuteOfDay(minuteOfDay)} olarak ayarlandı."
        }
    }

    fun triggerPersistentTestNotification(context: Context) {
        val currentPrefs = preferences.value
        val prompt = "Şimdiki ana dön: Değer veya kayıt girene kadar bildirim açık kalır."
        com.example.notification.NotificationHelper.showAwarenessReminder(
            context = context,
            customPrompt = prompt,
            attemptCount = 1,
            persistent = currentPrefs.persistentRepeatNotificationsEnabled,
            sinceMillis = System.currentTimeMillis()
        )
        if (currentPrefs.persistentRepeatNotificationsEnabled) {
            reminderScheduler.scheduleAwarenessRepeatNag(
                prompt = prompt,
                attempt = 2,
                sinceMillis = System.currentTimeMillis(),
                delayMinutes = currentPrefs.notificationRepeatIntervalMinutes
            )
        }
        _statusMessage.value = if (currentPrefs.persistentRepeatNotificationsEnabled) {
            "Sesli ve kalıcı test bildirimi gönderildi (${currentPrefs.notificationRepeatIntervalMinutes} dk arayla tekrarlar)."
        } else {
            "Sesli test bildirimi gönderildi."
        }
    }

    fun exportAllDataToExcel(context: Context) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val res = container.exportAllDataExcelShare(
                    context = context,
                    awarenessEntries = allAwarenessEntries.value
                )
                res.onSuccess { file ->
                    refreshLocalImportFiles()
                    _statusMessage.value = "Tüm veriler tek Excel dosyasında kaydedildi: ${file.name}"
                }.onFailure {
                    _statusMessage.value = "Dışa aktarma başarısız oldu: ${it.localizedMessage ?: "Bilinmeyen hata"}"
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _statusMessage.value = "Dışa aktarma başarısız oldu: ${t.localizedMessage ?: "Beklenmeyen hata"}"
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun exportSampleExcelTemplate(context: Context) {
        val res = runCatching { container.exportSampleExcelTemplateShare(context) }
            .getOrElse { Result.failure(it) }
        res.onSuccess { file ->
            refreshLocalImportFiles()
            _statusMessage.value = "Önceki sürüm verileri Excel olarak kaydedildi: ${file.name}"
        }.onFailure {
            _statusMessage.value = "Excel oluşturulamadı: ${it.localizedMessage ?: "Bilinmeyen hata"}"
        }
    }

    fun saveSampleExcelTemplateToUri(uri: Uri) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val res = container.writeSampleExcelTemplateToUri(uri)
                res.onSuccess {
                    _statusMessage.value = "Önceki sürüm verileri (13 alışkanlık, geçmiş, 22 not ve farkındalıklar) Excel dosyası olarak kaydedildi."
                }.onFailure {
                    _statusMessage.value = "Excel kaydedilemedi: ${it.localizedMessage ?: "Bilinmeyen hata"}"
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _statusMessage.value = "Excel kaydedilemedi: ${t.localizedMessage ?: "Beklenmeyen hata"}"
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun importExcelFromUri(
        uri: Uri,
        mergeMode: com.example.domain.export.ImportMergeMode = _importMergeMode.value
    ) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val res = container.importExcelFromUri(uri, mergeMode)
                res.onSuccess { summary ->
                    refreshLocalBackups()
                    refreshLocalImportFiles()
                    _statusMessage.value = if (summary.totalImported > 0) {
                        "Veriler yüklendi: ${summary.habitsImported} alışkanlık, ${summary.logsImported} kayıt, ${summary.notesImported} not, ${summary.awarenessImported} farkındalık."
                    } else {
                        "Yeni eklenecek kayıt bulunamadı (mevcutlar korundu)."
                    }
                }.onFailure {
                    _statusMessage.value = "Dosya okunamadı: ${it.localizedMessage ?: "Geçersiz CSV/XLSX/JSON dosyası"}"
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _statusMessage.value = "Dosya okunamadı: ${t.localizedMessage ?: "Beklenmeyen dosya hatası"}"
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun importRawPastedText(
        rawText: String,
        mergeMode: com.example.domain.export.ImportMergeMode = _importMergeMode.value
    ) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val res = container.importFromRawText(rawText, mergeMode)
                res.onSuccess { summary ->
                    refreshLocalBackups()
                    refreshLocalImportFiles()
                    _statusMessage.value = if (summary.totalImported > 0) {
                        "Metinden veriler yüklendi: ${summary.habitsImported} alışkanlık, ${summary.logsImported} kayıt, ${summary.notesImported} not, ${summary.awarenessImported} farkındalık."
                    } else {
                        "Yapıştırılan metinde yeni eklenecek kayıt bulunamadı."
                    }
                }.onFailure {
                    _statusMessage.value = "Metin okunamadı: ${it.localizedMessage ?: "CSV veya JSON biçimini kontrol et."}"
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _statusMessage.value = "Metin okunamadı: ${t.localizedMessage ?: "Beklenmeyen hata"}"
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun importLocalFile(
        file: java.io.File,
        mergeMode: com.example.domain.export.ImportMergeMode = _importMergeMode.value
    ) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val res = container.importFromLocalFile(file, mergeMode)
                res.onSuccess { summary ->
                    refreshLocalBackups()
                    refreshLocalImportFiles()
                    _statusMessage.value = if (summary.totalImported > 0) {
                        "${file.name} yüklendi: ${summary.habitsImported} alışkanlık, ${summary.logsImported} kayıt, ${summary.notesImported} not, ${summary.awarenessImported} farkındalık."
                    } else {
                        "${file.name} dosyasında yeni eklenecek kayıt bulunamadı."
                    }
                }.onFailure {
                    _statusMessage.value = "${file.name} okunamadı: ${it.localizedMessage ?: "Geçersiz dosya"}"
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _statusMessage.value = "${file.name} okunamadı: ${t.localizedMessage ?: "Beklenmeyen hata"}"
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun setupPinLock(pin: String) {
        viewModelScope.launch {
            runCatching { preferencesStore.setupPinLock(pin) }
                .onSuccess {
                    _statusMessage.value = "PIN kilidi aktif edildi."
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Geçerli 4-6 haneli PIN gir."
                }
        }
    }

    fun enableBiometricLockOnly() {
        viewModelScope.launch {
            preferencesStore.enableBiometricLockOnly()
            _statusMessage.value = "Parmak izi / yüz tanıma kilidi açıldı."
        }
    }

    fun dismissLegacyLockPrompt() {
        viewModelScope.launch {
            preferencesStore.dismissLegacyLockPrompt()
        }
    }

    fun setupLoginAccount(username: String, password: String) {
        viewModelScope.launch {
            preferencesStore.setupLoginAccount(username, password)
            _statusMessage.value = "Uygulama şifresi oluşturuldu."
        }
    }

    fun logoutSession() {
        viewModelScope.launch {
            preferencesStore.setLoggedIn(false)
        }
    }

    fun updateLoginPassword(newPassword: String) {
        viewModelScope.launch {
            val currentUser = preferences.value.loginUsername
            if (currentUser.isNotBlank()) {
                preferencesStore.updateLoginPassword(currentUser, newPassword)
                _statusMessage.value = "Giriş şifren güncellendi."
            }
        }
    }

    fun disableLoginAccount() {
        viewModelScope.launch {
            preferencesStore.disableLoginAccount()
            _statusMessage.value = "Uygulama kilidi kapatıldı."
        }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setBiometricUnlockEnabled(enabled)
            _statusMessage.value = if (enabled) {
                "Parmak izi / yüz tanıma kilidi aktif edildi."
            } else {
                "Biyometrik kilit kapatıldı."
            }
        }
    }

    fun setPersonalManifesto(text: String) {
        viewModelScope.launch {
            preferencesStore.setPersonalManifesto(text)
            _statusMessage.value = if (text.isBlank()) {
                "Kişisel manifesto temizlendi."
            } else {
                "Kişisel manifeston kaydedildi — dürtü ve zor anlarda yanında olacak."
            }
        }
    }

    fun restoreArchivedHabit(habit: HabitEntity) {
        viewModelScope.launch {
            container.habitRepository.restoreHabit(habit.id)
            _statusMessage.value = "\"${habit.title}\" geçmiş kayıtlarıyla tekrar aktif edildi."
        }
    }

    fun deleteArchivedHabitPermanently(habit: HabitEntity) {
        viewModelScope.launch {
            container.habitRepository.deleteHabitPermanently(habit.id)
            _statusMessage.value = "\"${habit.title}\" ve geçmiş kayıtları kalıcı olarak silindi."
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAutoBackupEnabled(enabled)
            container.setAutoBackupEnabled(enabled)
            _statusMessage.value = if (enabled) {
                "Otomatik günlük telefon yedeklemesi açıldı."
            } else {
                "Otomatik günlük telefon yedeklemesi kapatıldı."
            }
        }
    }

    fun createLocalPhoneBackupNow() {
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = container.createLocalPhoneBackup(isAutomatic = false)
            _localBackups.value = container.listLocalPhoneBackups()
            _isBackupBusy.value = false
            result.onSuccess { info ->
                _statusMessage.value =
                    "Telefon yedeği kaydedildi: ${info.habitCount} alışkanlık, ${info.awarenessCount} farkındalık."
            }.onFailure {
                _statusMessage.value = "Telefon yedeği alınamadı: ${it.localizedMessage ?: "Bilinmeyen hata"}"
            }
        }
    }

    fun exportBackupToPhoneUri(uri: Uri) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = container.writeBackupToUri(uri)
            _isBackupBusy.value = false
            result.onSuccess {
                _statusMessage.value = "Yedek dosyası telefon deposuna başarıyla kaydedildi."
            }.onFailure {
                _statusMessage.value = "Yedek dosyası kaydedilemedi: ${it.localizedMessage ?: "Bilinmeyen hata"}"
            }
        }
    }

    fun restoreFromLocalBackup(info: LocalBackupInfo) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = container.restoreFromLocalBackupFile(info.absolutePath)
            _isBackupBusy.value = false
            result.onSuccess { summary ->
                _statusMessage.value =
                    "Yedek geri yüklendi: ${summary.identitiesCount} kimlik, ${summary.habitsCount} alışkanlık, ${summary.awarenessCount} farkındalık."
            }.onFailure {
                _statusMessage.value = "Yedek geri yüklenemedi: ${it.localizedMessage ?: "Geçersiz dosya"}"
            }
        }
    }

    fun restoreFromPhoneUri(uri: Uri) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = container.restoreFromBackupUri(uri)
            _isBackupBusy.value = false
            result.onSuccess { summary ->
                _statusMessage.value = if (summary.isUpdate) {
                    "Güncellendi: ${summary.habitsCount} alışkanlık, ${summary.habitLogsCount} kayıt. Diğer verilerin aynen duruyor."
                } else "Dosyadan geri yüklendi: ${summary.identitiesCount} kimlik, ${summary.habitsCount} alışkanlık, ${summary.awarenessCount} farkındalık."
            }.onFailure {
                _statusMessage.value = "Seçilen yedek okunamadı: ${it.localizedMessage ?: "Geçersiz JSON dosyası"}"
            }
        }
    }

    fun deleteLocalBackup(info: LocalBackupInfo) {
        viewModelScope.launch {
            val ok = container.deleteLocalBackupFile(info.absolutePath)
            _localBackups.value = container.listLocalPhoneBackups()
            _statusMessage.value = if (ok) "Yerel yedek silindi." else "Yedek silinemedi."
        }
    }

    fun updateAwarenessSchedule(transform: (ReminderScheduleEntity) -> ReminderScheduleEntity) {
        viewModelScope.launch {
            val current = awarenessSchedule.value ?: ReminderScheduleEntity(
                id = 1,
                mode = ReminderMode.AWARENESS_INTERVAL,
                label = "Gün İçi Farkındalık"
            )
            reminderRepository.saveSchedule(transform(current))
        }
    }

    fun applyPresencePreset(dailyTarget: Int) {
        updateAwarenessSchedule { current ->
            val start = current.startMinute.coerceIn(6 * 60, 12 * 60)
            val end = current.endMinute.coerceIn(start + 120, 23 * 60 + 30)
            val activeSpan = (end - start).coerceAtLeast(60)
            val computedInterval = (activeSpan / dailyTarget.coerceAtLeast(1)).coerceIn(5, 360)
            current.copy(
                isEnabled = true,
                mode = if (dailyTarget >= 20) ReminderMode.AWARENESS_RANDOM else ReminderMode.AWARENESS_INTERVAL,
                intervalMinutes = computedInterval,
                randomCountPerDay = dailyTarget.coerceIn(1, 100),
                minGapMinutes = if (dailyTarget >= 50) 5 else if (dailyTarget >= 20) 15 else 45
            )
        }
    }

    fun addFixedTimeSlot(minuteOfDay: Int) {
        updateAwarenessSchedule { current ->
            val existing = current.fixedMinutesCsv
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 0..1439 }
            val updated = (existing + minuteOfDay).distinct().sorted().joinToString(",")
            current.copy(fixedMinutesCsv = updated, mode = ReminderMode.AWARENESS_FIXED, isEnabled = true)
        }
    }

    fun removeFixedTimeSlot(minuteOfDay: Int) {
        updateAwarenessSchedule { current ->
            val updated = current.fixedMinutesCsv
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it != minuteOfDay }
                .distinct()
                .sorted()
                .joinToString(",")
            current.copy(fixedMinutesCsv = updated)
        }
    }

    fun loadSampleDataNow() {
        viewModelScope.launch {
            container.loadSampleData(onlyIfEmpty = false)
            _statusMessage.value =
                "Örnek kimlikler, 4 alışkanlık (zincir, Toparlanma Modu, Goldilocks, dürtü) ve 4 farkındalık kaydı yüklendi."
        }
    }

    fun removeSampleDataNow() {
        viewModelScope.launch {
            val res = container.removeOnlySampleData()
            _statusMessage.value = if (res.totalRemoved > 0) {
                "Örnek veriler kaldırıldı (${res.removedHabits} alışkanlık, ${res.removedAwarenessEntries} farkındalık, ${res.removedIdentities} kimlik). Kendi kayıtların korundu."
            } else {
                "Kaldırılacak örnek veri bulunamadı."
            }
        }
    }

    fun clearAllUserDataNow() {
        viewModelScope.launch {
            container.clearAllUserData()
            _statusMessage.value = "Tüm veriler temizlendi. Temiz bir sayfayla başlayabilirsin."
        }
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    class Factory(
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(container = container) as T
    }
}
