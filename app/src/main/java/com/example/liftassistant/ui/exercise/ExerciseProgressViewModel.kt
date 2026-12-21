package com.example.liftassistant.ui.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.ProgressRepository
import com.example.liftassistant.domain.progress.ExerciseProgress
import com.example.liftassistant.domain.progress.ExerciseSession
import com.example.liftassistant.domain.progress.RepRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** One exercise's history (R-HI-5): its stats, best reps at each weight, and every session. */
class ExerciseProgressViewModel(
    exerciseRepository: ExerciseRepository,
    progressRepository: ProgressRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val exerciseId: Int =
        checkNotNull(savedStateHandle[ExerciseProgressDestination.exerciseIdArg])

    val uiState: StateFlow<ExerciseProgressUiState> = combine(
        exerciseRepository.getExerciseWithCategoriesStream(exerciseId),
        exerciseRepository.getExerciseStatsStream().map { it[exerciseId] },
        progressRepository.getExerciseSetsStream(exerciseId).map(ExerciseProgress::sessions)
    ) { exercise, stats, sessions ->
        ExerciseProgressUiState(
            exercise = exercise,
            stats = stats,
            sessions = sessions,
            repRecords = ExerciseProgress.bestRepsByWeight(sessions),
            isLoading = false
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
            initialValue = ExerciseProgressUiState()
        )

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }
}

data class ExerciseProgressUiState(
    val exercise: ExerciseWithCategories? = null,
    val stats: ExerciseStats? = null,
    /** Newest first. */
    val sessions: List<ExerciseSession> = emptyList(),
    /** Heaviest first. */
    val repRecords: List<RepRecord> = emptyList(),
    val isLoading: Boolean = true
)
