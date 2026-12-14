package com.example.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitRoutineEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.RewardVaultEntryEntity
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitLayoutStyle
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.PlanAndInsightsRepository
import com.example.data.repository.SmokingSavingsSummary
import com.example.domain.model.AwarenessDayBonusInfo
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.IdentityEvolutionSnapshot
import com.example.domain.model.IdentityStageSpec
import com.example.domain.model.LocalDayHelper
import com.example.domain.model.MilestoneBadgeEngine
import com.example.domain.model.MilestoneEvaluationResult
import com.example.domain.model.MotivationProjectionEngine
import com.example.domain.model.NextStageForecast
import com.example.domain.model.StageTransitionOutcome
import com.example.domain.model.WeeklySummaryBuilder
import com.example.domain.model.WeeklySummaryData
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
    val isPositive: Boolean = true,
    val token: Long = System.currentTimeMillis()
)

data class TodayUiState(
    val identities: List<IdentityEntity> = emptyList(),
    val totalVotes: Int = 0,
    val selectedIdentityFilterId: Long? = null,
    val habits: List<HabitDashboardItem> = emptyList(),
    val allActiveHabits: List<HabitDashboardItem> = emptyList(),
    val archivedHabits: List<HabitEntity> = emptyList(),
    val totalHabitsCount: Int = 0,
    val completedTodayCount: Int = 0,
    val bestActiveStreak: Int = 0,
    val evolution: IdentityEvolutionSnapshot = IdentityEvolutionEngine.evaluate(
        habits = emptyList(),
        awarenessByDay = emptyMap(),
        restDayEpochDays = emptySet()
    ),
    val nextStageForecast: NextStageForecast = NextStageForecast(
        nextStage = null,
        recent7DayAvgScore = 0.0,
        estimatedDaysRemaining = null
    ),
    val milestones: MilestoneEvaluationResult = MilestoneEvaluationResult(
        allBadges = emptyList(),
        newlyUnlockedIds = emptySet(),
        newlyUnlockedBadges = emptyList(),
        unlockedCount = 0
    ),
    val weeklySummary: WeeklySummaryData = WeeklySummaryBuilder.build(
        IdentityEvolutionEngine.evaluate(emptyList(), emptyMap(), emptySet())
    ),
    val smokingSavings: SmokingSavingsSummary? = null,
    val pendingStageCelebration: IdentityStageSpec? = null,
    val comebackBannerStageTitle: String? = null,
    val showFullDayBadgeToday: Boolean = false,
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
    private val planAndInsightsRepository: PlanAndInsightsRepository? = null,
    private val onSeedSampleData: suspend () -> Boolean = { false }
) : ViewModel() {

    private val selectedIdentityFilter = MutableStateFlow<Long?>(null)
    private val activeUrgeHabitId = MutableStateFlow<Long?>(null)
    private val generalUrgeSheetOpen = MutableStateFlow(false)
    private val votePulse = MutableStateFlow<VotePulseEvent?>(null)
    private val highlightedHabit = MutableStateFlow<Long?>(null)
    private val pendingStageCelebration = MutableStateFlow<IdentityStageSpec?>(null)
    private val comebackBannerStageTitle = MutableStateFlow<String?>(null)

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

    private val smokingSavingsFlow = planAndInsightsRepository
        ?.observeInsightsSummary()
        ?.map { it.smokingSavings }
        ?: flowOf(null)

    val routines: StateFlow<List<HabitRoutineEntity>> =
        (planAndInsightsRepository?.observeRoutines() ?: flowOf(emptyList()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    val rewardVaultEntries: StateFlow<List<RewardVaultEntryEntity>> =
        (planAndInsightsRepository?.observeRewardVaultEntries() ?: flowOf(emptyList()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    private val motivationOverlayFlow = combine(
        pendingStageCelebration,
        comebackBannerStageTitle,
        smokingSavingsFlow
    ) { celebration, comeback, savings ->
        Triple(celebration, comeback, savings)
    }

    private val extraFlow = combine(
        selectedIdentityFilter,
        combine(activeUrgeHabitId, generalUrgeSheetOpen) { urgeId, isGeneral -> urgeId to isGeneral },
        votePulse,
        highlightedHabit,
        combine(preferencesStore.preferencesFlow, motivationOverlayFlow) { prefs, overlay -> prefs to overlay }
    ) { filterId, urgePair, pulse, highlightId, prefsAndOverlay ->
        val (prefs, overlay) = prefsAndOverlay
        ExtraTodayState(
            filterId = filterId,
            urgeId = urgePair.first,
            isGeneralUrgeOpen = urgePair.second,
            pulse = pulse,
            highlightId = highlightId,
            prefs = prefs,
            pendingCelebration = overlay.first,
            comebackStageTitle = overlay.second,
            smokingSavings = overlay.third
        )
    }

    val uiState: StateFlow<TodayUiState> = combine(
        habitRepository.observeIdentities(),
        habitRepository.observeTotalVotes(),
        combine(
            habitRepository.observeDashboardHabits(),
            habitRepository.observeArchivedHabits()
        ) { active, archived -> active to archived },
        awarenessByDayFlow,
        extraFlow
    ) { identities, totalVotes, habitsPair, awarenessByDay, extra ->
        val (allHabits, archivedHabits) = habitsPair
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
        val today = LocalDayHelper.todayEpochDay()
        val scheduledTodayHabits = orderedAllHabits.filter {
            it.habit.isScheduledOnEpochDay(today) || it.todayStatus != null
        }
        val completedCount = scheduledTodayHabits.count {
            it.todayStatus == HabitLogStatus.FULL ||
                it.todayStatus == HabitLogStatus.TWO_MINUTE ||
                it.todayStatus == HabitLogStatus.AVOIDED
        }
        val unloggedCount = scheduledTodayHabits.count { it.todayStatus == null }
        val bestStreak = orderedAllHabits.maxOfOrNull { it.activeStreakDays } ?: 0
        val evolution = IdentityEvolutionEngine.evaluate(
            habits = orderedAllHabits,
            awarenessByDay = awarenessByDay,
            restDayEpochDays = extra.prefs.restDayEpochDays
        )
        val forecast = MotivationProjectionEngine.estimateDaysToNextStage(
            evolution = evolution,
            remainingUnloggedHabitsToday = unloggedCount
        )
        val milestones = MilestoneBadgeEngine.evaluate(
            habits = orderedAllHabits,
            smokingSavings = extra.smokingSavings,
            alreadyEarnedIds = extra.prefs.earnedMilestoneIds
        )
        val weeklySummary = WeeklySummaryBuilder.build(evolution)
        val showFullDayBadge = evolution.todaySuccessPercent >= 100 && orderedAllHabits.isNotEmpty() ||
            (extra.prefs.lastFullDayBadgeEpochDay == today && evolution.todaySuccessPercent >= 100)

        TodayUiState(
            identities = identities,
            totalVotes = totalVotes,
            selectedIdentityFilterId = extra.filterId,
            habits = filtered,
            allActiveHabits = orderedAllHabits,
            archivedHabits = archivedHabits,
            totalHabitsCount = scheduledTodayHabits.size,
            completedTodayCount = completedCount,
            bestActiveStreak = bestStreak,
            evolution = evolution,
            nextStageForecast = forecast,
            milestones = milestones,
            weeklySummary = weeklySummary,
            smokingSavings = extra.smokingSavings,
            pendingStageCelebration = extra.pendingCelebration,
            comebackBannerStageTitle = extra.comebackStageTitle,
            showFullDayBadgeToday = showFullDayBadge,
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

    init {
        viewModelScope.launch {
            uiState.collect { state ->
                if (state.allActiveHabits.isEmpty()) return@collect
                val prefs = state.preferences
                val currentStage = state.evolution.currentStage
                val today = LocalDayHelper.todayEpochDay()

                // 1. Evre yukseltme kutlamasi veya geri donus banner'i (her evre yalnizca 1 kez)
                if (prefs.lastKnownStageLevel <= 0) {
                    preferencesStore.setLastKnownStageLevel(currentStage.level)
                } else if (currentStage.level < prefs.lastKnownStageLevel) {
                    preferencesStore.setLastKnownStageLevel(currentStage.level)
                } else if (currentStage.level > prefs.lastKnownStageLevel) {
                    when (
                        MotivationProjectionEngine.evaluateStageTransition(
                            currentStageLevel = currentStage.level,
                            lastKnownStageLevel = prefs.lastKnownStageLevel,
                            celebratedStageLevels = prefs.celebratedStageLevels,
                            celebrationsEnabled = prefs.celebrationsEnabled
                        )
                    ) {
                        StageTransitionOutcome.CELEBRATE_FIRST_TIME -> {
                            if (pendingStageCelebration.value?.level != currentStage.level) {
                                pendingStageCelebration.value = currentStage
                            }
                        }
                        StageTransitionOutcome.COMEBACK_BANNER -> {
                            comebackBannerStageTitle.value = currentStage.title
                            preferencesStore.setLastKnownStageLevel(currentStage.level)
                        }
                        StageTransitionOutcome.NONE -> {
                            preferencesStore.setLastKnownStageLevel(currentStage.level)
                        }
                    }
                }

                // 2. Yeni acilan kilometre taslarini bir kez kalici olarak kaydet
                if (state.milestones.newlyUnlockedIds.isNotEmpty()) {
                    preferencesStore.recordEarnedMilestones(state.milestones.newlyUnlockedIds)
                }

                // 3. Gunluk %100 "Tam gun" rozetini gunde bir kez kaydet
                if (state.evolution.todaySuccessPercent >= 100 &&
                    prefs.lastFullDayBadgeEpochDay != today
                ) {
                    preferencesStore.setLastFullDayBadgeEpochDay(today)
                }
            }
        }
    }

    fun claimStageCelebration(level: Int) {
        val claimedStage = pendingStageCelebration.value
            ?: IdentityEvolutionEngine.stages.firstOrNull { it.level == level }
        val customReward = uiState.value.preferences.nextRankRewardText.trim()
        pendingStageCelebration.value = null
        viewModelScope.launch {
            preferencesStore.markStageCelebrated(level)
            if (claimedStage != null) {
                planAndInsightsRepository?.upsertRewardVaultEntry(
                    sourceKey = "stage_${claimedStage.level}",
                    title = "Evre ${claimedStage.romanNumeral} · ${claimedStage.title}",
                    rewardText = customReward.ifBlank { claimedStage.defaultReward },
                    category = "EVRE",
                    isClaimed = true
                )
            }
        }
    }

    fun saveRoutine(
        id: Long,
        name: String,
        slot: String,
        habitIds: List<Long>,
        stepMinutes: List<Int>,
        createdAt: Long
    ) {
        viewModelScope.launch {
            planAndInsightsRepository?.saveRoutine(
                id = id,
                name = name,
                slot = slot,
                habitIds = habitIds,
                stepMinutes = stepMinutes,
                createdAt = createdAt
            )
            showPositiveToast("Rutin kaydedildi")
        }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch {
            planAndInsightsRepository?.deleteRoutine(routineId)
            showPositiveToast("Rutin silindi")
        }
    }

    fun upsertRewardVaultEntry(
        sourceKey: String,
        title: String,
        rewardText: String,
        category: String,
        isClaimed: Boolean,
        memoryNote: String
    ) {
        viewModelScope.launch {
            planAndInsightsRepository?.upsertRewardVaultEntry(
                sourceKey = sourceKey,
                title = title,
                rewardText = rewardText,
                category = category,
                isClaimed = isClaimed,
                memoryNote = memoryNote
            )
        }
    }

    fun updateRewardVaultDetails(
        entry: RewardVaultEntryEntity,
        rewardText: String,
        memoryNote: String,
        isClaimed: Boolean
    ) {
        viewModelScope.launch {
            planAndInsightsRepository?.updateRewardVaultDetails(
                entry = entry,
                rewardText = rewardText,
                memoryNote = memoryNote,
                isClaimed = isClaimed
            )
        }
    }

    fun deleteRewardVaultEntry(entryId: Long) {
        viewModelScope.launch {
            planAndInsightsRepository?.deleteRewardVaultEntry(entryId)
        }
    }

    fun dismissComebackBanner() {
        comebackBannerStageTitle.value = null
    }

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

    fun setPersonalManifesto(text: String) {
        viewModelScope.launch {
            preferencesStore.setPersonalManifesto(text)
            showPositiveToast(if (text.isBlank()) "Manifesto temizlendi" else "Manifeston kaydedildi")
        }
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
                showInstantVoteToast(item)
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
                val msg = if (item.habit.type == HabitType.BAD) {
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
        val isBad = item.habit.type == HabitType.BAD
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
                showInstantVoteToast(item)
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
        val isBad = item.habit.type == HabitType.BAD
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
                showInstantVoteToast(item)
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
            it.habit.type == HabitType.BAD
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
            showPositiveToast("Korundu: +1 oy")
        }
    }

    fun updateHabitQuick(
        item: HabitDashboardItem,
        title: String,
        iconKey: String,
        targetValue: Double?,
        targetUnit: String,
        activeDaysMask: Int,
        twoMinuteOrBenefit: String
    ) {
        val h = item.habit
        val isBad = h.type == HabitType.BAD
        val cleanMask = activeDaysMask.takeIf { (it and HabitEntity.ALL_DAYS_MASK) != 0 }
            ?: HabitEntity.ALL_DAYS_MASK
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
                    frequencyPerWeek = Integer.bitCount(cleanMask).coerceIn(1, 7),
                    iconKey = iconKey.trim(),
                    activeDaysMask = cleanMask
                )
            )
            showPositiveToast("Alışkanlık güncellendi")
        }
    }

    fun archiveHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.archiveHabit(habitId)
            showPositiveToast("Alışkanlık arşivlendi · Arşivden istediğin zaman görebilirsin")
        }
    }

    fun restoreHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.restoreHabit(habitId)
            showPositiveToast("Alışkanlık tekrar aktif listeye alındı")
        }
    }

    fun pauseHabit(habitId: Long, days: Int?) {
        val today = LocalDayHelper.todayEpochDay()
        val endDay = days?.let { today + it.toLong() - 1L }
        viewModelScope.launch {
            habitRepository.pauseHabit(habitId, today, endDay)
            showPositiveToast(
                if (days != null) "$days gün ara moduna alındı · Puanın korunur"
                else "Ara moduna alındı · İstediğinde açabilirsin"
            )
        }
    }

    fun resumeHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.resumeHabit(habitId)
            showPositiveToast("Ara modu kapatıldı · Alışkanlık aktif")
        }
    }

    fun deleteHabitPermanently(habitId: Long) {
        viewModelScope.launch {
            habitRepository.deleteHabitPermanently(habitId)
            showPositiveToast("Alışkanlık kalıcı olarak silindi")
        }
    }

    fun addRecommendedHabit(spec: RecommendedHabitSpec) {
        viewModelScope.launch {
            val identities = uiState.value.identities
            val matchedIdentity = identities.firstOrNull {
                it.title.lowercase(Locale("tr", "TR")).contains(spec.preferredIdentityKeyword)
            } ?: identities.firstOrNull()
            habitRepository.createHabit(spec.toCreateDraft(matchedIdentity?.id))
            showPositiveToast("${spec.title} eklendi")
        }
    }

    fun loadSampleData() {
        viewModelScope.launch { onSeedSampleData() }
    }

    private fun showInstantVoteToast(item: HabitDashboardItem) {
        val text = if (item.habit.type == HabitType.BAD) {
            "Korundu: +1 oy"
        } else {
            val label = item.identity?.title?.takeIf { it.isNotBlank() } ?: item.habit.title
            "+1 oy: $label"
        }
        showPositiveToast(text)
    }

    private fun showPositiveToast(message: String) {
        val event = VotePulseEvent(
            identityName = null,
            rewardHint = null,
            customMessage = message,
            isPositive = true
        )
        votePulse.value = event
        viewModelScope.launch {
            delay(2200)
            votePulse.update { current -> if (current?.token == event.token) null else current }
        }
    }

    private fun showCoachingMessage(message: String) {
        val event = VotePulseEvent(
            identityName = null,
            rewardHint = null,
            customMessage = message,
            isPositive = false
        )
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
        val prefs: UserPreferences,
        val pendingCelebration: IdentityStageSpec?,
        val comebackStageTitle: String?,
        val smokingSavings: SmokingSavingsSummary?
    )

    class Factory(
        private val habitRepository: HabitRepository,
        private val preferencesStore: UserPreferencesStore,
        private val awarenessRepository: AwarenessRepository? = null,
        private val planAndInsightsRepository: PlanAndInsightsRepository? = null,
        private val onSeedSampleData: suspend () -> Boolean = { false }
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TodayViewModel(
                habitRepository = habitRepository,
                preferencesStore = preferencesStore,
                awarenessRepository = awarenessRepository,
                planAndInsightsRepository = planAndInsightsRepository,
                onSeedSampleData = onSeedSampleData
            ) as T
    }
}
