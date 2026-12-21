package com.example.liftassistant.ui.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.ProgressRepository
import com.example.liftassistant.data.repos.WorkoutRepository
import com.example.liftassistant.domain.progress.PrEvent
import com.example.liftassistant.domain.progress.PrHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkoutSummaryExerciseItem(
    val workoutExercise: WorkoutExercise,
    val exercise: Exercise,
    val sets: List<WorkoutSet>
)

data class WorkoutSummaryUiState(
    val workout: Workout? = null,
    val exerciseItems: List<WorkoutSummaryExerciseItem> = emptyList(),
    /** PRs set in this workout, judged against every earlier finished workout (R-PG-16). */
    val newPrs: List<PrEvent> = emptyList(),
    val isLoading: Boolean = true
) {
    /** Sets that count (P-CARD-5): only completed ones. */
    val completedSetCount: Int
        get() = exerciseItems.sumOf { item -> item.sets.count { it.isCompleted } }

    /** Total weight × reps over completed sets with added weight, in lb. */
    val volume: Float
        get() = exerciseItems.sumOf { item ->
            item.sets.filter { it.isCompleted && it.weight > 0f }.sumOf { (it.weight * it.reps).toDouble() }
        }.toFloat()
}

/** The finished workout's summary, read live so edits made on the workout screen show up. */
class WorkoutSummaryViewModel(
    private val workoutRepository: WorkoutRepository,
    workoutExerciseRepository: WorkoutExerciseRepository,
    progressRepository: ProgressRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }

    private val workoutId: Int = checkNotNull(
        savedStateHandle[WorkoutSummaryDestination.workoutIdArg]
    )

    private val prsInWorkout = progressRepository.getAllCompletedSetsStream()
        .map { sets -> PrHistory.inWorkout(PrHistory.events(sets), workoutId) }
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<WorkoutSummaryUiState> = combine(
        workoutRepository.getWorkoutStream(workoutId),
        workoutExerciseRepository.getWorkoutExerciseDetailsStream(workoutId),
        prsInWorkout
    ) { workout, details, prs ->
        val exerciseItems = details.mapNotNull { detail ->
            val exercise = detail.exercise ?: return@mapNotNull null
            WorkoutSummaryExerciseItem(
                workoutExercise = detail.workoutExercise,
                exercise = exercise.exercise,
                sets = detail.orderedSets
            )
        }
        // List PRs in the order the exercises were done.
        val position = exerciseItems.withIndex().associate { (index, item) -> item.exercise.id to index }
        WorkoutSummaryUiState(
            workout = workout,
            exerciseItems = exerciseItems,
            newPrs = prs.sortedBy { position[it.exerciseId] ?: Int.MAX_VALUE },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
        initialValue = WorkoutSummaryUiState()
    )

    fun deleteWorkout(onDeleted: () -> Unit) {
        viewModelScope.launch {
            uiState.value.workout?.let { workout ->
                workoutRepository.deleteWorkout(workout)
                onDeleted()
            }
        }
    }
}
