package com.example.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ReminderMode
import com.example.data.local.ScorecardRating
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.data.local.entity.ScorecardItemEntity
import com.example.data.preferences.UserPreferencesStore
import com.example.domain.repository.AwarenessRepository
import com.example.domain.repository.HabitRepository
import com.example.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SuggestedIdentity(
    val title: String,
    val subtitle: String,
    val iconKey: String
)

data class OnboardingUiState(
    val stepIndex: Int = 0, // 0: Kimlik, 1: Skor Karti, 2: Farkindalik Ritmi, 3: Pil/Izin
    val selectedIdentities: Set<String> = setOf("Sakin ve farkında biri"),
    val customIdentityDraft: String = "",
    val customIdentities: List<String> = emptyList(),
    val scorecardDraft: String = "",
    val scorecardRatingDraft: ScorecardRating = ScorecardRating.NEUTRAL,
    val reminderEnabled: Boolean = true,
    val reminderMode: ReminderMode = ReminderMode.AWARENESS_INTERVAL,
    val intervalHours: Int = 3,
    val randomCountPerDay: Int = 4,
    val fixedSlotsLabel: String = "10:00, 14:30, 20:00",
    val quietStartMinute: Int = 22 * 60 + 30,
    val quietEndMinute: Int = 8 * 60,
    val customEmotionDraft: String = "",
    val customThoughtDraft: String = "",
    val isFinishing: Boolean = false
)

class OnboardingViewModel(
    private val habitRepository: HabitRepository,
    private val awarenessRepository: AwarenessRepository,
    private val reminderRepository: ReminderRepository,
    private val preferencesStore: UserPreferencesStore
) : ViewModel() {

    val suggestedIdentities = listOf(
        SuggestedIdentity("Sakin ve farkında biri", "Duygularını yargılamadan gözlemleyen", "spa"),
        SuggestedIdentity("Düzenli okuyan biri", "Her gün zihnini küçük sayfalarla besleyen", "menu_book"),
        SuggestedIdentity("Sağlıklı yaşayan bir sporcu", "Bedenine her gün küçük hareketlerle oy veren", "directions_run"),
        SuggestedIdentity("Üretken ve odaklı biri", "Dikkatini bilinçli şekilde yöneten", "bolt"),
        SuggestedIdentity("Şefkatli ve dengeli biri", "Aksadığında kendine suçluluk değil toparlanma sunan", "favorite")
    )

    val starterScorecardSuggestions = listOf(
        "Uyanınca hemen telefona bakmak" to ScorecardRating.NEGATIVE,
        "Sabah bir bardak su içmek" to ScorecardRating.POSITIVE,
        "Öğle arası kısa yürüyüş yapmak" to ScorecardRating.POSITIVE,
        "Gece geç saatte ekran kaydırmak" to ScorecardRating.NEGATIVE,
        "Günlük kahve / çay molası" to ScorecardRating.NEUTRAL
    )

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    val scorecardItems: StateFlow<List<ScorecardItemEntity>> = habitRepository.observeScorecardItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun nextStep() {
        _uiState.update { it.copy(stepIndex = (it.stepIndex + 1).coerceAtMost(3)) }
    }

    fun previousStep() {
        _uiState.update { it.copy(stepIndex = (it.stepIndex - 1).coerceAtLeast(0)) }
    }

    fun toggleIdentity(title: String) {
        _uiState.update { state ->
            val updated = state.selectedIdentities.toMutableSet()
            if (!updated.add(title)) updated.remove(title)
            state.copy(selectedIdentities = updated)
        }
    }

    fun updateCustomIdentityDraft(value: String) {
        _uiState.update { it.copy(customIdentityDraft = value) }
    }

    fun addCustomIdentity() {
        val trimmed = _uiState.value.customIdentityDraft.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                customIdentities = (state.customIdentities + trimmed).distinct(),
                selectedIdentities = state.selectedIdentities + trimmed,
                customIdentityDraft = ""
            )
        }
    }

    fun updateScorecardDraft(value: String) {
        _uiState.update { it.copy(scorecardDraft = value) }
    }

    fun updateScorecardRating(rating: ScorecardRating) {
        _uiState.update { it.copy(scorecardRatingDraft = rating) }
    }

    fun addScorecardEntry(behavior: String = _uiState.value.scorecardDraft, rating: ScorecardRating = _uiState.value.scorecardRatingDraft) {
        val trimmed = behavior.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            habitRepository.addScorecardItem(trimmed, rating)
            if (behavior == _uiState.value.scorecardDraft) {
                _uiState.update { it.copy(scorecardDraft = "") }
            }
        }
    }

    fun removeScorecardEntry(id: Long) {
        viewModelScope.launch { habitRepository.deleteScorecardItem(id) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        _uiState.update { it.copy(reminderEnabled = enabled) }
    }

    fun setReminderMode(mode: ReminderMode) {
        _uiState.update { it.copy(reminderMode = mode) }
    }

    fun setIntervalHours(hours: Int) {
        _uiState.update { it.copy(intervalHours = hours.coerceIn(1, 6)) }
    }

    fun setRandomCount(count: Int) {
        _uiState.update { it.copy(randomCountPerDay = count.coerceIn(1, 8)) }
    }

    fun updateCustomEmotionDraft(value: String) {
        _uiState.update { it.copy(customEmotionDraft = value) }
    }

    fun addCustomEmotion() {
        val text = _uiState.value.customEmotionDraft.trim()
        if (text.isEmpty()) return
        viewModelScope.launch {
            awarenessRepository.addEmotionTag(text)
            _uiState.update { it.copy(customEmotionDraft = "") }
        }
    }

    fun updateCustomThoughtDraft(value: String) {
        _uiState.update { it.copy(customThoughtDraft = value) }
    }

    fun addCustomThought() {
        val text = _uiState.value.customThoughtDraft.trim()
        if (text.isEmpty()) return
        viewModelScope.launch {
            awarenessRepository.addAutomaticThought(text, categoryId = null)
            _uiState.update { it.copy(customThoughtDraft = "") }
        }
    }

    fun finishOnboarding(onCompleted: () -> Unit) {
        val state = _uiState.value
        if (state.isFinishing) return
        _uiState.update { it.copy(isFinishing = true) }

        viewModelScope.launch {
            val chosen = state.selectedIdentities.ifEmpty { setOf("Sakin ve farkında biri") }
            chosen.forEach { title ->
                val suggestion = suggestedIdentities.firstOrNull { it.title == title }
                habitRepository.addIdentity(
                    title = title,
                    subtitle = suggestion?.subtitle ?: "Her küçük adımla güçlenen kimlik",
                    iconKey = suggestion?.iconKey ?: "spa"
                )
            }

            reminderRepository.saveSchedule(
                ReminderScheduleEntity(
                    id = 1,
                    mode = state.reminderMode,
                    habitId = null,
                    label = "Gün İçi Farkındalık",
                    startMinute = 9 * 60,
                    endMinute = 21 * 60 + 30,
                    intervalMinutes = state.intervalHours * 60,
                    fixedMinutesCsv = "600,870,1200", // 10:00, 14:30, 20:00
                    randomCountPerDay = state.randomCountPerDay,
                    minGapMinutes = 60,
                    quietStartMinute = state.quietStartMinute,
                    quietEndMinute = state.quietEndMinute,
                    isEnabled = state.reminderEnabled
                )
            )

            preferencesStore.setOnboardingCompleted(true)
            _uiState.update { it.copy(isFinishing = false) }
            onCompleted()
        }
    }

    class Factory(
        private val habitRepository: HabitRepository,
        private val awarenessRepository: AwarenessRepository,
        private val reminderRepository: ReminderRepository,
        private val preferencesStore: UserPreferencesStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            OnboardingViewModel(habitRepository, awarenessRepository, reminderRepository, preferencesStore) as T
    }
}
