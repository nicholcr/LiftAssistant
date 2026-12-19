package com.example.liftassistant.ui.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutExerciseDetail
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.WorkoutRepository
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.workout.DeleteSet
import com.example.liftassistant.domain.workout.EndWorkout
import com.example.liftassistant.domain.workout.QuickAddExercise
import com.example.liftassistant.domain.workout.ReorderWorkoutExercises
import com.example.liftassistant.domain.workout.ResolveFlexibleSlot
import com.example.liftassistant.domain.workout.StartWorkout
import com.example.liftassistant.domain.workout.UpdateWorkoutDetails
import com.example.liftassistant.domain.workout.withCompletionFor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date

data class WorkoutExerciseItem(
    val workoutExercise: WorkoutExercise,
    val exercise: Exercise,
    val categories: List<String> = emptyList(),
    val sets: List<WorkoutSet> = emptyList(),
    val setScheme: String? = null,
    /** PR and latest weight from finished workouts; null if the exercise has no history. */
    val stats: ExerciseStats? = null
)

data class UnresolvedSlotItem(
    val routineSlot: RoutineSlot,
    /** The slot's tag names; the picker offers exercises with any of them. */
    val tags: List<String> = emptyList(),
    val availableExercises: List<ExerciseWithCategories>,
    val workoutExerciseId: Int = 0,
    /** The placeholder WorkoutExercise's order, i.e. where this slot sits in the workout. */
    val order: Int = routineSlot.order
)

data class PerformWorkoutUiState(
    val workout: Workout? = null,
    val exerciseItems: List<WorkoutExerciseItem> = emptyList(),
    val unresolvedSlots: List<UnresolvedSlotItem> = emptyList(),
    val availableExercises: List<ExerciseWithCategories> = emptyList(),
    val isSaving: Boolean = false,
    /** Set once the user ends the workout, to move on to the summary. */
    val isComplete: Boolean = false
) {
    /** Editing a workout that had already ended before this screen opened (R-HI-4). */
    val isEditingFinishedWorkout: Boolean
        get() = workout?.isInProgress == false && !isComplete
}

/**
 * Backs the workout screen, for a workout in progress and for editing a finished one. The state
 * is read from the database as a Flow, so every write (here, from a routine edit, or anywhere
 * else) shows up without the screen patching its own copy.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PerformWorkoutViewModel(
    private val workoutRepository: WorkoutRepository,
    private val workoutExerciseRepository: WorkoutExerciseRepository,
    private val workoutSetRepository: WorkoutSetRepository,
    private val exerciseRepository: ExerciseRepository,
    private val startWorkout: StartWorkout,
    private val resolveFlexibleSlot: ResolveFlexibleSlot,
    private val quickAdd: QuickAddExercise,
    private val deleteSetUseCase: DeleteSet,
    private val reorderWorkoutExercises: ReorderWorkoutExercises,
    private val endWorkoutUseCase: EndWorkout,
    private val updateWorkoutDetails: UpdateWorkoutDetails,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }

    private val workoutIdArg: Int? = savedStateHandle.get<Int>(PerformWorkoutDestination.workoutIdArg)
    private val routineId: Int? = savedStateHandle.get<Int>(PerformWorkoutDestination.routineIdArg)
        ?.takeIf { it != -1 }

    private val workoutId = MutableStateFlow<Int?>(null)

    /**
     * PR and latest weight per exercise. Read once: they only change when a workout ends, so
     * nothing typed during this workout can move them (R-WT-2).
     */
    private var statsByExercise: Map<Int, ExerciseStats> = emptyMap()

    /** Orders from a drag that may not have come back from the database yet. */
    private val draggedOrder = MutableStateFlow<Map<Int, Int>?>(null)

    private val progress = MutableStateFlow(PerformWorkoutUiState())

    init {
        viewModelScope.launch {
            statsByExercise = exerciseRepository.getExerciseStatsStream().first()
            workoutId.value = workoutIdArg ?: startWorkout(routineId)
        }
    }

    val uiState: StateFlow<PerformWorkoutUiState> = workoutId.filterNotNull()
        .flatMapLatest { id ->
            combine(
                workoutRepository.getWorkoutStream(id),
                workoutExerciseRepository.getWorkoutExerciseDetailsStream(id),
                exerciseRepository.getAllExercisesWithCategoriesStream(),
                draggedOrder,
                progress
            ) { workout, details, exercises, dragged, progress ->
                progress.copy(
                    workout = workout,
                    exerciseItems = exerciseItems(details, dragged),
                    unresolvedSlots = unresolvedSlots(details, exercises),
                    availableExercises = exercises
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
            initialValue = PerformWorkoutUiState()
        )

    private fun exerciseItems(
        details: List<WorkoutExerciseDetail>,
        dragged: Map<Int, Int>?
    ): List<WorkoutExerciseItem> {
        val items = details.mapNotNull { detail ->
            val exercise = detail.exercise ?: return@mapNotNull null
            WorkoutExerciseItem(
                workoutExercise = detail.workoutExercise,
                exercise = exercise.exercise,
                categories = exercise.categories.map { it.name },
                sets = detail.orderedSets,
                setScheme = detail.setScheme,
                stats = statsByExercise[exercise.exercise.id]
            )
        }
        // Use the dragged orders only while they still describe the same exercises.
        if (dragged == null || dragged.keys != items.map { it.workoutExercise.id }.toSet()) return items
        return items
            .map { it.copy(workoutExercise = it.workoutExercise.copy(order = dragged.getValue(it.workoutExercise.id))) }
            .sortedBy { it.workoutExercise.order }
    }

    private fun unresolvedSlots(
        details: List<WorkoutExerciseDetail>,
        exercises: List<ExerciseWithCategories>
    ): List<UnresolvedSlotItem> = details
        .filter { it.exercise == null }
        .mapNotNull { detail ->
            val slot = detail.slot ?: return@mapNotNull null
            UnresolvedSlotItem(
                routineSlot = slot.slot,
                tags = slot.categories.map { it.name },
                availableExercises = exercises.filter(slot::matches).ifEmpty { exercises },
                workoutExerciseId = detail.workoutExercise.id,
                order = detail.workoutExercise.order
            )
        }

    private fun nextOrder(state: PerformWorkoutUiState): Int = WorkoutOrdering.nextOrder(
        state.exerciseItems.map { it.workoutExercise.order } +
            state.unresolvedSlots.map { it.order }
    )

    fun addExercise(exerciseWithCategories: ExerciseWithCategories) {
        val state = uiState.value
        val workoutId = state.workout?.id ?: return
        viewModelScope.launch {
            workoutExerciseRepository.insertWorkoutExercise(
                WorkoutExercise(
                    workoutId = workoutId,
                    exerciseId = exerciseWithCategories.exercise.id,
                    order = nextOrder(state)
                )
            )
        }
    }

    fun quickAddExercise(name: String) {
        val state = uiState.value
        val workoutId = state.workout?.id ?: return
        viewModelScope.launch { quickAdd(workoutId, name, nextOrder(state)) }
    }

    fun addSet(workoutExerciseId: Int) {
        val item = uiState.value.exerciseItems.find { it.workoutExercise.id == workoutExerciseId } ?: return
        viewModelScope.launch {
            workoutSetRepository.insertWorkoutSet(
                WorkoutSet(
                    workoutExerciseId = workoutExerciseId,
                    order = item.sets.size,
                    reps = 0,
                    weight = 0f
                )
            )
        }
    }

    fun updateSet(updatedSet: WorkoutSet) {
        val state = uiState.value
        val workout = state.workout ?: return
        val isBodyweight = state.exerciseItems
            .find { it.workoutExercise.id == updatedSet.workoutExerciseId }
            ?.exercise?.isBodyweight ?: false
        viewModelScope.launch {
            workoutSetRepository.updateWorkoutSet(updatedSet.withCompletionFor(workout, isBodyweight))
        }
    }

    fun deleteSet(workoutSet: WorkoutSet) {
        viewModelScope.launch { deleteSetUseCase(workoutSet) }
    }

    fun reorderExercises(fromIndex: Int, toIndex: Int) {
        val currentItems = uiState.value.exerciseItems
        if (fromIndex !in currentItems.indices || toIndex !in currentItems.indices) return

        val reordered = WorkoutOrdering.move(
            items = currentItems.map { it.workoutExercise },
            fromIndex = fromIndex,
            toIndex = toIndex,
            orderOf = { it.order },
            withOrder = { workoutExercise, order -> workoutExercise.copy(order = order) }
        )
        draggedOrder.value = reordered.associate { it.id to it.order }
        viewModelScope.launch { reorderWorkoutExercises(reordered) }
    }

    fun endWorkout() {
        val workoutId = uiState.value.workout?.id ?: return
        viewModelScope.launch {
            progress.update { it.copy(isSaving = true) }
            endWorkoutUseCase(workoutId)
            progress.update { it.copy(isSaving = false, isComplete = true) }
        }
    }

    fun resolveSlot(
        unresolvedSlot: UnresolvedSlotItem,
        exerciseWithCategories: ExerciseWithCategories
    ) {
        viewModelScope.launch {
            resolveFlexibleSlot(
                workoutExerciseId = unresolvedSlot.workoutExerciseId,
                exerciseId = exerciseWithCategories.exercise.id,
                setScheme = unresolvedSlot.routineSlot.setScheme
            )
        }
    }

    /** Saves a finished workout's name and times; the result says why it was refused. */
    suspend fun updateDetails(name: String, start: Date, end: Date): UpdateWorkoutDetails.Result {
        val workout = uiState.value.workout ?: return UpdateWorkoutDetails.Result.NOT_FINISHED
        return updateWorkoutDetails(workout, name, start, end)
    }
}
