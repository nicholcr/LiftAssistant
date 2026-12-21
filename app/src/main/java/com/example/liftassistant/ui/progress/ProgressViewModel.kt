package com.example.liftassistant.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.WorkoutTotals
import com.example.liftassistant.data.repos.ProgressRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The Progress tab: every finished workout's totals, summed up on screen (R-PG-10..13). */
class ProgressViewModel(
    progressRepository: ProgressRepository
) : ViewModel() {

    val uiState: StateFlow<ProgressUiState> = progressRepository.getWorkoutTotalsStream()
        .map { ProgressUiState(workouts = it, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
            initialValue = ProgressUiState()
        )

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }
}

data class ProgressUiState(
    /** Finished workouts, oldest first. */
    val workouts: List<WorkoutTotals> = emptyList(),
    val isLoading: Boolean = true
)
