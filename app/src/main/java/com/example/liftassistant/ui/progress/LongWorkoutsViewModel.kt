package com.example.liftassistant.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.repos.ProgressRepository
import com.example.liftassistant.data.repos.WorkoutRepository
import com.example.liftassistant.domain.progress.LongWorkout
import com.example.liftassistant.domain.progress.LongWorkouts
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date

/** Workouts left running, and fixes for their end times (R-PG-17). */
class LongWorkoutsViewModel(
    progressRepository: ProgressRepository,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    val uiState: StateFlow<LongWorkoutsUiState> = progressRepository.getWorkoutTimingsStream()
        .map { LongWorkoutsUiState(workouts = LongWorkouts.find(it), isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = LongWorkoutsUiState()
        )

    /** The end times [fix] replaced, so the last fix can be undone. */
    private var lastFix: List<Pair<Int, Date>> = emptyList()

    /** Sets each workout's end to its suggested end. */
    fun fix(workouts: List<LongWorkout>) {
        if (workouts.isEmpty()) return
        lastFix = workouts.map { it.timing.workoutId to it.timing.endTime }
        viewModelScope.launch {
            workouts.forEach { workoutRepository.setEndTime(it.timing.workoutId, it.suggestedEnd) }
        }
    }

    fun undoLastFix() {
        val undo = lastFix
        lastFix = emptyList()
        viewModelScope.launch {
            undo.forEach { (id, end) -> workoutRepository.setEndTime(id, end) }
        }
    }
}

data class LongWorkoutsUiState(
    /** Newest first. */
    val workouts: List<LongWorkout> = emptyList(),
    val isLoading: Boolean = true
)
