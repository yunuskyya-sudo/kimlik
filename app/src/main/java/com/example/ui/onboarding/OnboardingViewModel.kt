package com.example.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.HabitType
import com.example.data.preferences.UserPreferencesStore
import com.example.domain.model.CreateHabitDraft
import com.example.domain.repository.AwarenessRepository
import com.example.domain.repository.HabitRepository
import com.example.domain.repository.ReminderRepository
import com.example.notification.EthicalNotificationPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SuggestedIdentity(
    val title: String,
    val subtitle: String,
    val iconKey: String
)

data class StarterHabitSuggestion(
    val id: String,
    val title: String,
    val subtitle: String,
    val type: HabitType,
    val twoMinuteVersion: String,
    val iconKey: String,
    val preferredIdentityKeyword: String,
    val targetValue: Double? = null,
    val targetUnit: String = ""
)

data class OnboardingUiState(
    val stepIndex: Int = 0, // 0: Kimlik Sec (coklu), 1: Onerilen Hazir Aliskanliklar (max 5 secili baslar), 2: Hatirlatma Saatleri Onayi
    val selectedIdentities: Set<String> = setOf("Sakin ve farkında biri", "Sağlıklı yaşayan bir sporcu"),
    val customIdentityDraft: String = "",
    val customIdentities: List<String> = emptyList(),
    val selectedStarterHabitIds: Set<String> = DEFAULT_STARTER_HABIT_IDS,
    val smartEveningReminderEnabled: Boolean = true,
    val smartEveningReminderMinute: Int = EthicalNotificationPolicy.DEFAULT_EVENING_SMART_MINUTE,
    val weeklySummaryEnabled: Boolean = true,
    val celebrationsEnabled: Boolean = true,
    val isFinishing: Boolean = false
) {
    companion object {
        const val TOTAL_STEPS = 3
        const val MAX_DEFAULT_SELECTED_HABITS = 5

        val STARTER_HABITS: List<StarterHabitSuggestion> = listOf(
            StarterHabitSuggestion(
                id = "walk_15",
                title = "15 dk Yürüyüş",
                subtitle = "Beden sütunu • 2 dk: ayakkabını giyip kapıdan çık",
                type = HabitType.GOOD,
                twoMinuteVersion = "Ayakkabını giyip 2 dakika dışarı çık",
                iconKey = "directions_run",
                preferredIdentityKeyword = "sporcu"
            ),
            StarterHabitSuggestion(
                id = "read_10",
                title = "10 Sayfa Okuma",
                subtitle = "Zihin sütunu • 2 dk: tek sayfa oku",
                type = HabitType.GOOD,
                twoMinuteVersion = "Kitabı açıp 1 sayfa oku",
                iconKey = "menu_book",
                preferredIdentityKeyword = "okuyan",
                targetValue = 10.0,
                targetUnit = "sayfa"
            ),
            StarterHabitSuggestion(
                id = "breath_2",
                title = "2 dk Nefes & Farkındalık",
                subtitle = "Zihin sütunu • 2 dk: 5 derin nefes",
                type = HabitType.GOOD,
                twoMinuteVersion = "Gözlerini kapatıp 5 sakin nefes al",
                iconKey = "spa",
                preferredIdentityKeyword = "farkında"
            ),
            StarterHabitSuggestion(
                id = "water_morning",
                title = "Sabah 1 Bardak Su",
                subtitle = "Beden sütunu • Uyanır uyanmaz ilk adım",
                type = HabitType.GOOD,
                twoMinuteVersion = "Mutfakta 1 bardak su doldurup iç",
                iconKey = "water_drop",
                preferredIdentityKeyword = "sporcu"
            ),
            StarterHabitSuggestion(
                id = "no_night_scroll",
                title = "Gece Ekran Kaydırmama",
                subtitle = "Çerçeve sütunu • 22:30 sonrası telefonu uzağa koy",
                type = HabitType.BAD,
                twoMinuteVersion = "Telefonu yatağın uzağına bırak",
                iconKey = "phone_disabled",
                preferredIdentityKeyword = "odaklı"
            ),
            StarterHabitSuggestion(
                id = "deep_work",
                title = "25 dk Odaklı Çalışma",
                subtitle = "Çerçeve sütunu • Bildirimsiz tek odak",
                type = HabitType.GOOD,
                twoMinuteVersion = "Zamanlayıcıyı açıp 2 dk tek işe başla",
                iconKey = "bolt",
                preferredIdentityKeyword = "odaklı"
            ),
            StarterHabitSuggestion(
                id = "smoking_limit",
                title = "Sigara Kontrolü",
                subtitle = "Beden & Çerçeve • Günlük limit takibi",
                type = HabitType.BAD,
                twoMinuteVersion = "İlk dürtüde 10 saniye bekle ve su iç",
                iconKey = "smoke_free",
                preferredIdentityKeyword = "sporcu",
                targetValue = 15.0,
                targetUnit = "adet"
            )
        )

        val DEFAULT_STARTER_HABIT_IDS: Set<String> =
            STARTER_HABITS.take(MAX_DEFAULT_SELECTED_HABITS).map { it.id }.toSet()
    }
}

class OnboardingViewModel(
    private val habitRepository: HabitRepository,
    @Suppress("unused") private val awarenessRepository: AwarenessRepository,
    @Suppress("unused") private val reminderRepository: ReminderRepository,
    private val preferencesStore: UserPreferencesStore
) : ViewModel() {

    val suggestedIdentities = listOf(
        SuggestedIdentity("Sakin ve farkında biri", "Duygularını yargılamadan gözlemleyen", "spa"),
        SuggestedIdentity("Düzenli okuyan biri", "Her gün zihnini küçük sayfalarla besleyen", "menu_book"),
        SuggestedIdentity("Sağlıklı yaşayan bir sporcu", "Bedenine her gün küçük hareketlerle oy veren", "directions_run"),
        SuggestedIdentity("Üretken ve odaklı biri", "Dikkatini bilinçli şekilde yöneten", "bolt"),
        SuggestedIdentity("Şefkatli ve dengeli biri", "Aksadığında kendine suçluluk değil toparlanma sunan", "favorite")
    )

    val starterHabits: List<StarterHabitSuggestion> = OnboardingUiState.STARTER_HABITS

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun nextStep() {
        _uiState.update {
            it.copy(stepIndex = (it.stepIndex + 1).coerceAtMost(OnboardingUiState.TOTAL_STEPS - 1))
        }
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

    fun toggleStarterHabit(habitId: String) {
        _uiState.update { state ->
            val updated = state.selectedStarterHabitIds.toMutableSet()
            if (!updated.add(habitId)) updated.remove(habitId)
            state.copy(selectedStarterHabitIds = updated)
        }
    }

    fun setSmartEveningReminderEnabled(enabled: Boolean) {
        _uiState.update { it.copy(smartEveningReminderEnabled = enabled) }
    }

    fun setSmartEveningReminderMinute(minuteOfDay: Int) {
        _uiState.update { it.copy(smartEveningReminderMinute = minuteOfDay) }
    }

    fun setWeeklySummaryEnabled(enabled: Boolean) {
        _uiState.update { it.copy(weeklySummaryEnabled = enabled) }
    }

    fun skipOnboarding(onCompleted: () -> Unit) {
        if (_uiState.value.isFinishing) return
        _uiState.update { it.copy(isFinishing = true) }
        viewModelScope.launch {
            preferencesStore.setOnboardingCompleted(true)
            _uiState.update { it.copy(isFinishing = false) }
            onCompleted()
        }
    }

    fun finishOnboarding(onCompleted: () -> Unit) {
        val state = _uiState.value
        if (state.isFinishing) return
        _uiState.update { it.copy(isFinishing = true) }

        viewModelScope.launch {
            val chosenIdentities = state.selectedIdentities.ifEmpty { setOf("Sakin ve farkında biri") }
            val createdIdentityIds = mutableMapOf<String, Long>()
            chosenIdentities.forEach { title ->
                val suggestion = suggestedIdentities.firstOrNull { it.title == title }
                val id = habitRepository.addIdentity(
                    title = title,
                    subtitle = suggestion?.subtitle ?: "Her küçük adımla güçlenen kimlik",
                    iconKey = suggestion?.iconKey ?: "spa"
                )
                createdIdentityIds[title] = id
            }

            val trLocale = java.util.Locale.forLanguageTag("tr-TR")
            starterHabits
                .filter { it.id in state.selectedStarterHabitIds }
                .forEach { spec ->
                    val matchedIdentityId = createdIdentityIds.entries
                        .firstOrNull { it.key.lowercase(trLocale).contains(spec.preferredIdentityKeyword) }
                        ?.value
                        ?: createdIdentityIds.values.firstOrNull()
                    habitRepository.createHabit(
                        CreateHabitDraft(
                            title = spec.title,
                            type = spec.type,
                            identityId = matchedIdentityId,
                            cueTimeMinute = null,
                            cueLocation = "",
                            anchorHabitText = "",
                            triggerEnvironmentNote = "",
                            temptationBundle = "",
                            motivationRitual = "",
                            avoidanceBenefitLabel = "",
                            twoMinuteVersion = spec.twoMinuteVersion,
                            stage1Text = spec.twoMinuteVersion,
                            stage2Text = spec.title,
                            stage3Text = spec.title,
                            commitmentNote = "",
                            microRewardText = "",
                            contractPartnerName = "",
                            contractConsequence = "",
                            enableReminder = false,
                            targetValue = spec.targetValue,
                            targetUnit = spec.targetUnit,
                            iconKey = spec.iconKey
                        )
                    )
                }

            preferencesStore.setSmartEveningReminderEnabled(state.smartEveningReminderEnabled)
            preferencesStore.setSmartEveningReminderMinute(state.smartEveningReminderMinute)
            preferencesStore.setWeeklySummaryEnabled(state.weeklySummaryEnabled)
            preferencesStore.setCelebrationsEnabled(state.celebrationsEnabled)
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
