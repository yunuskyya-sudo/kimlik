package com.example.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.InsightsSummaryData
import com.example.data.repository.PlanAndInsightsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InsightsUiState(
    val summary: InsightsSummaryData? = null,
    val isLoaded: Boolean = false,
    val feedbackMessage: String? = null
)

class InsightsViewModel(
    private val repository: PlanAndInsightsRepository
) : ViewModel() {

    private val _feedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<InsightsUiState> = combine(
        repository.observeInsightsSummary(),
        _feedback
    ) { summary, feedback ->
        InsightsUiState(
            summary = summary,
            isLoaded = true,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState()
    )

    fun saveWeeklyReview(
        weekStartEpochDay: Long,
        focusSentence: String,
        winNote: String,
        obstacleNote: String
    ) {
        viewModelScope.launch {
            repository.saveWeeklyReview(
                weekStartEpochDay = weekStartEpochDay,
                focusSentence = focusSentence,
                winNote = winNote,
                obstacleNote = obstacleNote
            )
            _feedback.value = "Haftalık odak cümlen kaydedildi."
        }
    }

    fun updateSmokingConfig(
        packPriceTl: Double,
        cigarettesPerPack: Int,
        baselinePerDay: Int
    ) {
        viewModelScope.launch {
            repository.updateSmokingConfig(
                packPriceTl = packPriceTl,
                cigarettesPerPack = cigarettesPerPack,
                baselinePerDay = baselinePerDay
            )
            _feedback.value = "Sigara tasarruf hesaplama ayarları güncellendi."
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
            return InsightsViewModel(repository) as T
        }
    }
}
