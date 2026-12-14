package com.example.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.data.repository.PlanAndInsightsRepository
import com.example.data.repository.SmokingSavingsSummary
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.HabitDetailData
import com.example.domain.model.HabitEditDraft
import com.example.domain.model.LocalDayHelper
import com.example.domain.repository.AwarenessRepository
import com.example.domain.repository.HabitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class HabitDetailUiState(
    val detail: HabitDetailData? = null,
    val linkedAwarenessEntries: List<AwarenessEntrySummary> = emptyList(),
    val recentReflections: List<ReflectionNoteEntity> = emptyList(),
    val smokingSavings: SmokingSavingsSummary? = null,
    val isLoaded: Boolean = false,
    val feedbackMessage: String? = null
)

class HabitDetailViewModel(
    private val habitId: Long,
    private val habitRepository: HabitRepository,
    private val awarenessRepository: AwarenessRepository,
    private val planAndInsightsRepository: PlanAndInsightsRepository
) : ViewModel() {

    private val _feedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HabitDetailUiState> = combine(
        habitRepository.observeHabitDetail(habitId),
        awarenessRepository.observeEntriesForHabit(habitId),
        awarenessRepository.observeRecentReflections(30),
        planAndInsightsRepository.observeSmokingSavingsForHabit(habitId),
        _feedback
    ) { detail, entries, reflections, smokingSavings, feedback ->
        HabitDetailUiState(
            detail = detail,
            linkedAwarenessEntries = entries,
            recentReflections = reflections,
            smokingSavings = smokingSavings,
            isLoaded = true,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitDetailUiState()
    )

    fun toggleTodayPrimary() {
        val detail = uiState.value.detail ?: return
        val status = if (detail.habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
        viewModelScope.launch {
            val earned = habitRepository.toggleHabitCompletion(
                habitId = habitId,
                status = status,
                dateEpochDay = LocalDayHelper.todayEpochDay()
            )
            _feedback.value = if (earned) "Bugün için kimlik oyun kaydedildi." else "Bugünkü işaret kaldırıldı."
        }
    }

    fun toggleTodayNo() {
        viewModelScope.launch {
            habitRepository.toggleHabitCompletion(
                habitId = habitId,
                status = HabitLogStatus.SKIPPED,
                dateEpochDay = LocalDayHelper.todayEpochDay()
            )
            _feedback.value = "Bugün için 'Hayır' olarak güncellendi."
        }
    }

    fun toggleTodayTwoMinute() {
        viewModelScope.launch {
            val earned = habitRepository.toggleHabitCompletion(
                habitId = habitId,
                status = HabitLogStatus.TWO_MINUTE,
                dateEpochDay = LocalDayHelper.todayEpochDay()
            )
            _feedback.value = if (earned) "2 dakikalık adım kaydedildi — zincir kopmadı!" else "İşaret kaldırıldı."
        }
    }

    fun saveTodayNumericLog(measuredValue: Double, note: String, silent: Boolean = false) {
        val detail = uiState.value.detail ?: return
        val habit = detail.habit
        val isBad = habit.type == HabitType.BAD
        val target = habit.targetValue
        val clamped = measuredValue.coerceAtLeast(0.0)
        val status = when {
            isBad -> if (target != null && clamped <= target) HabitLogStatus.AVOIDED else HabitLogStatus.SKIPPED
            target != null && clamped >= target -> HabitLogStatus.FULL
            clamped > 0.0 -> HabitLogStatus.TWO_MINUTE
            else -> HabitLogStatus.SKIPPED
        }
        viewModelScope.launch {
            habitRepository.logHabitWithValue(
                habitId = habitId,
                status = status,
                dateEpochDay = LocalDayHelper.todayEpochDay(),
                measuredValue = clamped,
                note = note.trim()
            )
            if (!silent) {
                val unitStr = habit.targetUnit.ifBlank { "" }
                _feedback.value = "Bugün için ${LocalDayHelper.formatDecimalCompact(clamped)} $unitStr kaydedildi."
            }
        }
    }

    fun logFocusTimerSession(elapsedMinutes: Int) {
        val detail = uiState.value.detail ?: return
        val habit = detail.habit
        val unitLower = habit.targetUnit.lowercase(Locale("tr", "TR"))
        val isMinuteHabit = unitLower.contains("dk") || unitLower.contains("dakika")
        val existingValue = detail.todayLog?.measuredValue ?: 0.0
        val existingNote = detail.todayLog?.note.orEmpty()

        if (isMinuteHabit) {
            val newTotal = existingValue + elapsedMinutes.toDouble()
            saveTodayNumericLog(
                measuredValue = newTotal,
                note = existingNote.ifBlank { "Odak sayacı ile $elapsedMinutes dk tamamlandı" }
            )
        } else {
            val status = if (habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
            viewModelScope.launch {
                habitRepository.logHabitWithValue(
                    habitId = habitId,
                    status = status,
                    dateEpochDay = LocalDayHelper.todayEpochDay(),
                    measuredValue = detail.todayLog?.measuredValue,
                    note = existingNote.ifBlank { "Odak sayacı ile $elapsedMinutes dk tamamlandı" }
                )
                _feedback.value = "$elapsedMinutes dk odak seansı kaydedildi (+1 Kimlik Oyu)."
            }
        }
    }

    fun saveNoteForDay(dateEpochDay: Long, note: String, silent: Boolean = false) {
        viewModelScope.launch {
            habitRepository.saveDailyLogNote(
                habitId = habitId,
                dateEpochDay = dateEpochDay,
                note = note.trim()
            )
            if (!silent) {
                _feedback.value = "Günlük notun kaydedildi."
            }
        }
    }

    fun saveDayStatus(
        dateEpochDay: Long,
        status: HabitLogStatus,
        note: String
    ) {
        val today = LocalDayHelper.todayEpochDay()
        if (dateEpochDay > today) return
        val existingLog = uiState.value.detail?.allLogsByDay?.get(dateEpochDay)
        viewModelScope.launch {
            habitRepository.logHabitWithValue(
                habitId = habitId,
                status = status,
                dateEpochDay = dateEpochDay,
                measuredValue = existingLog?.measuredValue,
                note = note.trim()
            )
            val dateLabel = if (dateEpochDay == today) "Bugün" else LocalDayHelper.formatEpochDayShort(dateEpochDay)
            val statusLabel = when (status) {
                HabitLogStatus.FULL -> "Yaptım"
                HabitLogStatus.TWO_MINUTE -> "2 dk Adım"
                HabitLogStatus.AVOIDED -> "Korundu"
                HabitLogStatus.SKIPPED -> if (uiState.value.detail?.habit?.type == HabitType.BAD) "Bozuldu" else "Yapılmadı"
            }
            _feedback.value = "$dateLabel güncellendi: $statusLabel (puanlar ve kademe yeniden hesaplandı)."
        }
    }

    fun saveDayNumericLog(
        dateEpochDay: Long,
        measuredValue: Double,
        note: String
    ) {
        val today = LocalDayHelper.todayEpochDay()
        if (dateEpochDay > today) return
        val detail = uiState.value.detail ?: return
        val habit = detail.habit
        val isBad = habit.type == HabitType.BAD
        val target = habit.targetValue
        val clamped = measuredValue.coerceAtLeast(0.0)
        val status = when {
            isBad -> if (target != null && clamped <= target) HabitLogStatus.AVOIDED else HabitLogStatus.SKIPPED
            target != null && clamped >= target -> HabitLogStatus.FULL
            clamped > 0.0 -> HabitLogStatus.TWO_MINUTE
            else -> HabitLogStatus.SKIPPED
        }
        viewModelScope.launch {
            habitRepository.logHabitWithValue(
                habitId = habitId,
                status = status,
                dateEpochDay = dateEpochDay,
                measuredValue = clamped,
                note = note.trim()
            )
            val dateLabel = if (dateEpochDay == today) "Bugün" else LocalDayHelper.formatEpochDayShort(dateEpochDay)
            val unitStr = habit.targetUnit.ifBlank { "" }
            _feedback.value = "$dateLabel kaydedildi: ${LocalDayHelper.formatDecimalCompact(clamped)} $unitStr (puanlar yeniden hesaplandı).".trim()
        }
    }

    fun clearDayLog(dateEpochDay: Long) {
        val today = LocalDayHelper.todayEpochDay()
        if (dateEpochDay > today) return
        viewModelScope.launch {
            habitRepository.clearHabitLogForDay(habitId = habitId, dateEpochDay = dateEpochDay)
            val dateLabel = if (dateEpochDay == today) "Bugün" else LocalDayHelper.formatEpochDayShort(dateEpochDay)
            _feedback.value = "$dateLabel kaydı temizlendi."
        }
    }

    fun saveHabitEdits(draft: HabitEditDraft) {
        viewModelScope.launch {
            habitRepository.updateHabitDetails(habitId, draft)
            _feedback.value = "Alışkanlık detayları ve motivasyon notları güncellendi."
        }
    }

    fun selectStage(stageIndex: Int) {
        viewModelScope.launch {
            habitRepository.adjustHabitStage(habitId, stageIndex)
            _feedback.value = "$stageIndex. safha aktif olarak seçildi."
        }
    }

    fun archiveHabit(onArchived: () -> Unit) {
        viewModelScope.launch {
            habitRepository.archiveHabit(habitId)
            onArchived()
        }
    }

    fun restoreHabit() {
        viewModelScope.launch {
            habitRepository.restoreHabit(habitId)
            _feedback.value = "Alışkanlık tekrar aktif listeye alındı."
        }
    }

    fun pauseHabit(days: Int?) {
        val today = LocalDayHelper.todayEpochDay()
        val endDay = days?.let { today + it.toLong() - 1L }
        viewModelScope.launch {
            habitRepository.pauseHabit(habitId, today, endDay)
            _feedback.value = if (days != null) {
                "Alışkanlık $days gün boyunca ara moduna alındı. Puanın ve serin korunur."
            } else {
                "Alışkanlık süresiz ara moduna alındı. İstediğinde devam edebilirsin."
            }
        }
    }

    fun resumeHabit() {
        viewModelScope.launch {
            habitRepository.resumeHabit(habitId)
            _feedback.value = "Ara modu sonlandırıldı. Alışkanlık tekrar aktif."
        }
    }

    fun deleteHabitPermanently(onDeleted: () -> Unit) {
        viewModelScope.launch {
            habitRepository.deleteHabitPermanently(habitId)
            onDeleted()
        }
    }

    fun consumeFeedback() {
        _feedback.value = null
    }

    class Factory(
        private val habitId: Long,
        private val habitRepository: HabitRepository,
        private val awarenessRepository: AwarenessRepository,
        private val planAndInsightsRepository: PlanAndInsightsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HabitDetailViewModel(
                habitId = habitId,
                habitRepository = habitRepository,
                awarenessRepository = awarenessRepository,
                planAndInsightsRepository = planAndInsightsRepository
            ) as T
        }
    }
}
