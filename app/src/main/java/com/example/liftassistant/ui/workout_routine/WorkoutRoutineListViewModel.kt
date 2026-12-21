package com.example.liftassistant.ui.workout_routine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.RoutineSearchTerm
import com.example.liftassistant.data.WorkoutRoutine
import com.example.liftassistant.data.repos.WorkoutRoutineRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WorkoutRoutineListViewModel(
    private val workoutRoutineRepository: WorkoutRoutineRepository
) : ViewModel() {

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }

    val uiState: StateFlow<WorkoutRoutineListUiState> =
        combine(
            workoutRoutineRepository.getAllWorkoutRoutineStream(),
            workoutRoutineRepository.getRoutineSearchTermsStream()
        ) { routines, terms -> WorkoutRoutineListUiState(routines, terms) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
                initialValue = WorkoutRoutineListUiState()
            )

    fun deleteWorkoutRoutine(workoutRoutine: WorkoutRoutine) {
        viewModelScope.launch {
            workoutRoutineRepository.deleteWorkoutRoutine(workoutRoutine)
        }
    }
}

data class WorkoutRoutineListUiState(
    val workoutRoutineList: List<WorkoutRoutine> = emptyList(),
    /** Exercise and slot names in each routine, so search can find a routine by its contents. */
    val searchTerms: List<RoutineSearchTerm> = emptyList()
)