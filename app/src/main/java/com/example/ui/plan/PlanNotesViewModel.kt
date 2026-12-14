package com.example.ui.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.GoalMetricMode
import com.example.data.local.GoalTimeframe
import com.example.data.local.entity.CookieJarEntryEntity
import com.example.data.local.entity.DailyPlanTaskEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.repository.PlanAndInsightsRepository
import com.example.domain.model.GoalProgressItem
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class PlanNotesTab {
    DAILY_PLAN,
    GOALS,
    NOTES
}

enum class GoalTimeframeFilter(val label: String, val timeframe: GoalTimeframe?) {
    ALL("Tümü", null),
    WEEKLY("Haftalık", GoalTimeframe.WEEKLY),
    MONTHLY("Aylık", GoalTimeframe.MONTHLY),
    QUARTER_90("90 Günlük", GoalTimeframe.QUARTER_90),
    YEARLY("Yıllık", GoalTimeframe.YEARLY)
}

data class PlanNotesUiState(
    val activeTab: PlanNotesTab = PlanNotesTab.DAILY_PLAN,
    val selectedDayOffset: Int = 0, // -1 = Dun, 0 = Bugun, +1 = Yarin
    val selectedEpochDay: Long = LocalDayHelper.todayEpochDay(),
    val topPriorities: List<DailyPlanTaskEntity> = emptyList(),
    val otherTasks: List<DailyPlanTaskEntity> = emptyList(),
    val allGoals: List<GoalProgressItem> = emptyList(),
    val filteredGoals: List<GoalProgressItem> = emptyList(),
    val activeHabitsForGoals: List<HabitEntity> = emptyList(),
    val goalTimeframeFilter: GoalTimeframeFilter = GoalTimeframeFilter.ALL,
    val showCompletedGoals: Boolean = false,
    val allNotes: List<PersonalNoteEntity> = emptyList(),
    val filteredNotes: List<PersonalNoteEntity> = emptyList(),
    val noteSearchQuery: String = "",
    val selectedCategory: String = "Tümü",
    val cookieJarEntries: List<CookieJarEntryEntity> = emptyList(),
    val monkModeStartEpochDay: Long = 0L,
    val todayDailyBlocksMask: Int = 0,
    val feedbackMessage: String? = null
) {
    val totalTasksCount: Int get() = topPriorities.size + otherTasks.size
    val completedTasksCount: Int get() = topPriorities.count { it.isCompleted } + otherTasks.count { it.isCompleted }
    val completedBlocksCount: Int get() = Integer.bitCount(todayDailyBlocksMask and 0b11111)
    val activeGoalsCount: Int get() = allGoals.count { !it.goal.isCompleted }
    val completedGoalsCount: Int get() = allGoals.count { it.goal.isCompleted }
    val averageActiveGoalPercent: Int
        get() {
            val active = allGoals.filter { !it.goal.isCompleted }
            return if (active.isEmpty()) 0 else active.map { it.progressPercent }.average().roundToInt()
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlanNotesViewModel(
    private val repository: PlanAndInsightsRepository
) : ViewModel() {

    private val _activeTab = MutableStateFlow(PlanNotesTab.DAILY_PLAN)
    private val _dayOffset = MutableStateFlow(0)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow("Tümü")
    private val _goalTimeframeFilter = MutableStateFlow(GoalTimeframeFilter.ALL)
    private val _showCompletedGoals = MutableStateFlow(false)
    private val _feedback = MutableStateFlow<String?>(null)

    private val tasksForSelectedDay = _dayOffset.flatMapLatest { offset ->
        repository.observeTasksForDay(LocalDayHelper.todayEpochDay() + offset.toLong())
    }

    private val filtersFlow = combine(
        _activeTab,
        _dayOffset,
        _searchQuery,
        _selectedCategory,
        _feedback
    ) { tab, offset, query, cat, fb ->
        FilterBundle(tab, offset, query, cat, fb)
    }

    private val goalsBundleFlow = combine(
        repository.observeGoalProgressItems(),
        repository.observeActiveHabitsForGoals(),
        _goalTimeframeFilter,
        _showCompletedGoals
    ) { goals, habits, tfFilter, showDone ->
        GoalsBundle(goals, habits, tfFilter, showDone)
    }

    private val protocolDataFlow = combine(
        repository.observeCookieJarEntries(),
        repository.observeUserPreferences()
    ) { cookies, prefs ->
        val today = LocalDayHelper.todayEpochDay()
        val activeMask = if (prefs.dailyBlocksEpochDay == today) prefs.dailyBlocksMask else 0
        ProtocolBundle(
            cookieJarEntries = cookies,
            monkModeStartEpochDay = prefs.monkModeStartEpochDay,
            todayDailyBlocksMask = activeMask
        )
    }

    val uiState: StateFlow<PlanNotesUiState> = combine(
        filtersFlow,
        tasksForSelectedDay,
        repository.observeAllNotes(),
        goalsBundleFlow,
        protocolDataFlow
    ) { filters, tasks, notes, goalsBundle, protocol ->
        val epochDay = LocalDayHelper.todayEpochDay() + filters.dayOffset.toLong()
        val top3 = tasks.filter { it.isTopPriority }
        val others = tasks.filter { !it.isTopPriority }

        val queryLower = filters.searchQuery.trim().lowercase()
        val filtered = notes.filter { note ->
            val catMatch = filters.category == "Tümü" || note.category.equals(filters.category, ignoreCase = true)
            val queryMatch = queryLower.isEmpty() ||
                note.title.lowercase().contains(queryLower) ||
                note.content.lowercase().contains(queryLower) ||
                note.category.lowercase().contains(queryLower)
            catMatch && queryMatch
        }

        val filteredGoals = goalsBundle.goals.filter { item ->
            val statusMatches = if (goalsBundle.showCompleted) item.goal.isCompleted else !item.goal.isCompleted
            val timeframeMatches = goalsBundle.timeframeFilter.timeframe == null ||
                item.goal.timeframe == goalsBundle.timeframeFilter.timeframe
            statusMatches && timeframeMatches
        }

        PlanNotesUiState(
            activeTab = filters.tab,
            selectedDayOffset = filters.dayOffset,
            selectedEpochDay = epochDay,
            topPriorities = top3,
            otherTasks = others,
            allGoals = goalsBundle.goals,
            filteredGoals = filteredGoals,
            activeHabitsForGoals = goalsBundle.habits,
            goalTimeframeFilter = goalsBundle.timeframeFilter,
            showCompletedGoals = goalsBundle.showCompleted,
            allNotes = notes,
            filteredNotes = filtered,
            noteSearchQuery = filters.searchQuery,
            selectedCategory = filters.category,
            cookieJarEntries = protocol.cookieJarEntries,
            monkModeStartEpochDay = protocol.monkModeStartEpochDay,
            todayDailyBlocksMask = protocol.todayDailyBlocksMask,
            feedbackMessage = filters.feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlanNotesUiState()
    )

    private data class FilterBundle(
        val tab: PlanNotesTab,
        val dayOffset: Int,
        val searchQuery: String,
        val category: String,
        val feedback: String?
    )

    private data class GoalsBundle(
        val goals: List<GoalProgressItem>,
        val habits: List<HabitEntity>,
        val timeframeFilter: GoalTimeframeFilter,
        val showCompleted: Boolean
    )

    private data class ProtocolBundle(
        val cookieJarEntries: List<CookieJarEntryEntity>,
        val monkModeStartEpochDay: Long,
        val todayDailyBlocksMask: Int
    )

    fun selectTab(tab: PlanNotesTab) {
        _activeTab.value = tab
    }

    fun selectDayOffset(offset: Int) {
        _dayOffset.value = offset.coerceIn(-1, 1)
    }

    fun addTask(title: String, isTopPriority: Boolean) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val epochDay = LocalDayHelper.todayEpochDay() + _dayOffset.value.toLong()
        val effectivePriority = isTopPriority && uiState.value.topPriorities.size < 3
        viewModelScope.launch {
            repository.addPlanTask(
                dateEpochDay = epochDay,
                title = trimmed,
                isTopPriority = effectivePriority
            )
            // Bugun icin ilk oncelik eklendiginde "GÜNÜ PLANLAMAK" aliskanligini da otomatik isaretle
            if (_dayOffset.value == 0 && uiState.value.totalTasksCount == 0) {
                val habitTitle = repository.markDailyPlanningHabitCompleted(epochDay)
                if (habitTitle != null) {
                    _feedback.value = "Plan eklendi ve \"$habitTitle\" bugün için tamamlandı!"
                }
            }
        }
    }

    fun toggleTask(task: DailyPlanTaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            repository.deletePlanTask(taskId)
        }
    }

    fun markDayPlannedHabit() {
        val epochDay = LocalDayHelper.todayEpochDay() + _dayOffset.value.toLong()
        viewModelScope.launch {
            val habitTitle = repository.markDailyPlanningHabitCompleted(epochDay)
            _feedback.value = if (habitTitle != null) {
                "\"$habitTitle\" alışkanlığın tamamlandı (+1 Kimlik Oyu)."
            } else {
                "Günlük planın hazır!"
            }
        }
    }

    // --- Hedefler (Goals) ---
    fun selectGoalTimeframeFilter(filter: GoalTimeframeFilter) {
        _goalTimeframeFilter.value = filter
    }

    fun setShowCompletedGoals(showCompleted: Boolean) {
        _showCompletedGoals.value = showCompleted
    }

    fun saveGoal(
        existing: GoalEntity?,
        title: String,
        motivationNote: String,
        timeframe: GoalTimeframe,
        metricMode: GoalMetricMode,
        linkedHabitId: Long?,
        targetValue: Double,
        unit: String,
        startEpochDay: Long,
        endEpochDay: Long
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveGoal(
                existing = existing,
                title = title,
                motivationNote = motivationNote,
                timeframe = timeframe,
                metricMode = metricMode,
                linkedHabitId = linkedHabitId,
                targetValue = targetValue,
                unit = unit,
                startEpochDay = startEpochDay,
                endEpochDay = endEpochDay
            )
            _feedback.value = if (existing == null) "Hedef eklendi." else "Hedef güncellendi."
        }
    }

    fun adjustManualGoalProgress(goal: GoalEntity, delta: Double) {
        viewModelScope.launch {
            repository.updateManualGoalProgress(goal, (goal.currentManualValue + delta).coerceAtLeast(0.0))
        }
    }

    fun toggleGoalCompleted(goal: GoalEntity) {
        viewModelScope.launch {
            repository.toggleGoalCompleted(goal)
        }
    }

    fun deleteGoal(goalId: Long) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
            _feedback.value = "Hedef kaldırıldı."
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun saveNote(
        existing: PersonalNoteEntity?,
        title: String,
        content: String,
        category: String,
        isPinned: Boolean
    ) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            repository.savePersonalNote(
                id = existing?.id ?: 0L,
                title = title,
                content = content,
                category = category,
                isPinned = isPinned,
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
            _feedback.value = if (existing == null) "Not kaydedildi." else "Not güncellendi."
        }
    }

    fun toggleNotePinned(note: PersonalNoteEntity) {
        viewModelScope.launch {
            repository.toggleNotePinned(note)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.deletePersonalNote(noteId)
            _feedback.value = "Not silindi."
        }
    }

    fun exportNotesExcelToUri(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                val notes = repository.getAllNotesOnce()
                com.example.domain.export.NotesExcelManager.writeNotesCsvToUri(
                    context = context,
                    uri = uri,
                    notes = notes
                ).onSuccess { count ->
                    _feedback.value = "$count not kartı Excel (CSV) olarak kaydedildi."
                }.onFailure { err ->
                    _feedback.value = "Excel kaydedilemedi: ${err.localizedMessage ?: "Bilinmeyen hata"}"
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _feedback.value = "Excel kaydedilemedi: ${t.localizedMessage ?: "Beklenmeyen hata"}"
            }
        }
    }

    fun shareNotesExcel(context: android.content.Context) {
        viewModelScope.launch {
            try {
                val notes = repository.getAllNotesOnce()
                com.example.domain.export.NotesExcelManager.shareNotesCsv(
                    context = context,
                    notes = notes
                ).onSuccess {
                    _feedback.value = "${notes.size} not kartı Excel (CSV) olarak paylaşıma hazır."
                }.onFailure { err ->
                    _feedback.value = "Excel paylaşılamadı: ${err.localizedMessage ?: "Bilinmeyen hata"}"
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _feedback.value = "Excel paylaşılamadı: ${t.localizedMessage ?: "Beklenmeyen hata"}"
            }
        }
    }

    fun importNotesExcelFromUri(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                repository.importNotesExcelFromUri(context, uri)
                    .onSuccess { res ->
                        _feedback.value = when {
                            res.addedCount > 0 && res.updatedCount > 0 ->
                                "Excel eklendi: ${res.addedCount} yeni not, ${res.updatedCount} güncellendi."
                            res.addedCount > 0 ->
                                "Excel eklendi: ${res.addedCount} yeni not kartı kaydedildi."
                            res.updatedCount > 0 ->
                                "Excel yüklendi: ${res.updatedCount} mevcut not güncellendi."
                            res.skippedCount > 0 ->
                                "Tüm notlar zaten güncel (${res.skippedCount} tekrar atlandı)."
                            else ->
                                "Dosyada içe aktarılacak not satırı bulunamadı."
                        }
                    }
                    .onFailure { err ->
                        _feedback.value = "Excel okunamadı: ${err.localizedMessage ?: "Dosya biçimini kontrol et."}"
                    }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _feedback.value = "Excel okunamadı: ${t.localizedMessage ?: "Beklenmeyen dosya hatası"}"
            }
        }
    }

    fun importNotesFromPastedCsv(csvText: String) {
        viewModelScope.launch {
            try {
                val trimmed = csvText.trim()
                if (trimmed.isBlank()) {
                    _feedback.value = "Yapıştırılan metin boş."
                    return@launch
                }
                val res = repository.importNotesFromCsvText(trimmed)
                _feedback.value = when {
                    res.addedCount > 0 && res.updatedCount > 0 ->
                        "Notlar eklendi: ${res.addedCount} yeni, ${res.updatedCount} güncellendi."
                    res.addedCount > 0 ->
                        "Notlar eklendi: ${res.addedCount} yeni not kartı kaydedildi."
                    res.updatedCount > 0 ->
                        "Notlar yüklendi: ${res.updatedCount} mevcut not güncellendi."
                    res.skippedCount > 0 ->
                        "Tüm notlar zaten güncel (${res.skippedCount} tekrar atlandı)."
                    else ->
                        "Metinde içe aktarılacak not satırı bulunamadı."
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _feedback.value = "Metin okunamadı: ${t.localizedMessage ?: "CSV biçimini kontrol et."}"
            }
        }
    }

    // --- Protokol Araclari (Rahip Modu, Gunluk Bloklar, Kurabiye Kavanozu) ---
    fun startMonkMode() {
        viewModelScope.launch {
            repository.startMonkModeToday()
            _feedback.value = "21 Günlük Rahip Modu bugün (Gün 1) başlatıldı."
        }
    }

    fun resetMonkMode() {
        viewModelScope.launch {
            repository.resetMonkMode()
            _feedback.value = "Rahip Modu sayacı sıfırlandı."
        }
    }

    fun toggleDailyBlock(blockBitIndex: Int) {
        viewModelScope.launch {
            repository.toggleDailyBlock(blockBitIndex)
        }
    }

    fun addCookieJarEntry(title: String, detail: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addCookieJarEntry(title, detail)
            _feedback.value = "Zafer Kurabiye Kavanozuna eklendi."
        }
    }

    fun deleteCookieJarEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteCookieJarEntry(id)
            _feedback.value = "Kayıt kavanozdan kaldırıldı."
        }
    }

    fun consumeFeedback() {
        _feedback.value = null
    }

    class Factory(
        private val repository: PlanAndInsightsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlanNotesViewModel(repository) as T
        }
    }
}
