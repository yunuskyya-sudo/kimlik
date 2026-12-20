package com.example.ui.wizard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.HabitType
import com.example.data.local.entity.IdentityEntity
import com.example.data.repository.HabitRepositoryImpl
import com.example.domain.model.CreateHabitDraft
import com.example.domain.model.TwoMinuteConverter
import com.example.domain.repository.HabitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HabitWizardUiState(
    val stepIndex: Int = 0, // 0..3 -> 4 Laws
    val type: HabitType = HabitType.GOOD,
    val selectedIdentityId: Long? = null,
    val title: String = "",
    val iconKey: String = "",
    val colorKey: String = "",
    val hasNumericTarget: Boolean = false,
    val targetValueText: String = "",
    val targetUnit: String = "dk",
    val activeDaysMask: Int = com.example.data.local.entity.HabitEntity.ALL_DAYS_MASK,
    // Law 1
    val cueHour: Int = 8,
    val cueMinute: Int = 30,
    val enableReminder: Boolean = false,
    val reminderTimesMinutes: List<Int> = emptyList(),
    val cueLocation: String = "",
    val anchorHabitText: String = "",
    val triggerEnvironmentNote: String = "",
    // Law 2
    val temptationBundle: String = "",
    val motivationRitual: String = "",
    val avoidanceBenefitLabel: String = "",
    // Law 3
    val twoMinuteVersion: String = "",
    val stage1Text: String = "",
    val stage2Text: String = "",
    val stage3Text: String = "",
    val commitmentNote: String = "",
    // Law 4
    val microRewardText: String = "",
    val contractPartnerName: String = "",
    val contractConsequence: String = "",
    val isSaving: Boolean = false,
    val validationError: String? = null
)

class HabitWizardViewModel(
    private val habitRepository: HabitRepository
) : ViewModel() {

    val identities: StateFlow<List<IdentityEntity>> = habitRepository.observeIdentities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeHabitCount: StateFlow<Int> = habitRepository.observeDashboardHabits()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val isQueueFull: Boolean
        get() = activeHabitCount.value >= HabitRepositoryImpl.MAX_ACTIVE_HABITS

    private val _uiState = MutableStateFlow(HabitWizardUiState())
    val uiState: StateFlow<HabitWizardUiState> = _uiState.asStateFlow()

    fun setHabitType(type: HabitType) = _uiState.update { it.copy(type = type) }

    fun selectIdentity(id: Long?) = _uiState.update { it.copy(selectedIdentityId = id) }

    fun updateTitle(value: String) = _uiState.update { it.copy(title = value, validationError = null) }

    fun updateIconKey(key: String) = _uiState.update { it.copy(iconKey = key) }
    fun updateColorKey(key: String) = _uiState.update { it.copy(colorKey = key) }

    fun setHasNumericTarget(enabled: Boolean) = _uiState.update { it.copy(hasNumericTarget = enabled) }

    fun updateTargetValueText(value: String) = _uiState.update { it.copy(targetValueText = value) }

    fun updateTargetUnit(unit: String) = _uiState.update { it.copy(targetUnit = unit) }

    fun updateActiveDaysMask(mask: Int) = _uiState.update { it.copy(activeDaysMask = mask) }

    fun updateCueTime(hour: Int, minute: Int) = _uiState.update {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val mins = h * 60 + m
        it.copy(
            cueHour = h,
            cueMinute = m,
            reminderTimesMinutes = if (it.reminderTimesMinutes.isEmpty()) listOf(mins) else listOf(mins) + it.reminderTimesMinutes.drop(1)
        )
    }

    fun setEnableReminder(enabled: Boolean) = _uiState.update {
        val times = if (enabled && it.reminderTimesMinutes.isEmpty()) {
            listOf(it.cueHour * 60 + it.cueMinute)
        } else {
            it.reminderTimesMinutes
        }
        it.copy(enableReminder = enabled, reminderTimesMinutes = times)
    }

    fun updateReminderTimes(times: List<Int>) = _uiState.update {
        val clean = times.filter { m -> m in 0..1439 }.distinct().sorted().take(6)
        val first = clean.firstOrNull()
        it.copy(
            reminderTimesMinutes = clean,
            enableReminder = clean.isNotEmpty() && it.enableReminder,
            cueHour = first?.div(60) ?: it.cueHour,
            cueMinute = first?.rem(60) ?: it.cueMinute
        )
    }

    fun updateCueLocation(value: String) = _uiState.update { it.copy(cueLocation = value) }

    fun updateAnchorHabit(value: String) = _uiState.update { it.copy(anchorHabitText = value) }

    fun updateTriggerEnvironment(value: String) = _uiState.update { it.copy(triggerEnvironmentNote = value) }

    fun updateTemptationBundle(value: String) = _uiState.update { it.copy(temptationBundle = value) }

    fun updateMotivationRitual(value: String) = _uiState.update { it.copy(motivationRitual = value) }

    fun updateAvoidanceBenefit(value: String) = _uiState.update { it.copy(avoidanceBenefitLabel = value) }

    fun updateTwoMinuteVersion(value: String) = _uiState.update { it.copy(twoMinuteVersion = value) }

    fun updateStage1(value: String) = _uiState.update { it.copy(stage1Text = value) }

    fun updateStage2(value: String) = _uiState.update { it.copy(stage2Text = value) }

    fun updateStage3(value: String) = _uiState.update { it.copy(stage3Text = value) }

    fun updateCommitmentNote(value: String) = _uiState.update { it.copy(commitmentNote = value) }

    fun updateMicroReward(value: String) = _uiState.update { it.copy(microRewardText = value) }

    fun updateContractPartner(value: String) = _uiState.update { it.copy(contractPartnerName = value) }

    fun updateContractConsequence(value: String) = _uiState.update { it.copy(contractConsequence = value) }

    fun applyTwoMinuteAutoSuggestion() {
        val proposal = TwoMinuteConverter.suggestForGoal(_uiState.value.title)
        _uiState.update {
            it.copy(
                twoMinuteVersion = proposal.twoMinuteAction,
                stage1Text = proposal.stage1VeryEasy,
                stage2Text = proposal.stage2Easy,
                stage3Text = proposal.stage3Medium
            )
        }
    }

    fun nextStep() {
        val current = _uiState.value
        if (current.stepIndex == 0 && current.title.isBlank()) {
            _uiState.update { it.copy(validationError = "Lütfen önce alışkanlık adını yaz.") }
            return
        }
        // 3. Yasaya geciste 2 dakikalik alan bossa otomatik akilli oneri doldur
        if (current.stepIndex == 1 && current.type == HabitType.GOOD && current.twoMinuteVersion.isBlank()) {
            applyTwoMinuteAutoSuggestion()
        }
        _uiState.update { it.copy(stepIndex = (it.stepIndex + 1).coerceAtMost(3), validationError = null) }
    }

    fun previousStep() {
        _uiState.update { it.copy(stepIndex = (it.stepIndex - 1).coerceAtLeast(0), validationError = null) }
    }

    fun buildShareContractText(): String {
        val state = _uiState.value
        val identityTitle = identities.value.firstOrNull { it.id == state.selectedIdentityId }?.title
        return TwoMinuteConverter.formatContractForShare(
            habitTitle = state.title.ifBlank { "Yeni Alışkanlık" },
            partnerName = state.contractPartnerName,
            commitmentNote = state.commitmentNote.ifBlank { state.twoMinuteVersion },
            consequenceNote = state.contractConsequence,
            identityTitle = identityTitle
        )
    }

    fun saveHabit(onSaved: () -> Unit) {
        saveHabitWithResult { _ -> onSaved() }
    }

    fun saveHabitWithResult(onSaved: (wasQueued: Boolean) -> Unit) {
        val state = _uiState.value
        if (state.title.isBlank()) {
            _uiState.update { it.copy(validationError = "Alışkanlık adı boş bırakılamaz.") }
            return
        }
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }

        val resolvedIdentityId = state.selectedIdentityId ?: identities.value.firstOrNull()?.id
        val parsedTarget = if (state.hasNumericTarget) {
            state.targetValueText.replace(",", ".").toDoubleOrNull()?.takeIf { it >= 0.0 }
        } else {
            null
        }
        val canHaveTimedReminder = state.type == HabitType.GOOD || parsedTarget != null
        val effectiveReminderTimes = if (canHaveTimedReminder && state.enableReminder) {
            state.reminderTimesMinutes.ifEmpty { listOf(state.cueHour * 60 + state.cueMinute) }
                .filter { it in 0..1439 }
                .distinct()
                .sorted()
        } else {
            emptyList()
        }
        viewModelScope.launch {
            val createdId = habitRepository.createHabit(
                CreateHabitDraft(
                    identityId = resolvedIdentityId,
                    type = state.type,
                    title = state.title,
                    cueTimeMinute = effectiveReminderTimes.firstOrNull(),
                    cueLocation = state.cueLocation,
                    anchorHabitText = state.anchorHabitText,
                    triggerEnvironmentNote = state.triggerEnvironmentNote,
                    temptationBundle = state.temptationBundle,
                    motivationRitual = state.motivationRitual,
                    avoidanceBenefitLabel = state.avoidanceBenefitLabel,
                    twoMinuteVersion = state.twoMinuteVersion,
                    stage1Text = state.stage1Text,
                    stage2Text = state.stage2Text,
                    stage3Text = state.stage3Text,
                    commitmentNote = state.commitmentNote,
                    microRewardText = state.microRewardText,
                    contractPartnerName = state.contractPartnerName,
                    contractConsequence = state.contractConsequence,
                    enableReminder = effectiveReminderTimes.isNotEmpty(),
                    reminderTimesMinutes = effectiveReminderTimes,
                    iconKey = state.iconKey,
                    colorKey = state.colorKey,
                    targetValue = parsedTarget,
                    targetUnit = if (parsedTarget != null) state.targetUnit else "",
                    activeDaysMask = state.activeDaysMask
                )
            )
            val created = habitRepository.getHabitById(createdId)
            val wasQueued = created?.queuePosition != null
            _uiState.update { it.copy(isSaving = false) }
            onSaved(wasQueued)
        }
    }

    class Factory(
        private val habitRepository: HabitRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HabitWizardViewModel(habitRepository) as T
    }
}
