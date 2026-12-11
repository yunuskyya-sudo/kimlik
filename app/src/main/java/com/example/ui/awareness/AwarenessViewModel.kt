package com.example.ui.awareness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.ActivityTagEntity
import com.example.data.local.entity.AutomaticThoughtEntity
import com.example.data.local.entity.EmotionEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.ThoughtCategoryEntity
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.domain.repository.AwarenessRepository
import com.example.domain.repository.HabitRepository
import com.example.domain.repository.ReminderRepository
import com.example.notification.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AwarenessTab(val label: String) {
    NEW_ENTRY("Yeni Kayıt"),
    DAILY_LOG("Günlük Verilerim")
}

enum class JournalDateRange(val label: String, val maxDaysBack: Long?) {
    ALL("Tümü", null),
    TODAY("Bugün", 0L),
    LAST_7_DAYS("Son 7 Gün", 6L),
    LAST_30_DAYS("Son 30 Gün", 29L)
}

data class DailyAwarenessGroup(
    val epochDay: Long,
    val headerLabel: String,
    val subDateLabel: String,
    val entries: List<AwarenessEntrySummary>,
    val averageIntensity: Double?,
    val topEmotionName: String?
)

data class AwarenessJournalState(
    val searchQuery: String = "",
    val dateRange: JournalDateRange = JournalDateRange.ALL,
    val selectedEmotionFilterId: Long? = null,
    val compactTimelineMode: Boolean = false,
    val collapsedDays: Set<Long> = emptySet(),
    val filteredEntries: List<AwarenessEntrySummary> = emptyList(),
    val dailyGroups: List<DailyAwarenessGroup> = emptyList(),
    val totalFilteredCount: Int = 0,
    val todayTotalCount: Int = 0,
    val overallAvgIntensity: Double? = null
)

data class AwarenessFormState(
    val selectedActivityId: Long? = null,
    val activityCustomText: String = "",
    val selectedEmotions: Map<Long, Int> = emptyMap(),
    val overallIntensity: Int = 5,
    val emotionNote: String = "",
    val selectedThoughtId: Long? = null,
    val thoughtCustomText: String = "",
    val selectedCategoryId: Long? = null,
    val thoughtNote: String = "",
    val linkedHabitId: Long? = null,
    val linkedIdentityId: Long? = null,
    val isUrgeTriggered: Boolean = false,
    val isSaving: Boolean = false,
    val lastSavedMessage: String? = null
) {
    val hasAnyInput: Boolean
        get() = selectedActivityId != null ||
            activityCustomText.isNotBlank() ||
            selectedEmotions.isNotEmpty() ||
            emotionNote.isNotBlank() ||
            selectedThoughtId != null ||
            thoughtCustomText.isNotBlank() ||
            thoughtNote.isNotBlank()
}

class AwarenessViewModel(
    private val awarenessRepository: AwarenessRepository,
    private val habitRepository: HabitRepository,
    reminderRepository: ReminderRepository,
    reminderScheduler: ReminderScheduler
) : ViewModel() {

    val activities: StateFlow<List<ActivityTagEntity>> = awarenessRepository.observeActivities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val emotions: StateFlow<List<EmotionEntity>> = awarenessRepository.observeEmotions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val thoughtCategories: StateFlow<List<ThoughtCategoryEntity>> = awarenessRepository.observeThoughtCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val thoughts: StateFlow<List<AutomaticThoughtEntity>> = awarenessRepository.observeAutomaticThoughts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitDashboardItem>> = habitRepository.observeDashboardHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val identities: StateFlow<List<IdentityEntity>> = habitRepository.observeIdentities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val plannedDailyReminderCount: StateFlow<Int> = reminderRepository.observePrimaryAwarenessSchedule()
        .map { schedule -> if (schedule != null) reminderScheduler.estimateDailyAwarenessCount(schedule) else 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _activeTab = MutableStateFlow(AwarenessTab.NEW_ENTRY)
    val activeTab: StateFlow<AwarenessTab> = _activeTab.asStateFlow()

    private val _formState = MutableStateFlow(AwarenessFormState())
    val formState: StateFlow<AwarenessFormState> = _formState.asStateFlow()

    private val searchQuery = MutableStateFlow("")
    private val dateRange = MutableStateFlow(JournalDateRange.ALL)
    private val emotionFilterId = MutableStateFlow<Long?>(null)
    private val compactTimelineMode = MutableStateFlow(false)
    private val collapsedDays = MutableStateFlow<Set<Long>>(emptySet())

    private val filterControlFlow = combine(
        searchQuery,
        dateRange,
        emotionFilterId,
        compactTimelineMode,
        collapsedDays
    ) { q, r, e, c, col -> FilterControls(q, r, e, c, col) }

    // Sinirsiz tum kayitlari izler (gunde 20, 50 veya 100+ not icin hicbir ust limit yok!)
    val journalState: StateFlow<AwarenessJournalState> = combine(
        awarenessRepository.observeAllEntries(),
        filterControlFlow
    ) { allEntries, ctrl ->
        val today = LocalDayHelper.todayEpochDay()
        val trLocale = Locale("tr", "TR")
        val normalizedQuery = ctrl.query.trim().lowercase(trLocale)
        val todayCount = allEntries.count { LocalDayHelper.todayEpochDay(it.createdAt) == today }

        val filtered = allEntries.filter { entry ->
            val entryDay = LocalDayHelper.todayEpochDay(entry.createdAt)
            val dateMatches = ctrl.range.maxDaysBack == null || (today - entryDay) <= ctrl.range.maxDaysBack
            val emotionMatches = ctrl.emotionId == null || entry.emotions.any { it.emotionId == ctrl.emotionId }
            val queryMatches = normalizedQuery.isEmpty() || listOf(
                entry.activityLabel,
                entry.emotionNote,
                entry.thoughtLabel,
                entry.thoughtCategoryName.orEmpty(),
                entry.thoughtNote,
                entry.linkedHabitTitle.orEmpty(),
                entry.linkedIdentityTitle.orEmpty(),
                entry.emotions.joinToString(" ") { it.name }
            ).any { it.lowercase(trLocale).contains(normalizedQuery) }

            dateMatches && emotionMatches && queryMatches
        }

        val fullDateFmt = SimpleDateFormat("d MMMM yyyy, EEEE", trLocale)
        val shortDateFmt = SimpleDateFormat("dd.MM.yyyy", trLocale)

        val groups = filtered
            .groupBy { LocalDayHelper.todayEpochDay(it.createdAt) }
            .entries
            .sortedByDescending { it.key }
            .map { (day, dayEntries) ->
                val sampleDate = Date(dayEntries.first().createdAt)
                val header = when (today - day) {
                    0L -> "Bugün"
                    1L -> "Dün"
                    else -> fullDateFmt.format(sampleDate)
                }
                val intensities = dayEntries.flatMap { e -> e.emotions.map { it.intensity } }
                val avg = if (intensities.isNotEmpty()) intensities.average() else null
                val topEmotion = dayEntries
                    .flatMap { it.emotions }
                    .groupingBy { it.name }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key

                DailyAwarenessGroup(
                    epochDay = day,
                    headerLabel = header,
                    subDateLabel = shortDateFmt.format(sampleDate),
                    entries = dayEntries,
                    averageIntensity = avg,
                    topEmotionName = topEmotion
                )
            }

        val allIntensities = filtered.flatMap { e -> e.emotions.map { it.intensity } }
        AwarenessJournalState(
            searchQuery = ctrl.query,
            dateRange = ctrl.range,
            selectedEmotionFilterId = ctrl.emotionId,
            compactTimelineMode = ctrl.compactMode,
            collapsedDays = ctrl.collapsedDays,
            filteredEntries = filtered,
            dailyGroups = groups,
            totalFilteredCount = filtered.size,
            todayTotalCount = todayCount,
            overallAvgIntensity = if (allIntensities.isNotEmpty()) allIntensities.average() else null
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AwarenessJournalState())

    fun selectTab(tab: AwarenessTab) {
        _activeTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectDateRange(range: JournalDateRange) {
        dateRange.value = range
    }

    fun toggleEmotionFilter(id: Long?) {
        emotionFilterId.value = if (emotionFilterId.value == id) null else id
    }

    fun toggleCompactTimelineMode() {
        compactTimelineMode.value = !compactTimelineMode.value
    }

    fun toggleDayCollapsed(epochDay: Long) {
        collapsedDays.update { set ->
            if (set.contains(epochDay)) set - epochDay else set + epochDay
        }
    }

    fun applyPrelink(habitId: Long?, isUrge: Boolean) {
        if (habitId != null || isUrge) {
            _activeTab.value = AwarenessTab.NEW_ENTRY
            _formState.update {
                it.copy(
                    linkedHabitId = habitId ?: it.linkedHabitId,
                    isUrgeTriggered = isUrge
                )
            }
        }
    }

    fun toggleUrgeTriggered() {
        _formState.update { it.copy(isUrgeTriggered = !it.isUrgeTriggered) }
    }

    /**
     * Tek dokunusla "Simdiki An Capasi": Gunde 20-100 kez bilinci tazelemek icin 1 saniyelik kayit.
     */
    fun logQuickPresentAnchor(anchorText: String, note: String = "") {
        viewModelScope.launch {
            awarenessRepository.saveAwarenessEntry(
                activityId = null,
                activityCustomText = anchorText,
                selectedEmotions = emptyMap(),
                overallIntensity = 5,
                emotionNote = "",
                thoughtId = null,
                thoughtCustomText = "Şimdiki ana döndüm",
                thoughtCategoryId = null,
                thoughtNote = note,
                linkedHabitId = null,
                linkedIdentityId = identities.value.firstOrNull()?.id,
                isUrgeTriggered = false
            )
            _formState.update {
                it.copy(lastSavedMessage = "Şimdiki an çapası kaydedildi: \"$anchorText\"")
            }
        }
    }

    fun selectActivity(id: Long) {
        _formState.update {
            it.copy(selectedActivityId = if (it.selectedActivityId == id) null else id)
        }
    }

    fun updateActivityCustomText(text: String) {
        _formState.update { it.copy(activityCustomText = text) }
    }

    fun toggleEmotion(emotionId: Long) {
        _formState.update { state ->
            val updated = state.selectedEmotions.toMutableMap()
            if (updated.containsKey(emotionId)) {
                updated.remove(emotionId)
            } else {
                updated[emotionId] = state.overallIntensity
            }
            state.copy(selectedEmotions = updated)
        }
    }

    fun updateOverallIntensity(intensity: Int) {
        val clamped = intensity.coerceIn(1, 10)
        _formState.update { state ->
            val syncedEmotions = state.selectedEmotions.mapValues { clamped }
            state.copy(overallIntensity = clamped, selectedEmotions = syncedEmotions)
        }
    }

    fun updateEmotionNote(note: String) {
        _formState.update { it.copy(emotionNote = note) }
    }

    fun selectThought(thought: AutomaticThoughtEntity) {
        _formState.update { state ->
            val togglingOff = state.selectedThoughtId == thought.id
            state.copy(
                selectedThoughtId = if (togglingOff) null else thought.id,
                selectedCategoryId = if (togglingOff) state.selectedCategoryId else (thought.categoryId ?: state.selectedCategoryId)
            )
        }
    }

    fun updateThoughtCustomText(text: String) {
        _formState.update { it.copy(thoughtCustomText = text) }
    }

    fun selectCategory(categoryId: Long) {
        _formState.update { state ->
            state.copy(selectedCategoryId = if (state.selectedCategoryId == categoryId) null else categoryId)
        }
    }

    fun updateThoughtNote(note: String) {
        _formState.update { it.copy(thoughtNote = note) }
    }

    fun selectLinkedHabit(habitId: Long?) {
        _formState.update { state ->
            state.copy(linkedHabitId = if (state.linkedHabitId == habitId) null else habitId)
        }
    }

    fun selectLinkedIdentity(identityId: Long?) {
        _formState.update { state ->
            state.copy(linkedIdentityId = if (state.linkedIdentityId == identityId) null else identityId)
        }
    }

    fun saveEntry(onSaved: () -> Unit = {}) {
        val state = _formState.value
        if (!state.hasAnyInput || state.isSaving) return
        _formState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            var resolvedThoughtId = state.selectedThoughtId
            if (resolvedThoughtId == null && state.thoughtCustomText.isNotBlank()) {
                val insertedId = awarenessRepository.addAutomaticThought(
                    text = state.thoughtCustomText,
                    categoryId = state.selectedCategoryId
                )
                if (insertedId > 0L) resolvedThoughtId = insertedId
            }

            awarenessRepository.saveAwarenessEntry(
                activityId = state.selectedActivityId,
                activityCustomText = state.activityCustomText,
                selectedEmotions = state.selectedEmotions,
                overallIntensity = state.overallIntensity,
                emotionNote = state.emotionNote,
                thoughtId = resolvedThoughtId,
                thoughtCustomText = if (resolvedThoughtId == null) state.thoughtCustomText else "",
                thoughtCategoryId = state.selectedCategoryId,
                thoughtNote = state.thoughtNote,
                linkedHabitId = state.linkedHabitId,
                linkedIdentityId = state.linkedIdentityId,
                isUrgeTriggered = state.isUrgeTriggered
            )

            _formState.value = AwarenessFormState(
                lastSavedMessage = "Gözlemin kaydedildi. Günlük sayacın güncellendi."
            )
            onSaved()
        }
    }

    fun consumeSavedMessage() {
        _formState.update { it.copy(lastSavedMessage = null) }
    }

    fun deleteEntry(entryId: Long) {
        viewModelScope.launch { awarenessRepository.deleteAwarenessEntry(entryId) }
    }

    private data class FilterControls(
        val query: String,
        val range: JournalDateRange,
        val emotionId: Long?,
        val compactMode: Boolean,
        val collapsedDays: Set<Long>
    )

    class Factory(
        private val awarenessRepository: AwarenessRepository,
        private val habitRepository: HabitRepository,
        private val reminderRepository: ReminderRepository,
        private val reminderScheduler: ReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AwarenessViewModel(awarenessRepository, habitRepository, reminderRepository, reminderScheduler) as T
    }
}
