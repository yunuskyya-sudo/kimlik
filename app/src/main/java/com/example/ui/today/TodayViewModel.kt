package com.example.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.HabitLogStatus
import com.example.data.local.entity.IdentityEntity
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitLayoutStyle
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesStore
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.domain.repository.HabitRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VotePulseEvent(
    val identityName: String?,
    val rewardHint: String?,
    val token: Long = System.currentTimeMillis()
)

data class TodayUiState(
    val identities: List<IdentityEntity> = emptyList(),
    val totalVotes: Int = 0,
    val selectedIdentityFilterId: Long? = null,
    val habits: List<HabitDashboardItem> = emptyList(),
    val completedTodayCount: Int = 0,
    val activeUrgeHabit: HabitDashboardItem? = null,
    val votePulseEvent: VotePulseEvent? = null,
    val highlightedHabitId: Long? = null,
    val preferences: UserPreferences = UserPreferences()
)

class TodayViewModel(
    private val habitRepository: HabitRepository,
    private val preferencesStore: UserPreferencesStore,
    private val onSeedSampleData: suspend () -> Boolean = { false }
) : ViewModel() {

    private val selectedIdentityFilter = MutableStateFlow<Long?>(null)
    private val activeUrgeHabitId = MutableStateFlow<Long?>(null)
    private val votePulse = MutableStateFlow<VotePulseEvent?>(null)
    private val highlightedHabit = MutableStateFlow<Long?>(null)

    private val extraFlow = combine(
        selectedIdentityFilter,
        activeUrgeHabitId,
        votePulse,
        highlightedHabit,
        preferencesStore.preferencesFlow
    ) { filterId, urgeId, pulse, highlightId, prefs ->
        ExtraTodayState(filterId, urgeId, pulse, highlightId, prefs)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        habitRepository.observeIdentities(),
        habitRepository.observeTotalVotes(),
        habitRepository.observeDashboardHabits(),
        extraFlow
    ) { identities, totalVotes, allHabits, extra ->
        val filtered = if (extra.filterId == null) {
            allHabits
        } else {
            allHabits.filter { it.habit.identityId == extra.filterId }
        }
        val completedCount = allHabits.count {
            it.todayStatus == HabitLogStatus.FULL ||
                it.todayStatus == HabitLogStatus.TWO_MINUTE ||
                it.todayStatus == HabitLogStatus.AVOIDED
        }
        TodayUiState(
            identities = identities,
            totalVotes = totalVotes,
            selectedIdentityFilterId = extra.filterId,
            habits = filtered,
            completedTodayCount = completedCount,
            activeUrgeHabit = extra.urgeId?.let { id -> allHabits.firstOrNull { it.habit.id == id } },
            votePulseEvent = extra.pulse,
            highlightedHabitId = extra.highlightId,
            preferences = extra.prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodayUiState()
    )

    fun selectIdentityFilter(identityId: Long?) {
        selectedIdentityFilter.value = if (selectedIdentityFilter.value == identityId) null else identityId
    }

    fun highlightHabitFromDeepLink(habitId: Long?) {
        highlightedHabit.value = habitId
    }

    fun setHabitLayoutStyle(style: HabitLayoutStyle) {
        viewModelScope.launch { preferencesStore.setHabitLayoutStyle(style) }
    }

    fun setColorPalette(palette: AppColorPalette) {
        viewModelScope.launch { preferencesStore.setColorPalette(palette) }
    }

    fun setCardDesignStyle(style: CardDesignStyle) {
        viewModelScope.launch { preferencesStore.setCardDesignStyle(style) }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { preferencesStore.setThemePreference(pref) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setDynamicColorEnabled(enabled) }
    }

    fun toggleHabit(item: HabitDashboardItem, status: HabitLogStatus) {
        viewModelScope.launch {
            val earnedVote = habitRepository.toggleHabitCompletion(
                habitId = item.habit.id,
                status = status,
                dateEpochDay = LocalDayHelper.todayEpochDay()
            )
            if (earnedVote) {
                showVotePulse(
                    identityName = item.identity?.title,
                    rewardHint = item.habit.microRewardText.takeIf { it.isNotBlank() }
                )
            }
        }
    }

    fun applyGoldilocksStage(habitId: Long, newStage: Int) {
        viewModelScope.launch {
            habitRepository.adjustHabitStage(habitId, newStage)
        }
    }

    fun openUrgeDelay(habitId: Long) {
        activeUrgeHabitId.value = habitId
    }

    fun dismissUrgeDelay() {
        activeUrgeHabitId.value = null
    }

    fun recordUrgeOvercome(item: HabitDashboardItem) {
        activeUrgeHabitId.value = null
        toggleHabit(item, HabitLogStatus.AVOIDED)
    }

    fun archiveHabit(habitId: Long) {
        viewModelScope.launch { habitRepository.archiveHabit(habitId) }
    }

    fun loadSampleData() {
        viewModelScope.launch { onSeedSampleData() }
    }

    private fun showVotePulse(identityName: String?, rewardHint: String?) {
        val event = VotePulseEvent(identityName, rewardHint)
        votePulse.value = event
        viewModelScope.launch {
            delay(2600)
            votePulse.update { current -> if (current?.token == event.token) null else current }
        }
    }

    private data class ExtraTodayState(
        val filterId: Long?,
        val urgeId: Long?,
        val pulse: VotePulseEvent?,
        val highlightId: Long?,
        val prefs: UserPreferences
    )

    class Factory(
        private val habitRepository: HabitRepository,
        private val preferencesStore: UserPreferencesStore,
        private val onSeedSampleData: suspend () -> Boolean = { false }
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TodayViewModel(habitRepository, preferencesStore, onSeedSampleData) as T
    }
}
