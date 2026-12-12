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
import com.example.domain.model.AwarenessDayBonusInfo
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.IdentityEvolutionSnapshot
import com.example.domain.model.LocalDayHelper
import com.example.domain.repository.AwarenessRepository
import com.example.domain.repository.HabitRepository
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VotePulseEvent(
    val identityName: String?,
    val rewardHint: String?,
    val customMessage: String? = null,
    val token: Long = System.currentTimeMillis()
)

data class TodayUiState(
    val identities: List<IdentityEntity> = emptyList(),
    val totalVotes: Int = 0,
    val selectedIdentityFilterId: Long? = null,
    val habits: List<HabitDashboardItem> = emptyList(),
    val allActiveHabits: List<HabitDashboardItem> = emptyList(),
    val totalHabitsCount: Int = 0,
    val completedTodayCount: Int = 0,
    val bestActiveStreak: Int = 0,
    val evolution: IdentityEvolutionSnapshot = IdentityEvolutionEngine.evaluate(
        habits = emptyList(),
        awarenessByDay = emptyMap(),
        restDayEpochDays = emptySet()
    ),
    val activeUrgeHabit: HabitDashboardItem? = null,
    val isUrgeSheetOpen: Boolean = false,
    val votePulseEvent: VotePulseEvent? = null,
    val highlightedHabitId: Long? = null,
    val preferences: UserPreferences = UserPreferences()
)

class TodayViewModel(
    private val habitRepository: HabitRepository,
    private val preferencesStore: UserPreferencesStore,
    private val awarenessRepository: AwarenessRepository? = null,
    private val onSeedSampleData: suspend () -> Boolean = { false }
) : ViewModel() {

    private val selectedIdentityFilter = MutableStateFlow<Long?>(null)
    private val activeUrgeHabitId = MutableStateFlow<Long?>(null)
    private val generalUrgeSheetOpen = MutableStateFlow(false)
    private val votePulse = MutableStateFlow<VotePulseEvent?>(null)
    private val highlightedHabit = MutableStateFlow<Long?>(null)

    private val trLocale = Locale.forLanguageTag("tr-TR")

    private val awarenessByDayFlow = awarenessRepository
        ?.observeAllEntries()
        ?.map { entries ->
            entries.groupBy { LocalDayHelper.todayEpochDay(it.createdAt) }
                .mapValues { (_, dayEntries) ->
                    val hasUrge = dayEntries.any { entry ->
                        entry.isUrgeTriggered ||
                            entry.thoughtCategoryName?.lowercase(trLocale)?.contains("dürtü") == true
                    }
                    AwarenessDayBonusInfo(
                        hasEntry = dayEntries.isNotEmpty(),
                        hasUrge = hasUrge
                    )
                }
        }
        ?: flowOf(emptyMap())

    private val extraFlow = combine(
        selectedIdentityFilter,
        combine(activeUrgeHabitId, generalUrgeSheetOpen) { urgeId, isGeneral -> urgeId to isGeneral },
        votePulse,
        highlightedHabit,
        preferencesStore.preferencesFlow
    ) { filterId, urgePair, pulse, highlightId, prefs ->
        ExtraTodayState(filterId, urgePair.first, urgePair.second, pulse, highlightId, prefs)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        habitRepository.observeIdentities(),
        habitRepository.observeTotalVotes(),
        habitRepository.observeDashboardHabits(),
        awarenessByDayFlow,
        extraFlow
    ) { identities, totalVotes, allHabits, awarenessByDay, extra ->
        val orderMap = extra.prefs.habitSortOrderIds.withIndex().associate { it.value to it.index }
        val orderedAllHabits = if (orderMap.isEmpty()) {
            allHabits
        } else {
            allHabits.sortedWith(compareBy<HabitDashboardItem> { orderMap[it.habit.id] ?: Int.MAX_VALUE })
        }
        val filtered = if (extra.filterId == null) {
            orderedAllHabits
        } else {
            orderedAllHabits.filter { it.habit.identityId == extra.filterId }
        }
        val completedCount = orderedAllHabits.count {
            it.todayStatus == HabitLogStatus.FULL ||
                it.todayStatus == HabitLogStatus.TWO_MINUTE ||
                it.todayStatus == HabitLogStatus.AVOIDED
        }
        val bestStreak = orderedAllHabits.maxOfOrNull { it.activeStreakDays } ?: 0
        val evolution = IdentityEvolutionEngine.evaluate(
            habits = orderedAllHabits,
            awarenessByDay = awarenessByDay,
            restDayEpochDays = extra.prefs.restDayEpochDays
        )
        TodayUiState(
            identities = identities,
            totalVotes = totalVotes,
            selectedIdentityFilterId = extra.filterId,
            habits = filtered,
            allActiveHabits = orderedAllHabits,
            totalHabitsCount = orderedAllHabits.size,
            completedTodayCount = completedCount,
            bestActiveStreak = bestStreak,
            evolution = evolution,
            activeUrgeHabit = extra.urgeId?.let { id -> orderedAllHabits.firstOrNull { it.habit.id == id } },
            isUrgeSheetOpen = extra.urgeId != null || extra.isGeneralUrgeOpen,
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

    fun setRankCardExpanded(expanded: Boolean) {
        viewModelScope.launch { preferencesStore.setRankCardExpanded(expanded) }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { preferencesStore.setThemePreference(pref) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setDynamicColorEnabled(enabled) }
    }

    fun setNextRankRewardText(text: String) {
        viewModelScope.launch { preferencesStore.setNextRankRewardText(text) }
    }

    fun toggleTodayRestDay() {
        viewModelScope.launch {
            val today = LocalDayHelper.todayEpochDay()
            val dow = LocalDayHelper.dayOfWeekIndexFromEpochDay(today)
            val weekStart = today - dow.toLong()
            preferencesStore.toggleRestDay(todayEpochDay = today, weekStartEpochDay = weekStart)
        }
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

    fun toggleHabitNo(item: HabitDashboardItem) {
        val wasAlreadySkipped = item.todayStatus == HabitLogStatus.SKIPPED
        viewModelScope.launch {
            habitRepository.toggleHabitCompletion(
                habitId = item.habit.id,
                status = HabitLogStatus.SKIPPED,
                dateEpochDay = LocalDayHelper.todayEpochDay()
            )
            if (!wasAlreadySkipped) {
                val msg = if (item.habit.type == com.example.data.local.HabitType.BAD) {
                    IdentityEvolutionEngine.MSG_QUIT_SLIP
                } else {
                    IdentityEvolutionEngine.MSG_BUILD_MISS
                }
                showCoachingMessage(msg)
            }
        }
    }

    fun saveTodayNumericValue(
        item: HabitDashboardItem,
        value: Double,
        note: String = item.todayNote
    ) {
        val isBad = item.habit.type == com.example.data.local.HabitType.BAD
        val target = item.habit.targetValue
        val status = when {
            isBad -> if (target != null && value <= target) HabitLogStatus.AVOIDED else HabitLogStatus.SKIPPED
            target != null && value >= target -> HabitLogStatus.FULL
            value > 0.0 -> HabitLogStatus.TWO_MINUTE
            else -> HabitLogStatus.SKIPPED
        }
        viewModelScope.launch {
            val earnedVote = habitRepository.logHabitWithValue(
                habitId = item.habit.id,
                status = status,
                dateEpochDay = LocalDayHelper.todayEpochDay(),
                measuredValue = value.coerceAtLeast(0.0),
                note = note
            )
            if (earnedVote) {
                showVotePulse(
                    identityName = item.identity?.title,
                    rewardHint = item.habit.microRewardText.takeIf { it.isNotBlank() }
                )
            } else if (status == HabitLogStatus.SKIPPED) {
                val msg = if (isBad) {
                    IdentityEvolutionEngine.MSG_QUIT_SLIP
                } else {
                    IdentityEvolutionEngine.MSG_BUILD_MISS
                }
                showCoachingMessage(msg)
            }
        }
    }

    /**
     * Kucuk kontrol modalindan tek seferde Evet/Hayir + istege bagli deger + gunluk not kaydeder.
     */
    fun saveQuickCheckIn(
        item: HabitDashboardItem,
        selectedStatus: HabitLogStatus?,
        newMeasuredValue: Double?,
        note: String
    ) {
        val today = LocalDayHelper.todayEpochDay()
        val isBad = item.habit.type == com.example.data.local.HabitType.BAD
        val target = item.habit.targetValue
        val trimmedNote = note.trim()

        viewModelScope.launch {
            val effectiveValue = newMeasuredValue?.coerceAtLeast(0.0)

            val resolvedStatus = when {
                selectedStatus != null -> selectedStatus
                effectiveValue != null -> when {
                    isBad -> if (target != null && effectiveValue <= target) HabitLogStatus.AVOIDED else HabitLogStatus.SKIPPED
                    target != null && effectiveValue >= target -> HabitLogStatus.FULL
                    effectiveValue > 0.0 -> HabitLogStatus.TWO_MINUTE
                    else -> HabitLogStatus.SKIPPED
                }
                else -> null
            }

            if (resolvedStatus == null) {
                // Kullanici secimi temizlediyse ve mevcut not varsa sadece notu guncelle, yoksa gunluk kaydi kaldir
                if (item.todayStatus != null && trimmedNote.isEmpty() && effectiveValue == null) {
                    habitRepository.toggleHabitCompletion(
                        habitId = item.habit.id,
                        status = item.todayStatus,
                        dateEpochDay = today
                    )
                } else if (trimmedNote != item.todayNote) {
                    habitRepository.saveDailyLogNote(item.habit.id, today, trimmedNote)
                }
                return@launch
            }

            val earnedVote = habitRepository.logHabitWithValue(
                habitId = item.habit.id,
                status = resolvedStatus,
                dateEpochDay = today,
                measuredValue = effectiveValue,
                note = trimmedNote
            )
            if (earnedVote && resolvedStatus != HabitLogStatus.SKIPPED) {
                showVotePulse(
                    identityName = item.identity?.title,
                    rewardHint = item.habit.microRewardText.takeIf { it.isNotBlank() }
                )
            }
        }
    }

    fun moveHabitOrder(habitId: Long, delta: Int) {
        val currentIds = uiState.value.allActiveHabits.map { it.habit.id }.toMutableList()
        val fromIdx = currentIds.indexOf(habitId)
        if (fromIdx == -1) return
        val toIdx = (fromIdx + delta).coerceIn(0, currentIds.lastIndex)
        if (fromIdx == toIdx) return
        val moved = currentIds.removeAt(fromIdx)
        currentIds.add(toIdx, moved)
        viewModelScope.launch {
            preferencesStore.setHabitSortOrderIds(currentIds)
        }
    }

    fun saveCustomHabitOrder(orderedIds: List<Long>) {
        viewModelScope.launch {
            preferencesStore.setHabitSortOrderIds(orderedIds)
        }
    }

    fun applyGoldilocksStage(habitId: Long, newStage: Int) {
        viewModelScope.launch {
            habitRepository.adjustHabitStage(habitId, newStage)
        }
    }

    fun openUrgeDelay(habitId: Long) {
        activeUrgeHabitId.value = habitId
        generalUrgeSheetOpen.value = true
    }

    fun openGeneralUrgeDelay() {
        val firstBad = uiState.value.allActiveHabits.firstOrNull {
            it.habit.type == com.example.data.local.HabitType.BAD
        }
        activeUrgeHabitId.value = firstBad?.habit?.id
        generalUrgeSheetOpen.value = true
    }

    fun dismissUrgeDelay() {
        activeUrgeHabitId.value = null
        generalUrgeSheetOpen.value = false
    }

    fun recordUrgeOvercome(item: HabitDashboardItem?) {
        activeUrgeHabitId.value = null
        generalUrgeSheetOpen.value = false
        if (item != null && item.habit.targetValue == null) {
            toggleHabit(item, HabitLogStatus.AVOIDED)
        } else {
            showVotePulse(
                identityName = item?.habit?.title ?: "Dürtü Atlatıldı",
                rewardHint = "10 saniye durup kontrolü korudun."
            )
        }
    }

    fun updateHabitQuick(
        item: HabitDashboardItem,
        title: String,
        iconKey: String,
        targetValue: Double?,
        targetUnit: String,
        frequencyPerWeek: Int,
        twoMinuteOrBenefit: String
    ) {
        val h = item.habit
        val isBad = h.type == com.example.data.local.HabitType.BAD
        viewModelScope.launch {
            habitRepository.updateHabitDetails(
                habitId = h.id,
                draft = com.example.domain.model.HabitEditDraft(
                    title = title.trim().ifBlank { h.title },
                    promptQuestion = h.promptQuestion,
                    drivingReasons = h.drivingReasons,
                    obstaclePlan = h.obstaclePlan,
                    cueLocation = h.cueLocation,
                    triggerEnvironmentNote = h.triggerEnvironmentNote,
                    temptationBundle = h.temptationBundle,
                    motivationRitual = h.motivationRitual,
                    avoidanceBenefitLabel = if (isBad) twoMinuteOrBenefit.trim() else h.avoidanceBenefitLabel,
                    twoMinuteVersion = if (!isBad) twoMinuteOrBenefit.trim() else h.twoMinuteVersion,
                    commitmentNote = h.commitmentNote,
                    microRewardText = h.microRewardText,
                    targetValue = targetValue,
                    targetUnit = if (targetValue != null) targetUnit.trim() else "",
                    frequencyPerWeek = frequencyPerWeek.coerceIn(1, 7),
                    iconKey = iconKey.trim()
                )
            )
            showVotePulse(
                identityName = title.trim().ifBlank { h.title },
                rewardHint = "Alışkanlık güncellendi."
            )
        }
    }

    fun archiveHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.archiveHabit(habitId)
            showVotePulse(
                identityName = "Liste Sadeleştirildi",
                rewardHint = "Alışkanlık arşivlendi; geçmiş kayıtların güvende."
            )
        }
    }

    fun addRecommendedHabit(spec: RecommendedHabitSpec) {
        viewModelScope.launch {
            val identities = uiState.value.identities
            val matchedIdentity = identities.firstOrNull {
                it.title.lowercase(java.util.Locale("tr", "TR")).contains(spec.preferredIdentityKeyword)
            } ?: identities.firstOrNull()
            habitRepository.createHabit(spec.toCreateDraft(matchedIdentity?.id))
            showVotePulse(
                identityName = spec.title,
                rewardHint = if (spec.type == com.example.data.local.HabitType.BAD) {
                    "Bırakma takibine eklendi."
                } else {
                    "Alışkanlık listene eklendi."
                }
            )
        }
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

    private fun showCoachingMessage(message: String) {
        val event = VotePulseEvent(identityName = null, rewardHint = null, customMessage = message)
        votePulse.value = event
        viewModelScope.launch {
            delay(3600)
            votePulse.update { current -> if (current?.token == event.token) null else current }
        }
    }

    private data class ExtraTodayState(
        val filterId: Long?,
        val urgeId: Long?,
        val isGeneralUrgeOpen: Boolean,
        val pulse: VotePulseEvent?,
        val highlightId: Long?,
        val prefs: UserPreferences
    )

    class Factory(
        private val habitRepository: HabitRepository,
        private val preferencesStore: UserPreferencesStore,
        private val awarenessRepository: AwarenessRepository? = null,
        private val onSeedSampleData: suspend () -> Boolean = { false }
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TodayViewModel(habitRepository, preferencesStore, awarenessRepository, onSeedSampleData) as T
    }
}
