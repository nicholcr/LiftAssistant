package com.example.liftassistant.ui.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.WorkoutRepository
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.workout.DeleteSet
import com.example.liftassistant.domain.workout.QuickAddExercise
import com.example.liftassistant.domain.workout.ReorderWorkoutExercises
import com.example.liftassistant.domain.workout.ResolveFlexibleSlot
import com.example.liftassistant.domain.workout.StartWorkout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date

data class WorkoutExerciseItem(
    val workoutExercise: WorkoutExercise,
    val exercise: Exercise,
    val categories: List<String> = emptyList(),
    val sets: List<WorkoutSet> = emptyList(),
    val setScheme: String? = null
)

data class UnresolvedSlotItem(
    val routineSlot: RoutineSlot,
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
    val isComplete: Boolean = false
)

class PerformWorkoutViewModel(
    private val workoutRepository: WorkoutRepository,
    private val workoutExerciseRepository: WorkoutExerciseRepository,
    private val workoutSetRepository: WorkoutSetRepository,
    private val exerciseRepository: ExerciseRepository,
    private val routineSlotRepository: RoutineSlotRepository,
    private val startWorkout: StartWorkout,
    private val resolveFlexibleSlot: ResolveFlexibleSlot,
    private val quickAdd: QuickAddExercise,
    private val deleteSetUseCase: DeleteSet,
    private val reorderWorkoutExercises: ReorderWorkoutExercises,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val workoutId: Int? = savedStateHandle.get<Int>(PerformWorkoutDestination.workoutIdArg)
    private val routineId: Int? = savedStateHandle.get<Int>(PerformWorkoutDestination.routineIdArg)
        ?.takeIf { it != -1 }

    private val _uiState = MutableStateFlow(PerformWorkoutUiState())
    val uiState: StateFlow<PerformWorkoutUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            loadExistingWorkout(workoutId ?: startWorkout(routineId))
        }
    }

    private suspend fun loadExistingWorkout(id: Int) {
        val workout = workoutRepository.getWorkoutStream(id)
            .filterNotNull()
            .first()
        val workoutExercises = workoutExerciseRepository
            .getExercisesForWorkoutStream(id)
            .first()
        val availableExercises = exerciseRepository
            .getAllExercisesWithCategoriesStream()
            .first()
        val exerciseItems = mutableListOf<WorkoutExerciseItem>()
        val unresolvedSlots = mutableListOf<UnresolvedSlotItem>()

        workoutExercises.forEach { workoutExercise ->
            if (workoutExercise.exerciseId != null) {
                exerciseItems.add(buildExerciseItem(workoutExercise))
            } else {
                val slot = workoutExercise.routineSlotId?.let { slotId ->
                    routineSlotRepository.getRoutineSlotStream(slotId).first()
                }
                if (slot != null) {
                    val filteredExercises = availableExercises.filter { ewc ->
                        ewc.categories.any { it.name == slot.categoryLabel }
                    }
                    unresolvedSlots.add(
                        UnresolvedSlotItem(
                            routineSlot = slot,
                            availableExercises = filteredExercises
                                .ifEmpty { availableExercises },
                            workoutExerciseId = workoutExercise.id,
                            order = workoutExercise.order
                        )
                    )
                }
            }
        }

        _uiState.update {
            it.copy(
                workout = workout,
                exerciseItems = exerciseItems,
                unresolvedSlots = unresolvedSlots,
                availableExercises = availableExercises
            )
        }
    }

    private suspend fun buildExerciseItem(
        workoutExercise: WorkoutExercise
    ): WorkoutExerciseItem {
        val exerciseId = workoutExercise.exerciseId ?: return WorkoutExerciseItem(
            workoutExercise = workoutExercise,
            exercise = Exercise(name = ""),
            sets = emptyList()
        )
        val exerciseWithCategories = exerciseRepository
            .getExerciseWithCategoriesStream(workoutExercise.exerciseId)
            .filterNotNull()
            .first()
        val sets = workoutSetRepository
            .getSetsForWorkoutExerciseStream(workoutExercise.id)
            .first()
        val setScheme = workoutExercise.routineSlotId?.let { slotId ->
            routineSlotRepository.getRoutineSlotStream(slotId).first()?.setScheme
        }
        return WorkoutExerciseItem(
            workoutExercise = workoutExercise,
            exercise = exerciseWithCategories.exercise,
            categories = exerciseWithCategories.categories.map { it.name },
            sets = sets,
            setScheme = setScheme
        )
    }

    fun addExercise(exerciseWithCategories: ExerciseWithCategories) {
        viewModelScope.launch {
            val workoutId = _uiState.value.workout?.id ?: return@launch
            val order = nextOrder(_uiState.value)
            val workoutExercise = WorkoutExercise(
                workoutId = workoutId,
                exerciseId = exerciseWithCategories.exercise.id,
                order = order
            )
            val workoutExerciseId = workoutExerciseRepository
                .insertWorkoutExercise(workoutExercise)
            _uiState.update { state ->
                state.copy(
                    exerciseItems = state.exerciseItems + WorkoutExerciseItem(
                        workoutExercise = workoutExercise.copy(
                            id = workoutExerciseId.toInt()
                        ),
                        exercise = exerciseWithCategories.exercise,
                        categories = exerciseWithCategories.categories.map { it.name }
                    )
                )
            }
        }
    }

    fun quickAddExercise(name: String) {
        viewModelScope.launch {
            val state = _uiState.value
            val workoutId = state.workout?.id ?: return@launch
            val result = quickAdd(workoutId, name, nextOrder(state))
            _uiState.update { current ->
                current.copy(
                    exerciseItems = current.exerciseItems + WorkoutExerciseItem(
                        workoutExercise = result.workoutExercise,
                        exercise = result.exercise.exercise,
                        categories = result.exercise.categories.map { it.name }
                    )
                )
            }
        }
    }

    private fun nextOrder(state: PerformWorkoutUiState): Int = WorkoutOrdering.nextOrder(
        state.exerciseItems.map { it.workoutExercise.order } +
            state.unresolvedSlots.map { it.order }
    )

    fun addSet(workoutExerciseId: Int) {
        viewModelScope.launch {
            val exerciseItem = _uiState.value.exerciseItems
                .find { it.workoutExercise.id == workoutExerciseId }
                ?: return@launch
            val order = exerciseItem.sets.size
            val newSet = WorkoutSet(
                workoutExerciseId = workoutExerciseId,
                order = order,
                reps = 0,
                weight = 0f
            )
            val newSetId = workoutSetRepository.insertWorkoutSet(newSet)
            val insertedSet = newSet.copy(id = newSetId.toInt())
            _uiState.update { state ->
                state.copy(
                    exerciseItems = state.exerciseItems.map { item ->
                        if (item.workoutExercise.id == workoutExerciseId) {
                            item.copy(sets = item.sets + insertedSet)
                        } else item
                    }
                )
            }
        }
    }

    fun updateSet(updatedSet: WorkoutSet) {
        viewModelScope.launch {
            workoutSetRepository.updateWorkoutSet(updatedSet)
            _uiState.update { state ->
                state.copy(
                    exerciseItems = state.exerciseItems.map { item ->
                        if (item.workoutExercise.id == updatedSet.workoutExerciseId) {
                            item.copy(
                                sets = item.sets.map { set ->
                                    if (set.id == updatedSet.id) updatedSet else set
                                }
                            )
                        } else item
                    }
                )
            }
            updateExerciseWeights(updatedSet)
        }
    }

    fun deleteSet(workoutSet: WorkoutSet) {
        viewModelScope.launch {
            val remaining = deleteSetUseCase(workoutSet)
            _uiState.update { state ->
                state.copy(
                    exerciseItems = state.exerciseItems.map { item ->
                        if (item.workoutExercise.id == workoutSet.workoutExerciseId) {
                            item.copy(sets = remaining)
                        } else item
                    }
                )
            }
        }
    }

    fun reorderExercises(fromIndex: Int, toIndex: Int) {
        val currentItems = _uiState.value.exerciseItems
        if (fromIndex < 0 || fromIndex >= currentItems.size ||
            toIndex < 0 || toIndex >= currentItems.size) return

        val reorderedItems = WorkoutOrdering.move(
            items = currentItems,
            fromIndex = fromIndex,
            toIndex = toIndex,
            orderOf = { it.workoutExercise.order },
            withOrder = { item, order ->
                item.copy(workoutExercise = item.workoutExercise.copy(order = order))
            }
        )
        _uiState.update { it.copy(exerciseItems = reorderedItems) }
        viewModelScope.launch {
            reorderWorkoutExercises(reorderedItems.map { it.workoutExercise })
        }
    }

    fun endWorkout() {
        viewModelScope.launch {
            val workoutId = _uiState.value.workout?.id ?: return@launch
            _uiState.update { it.copy(isSaving = true) }
            workoutRepository.setEndTime(workoutId, Date())
            _uiState.update { it.copy(isSaving = false, isComplete = true) }
        }
    }

    fun resolveSlot(
        unresolvedSlot: UnresolvedSlotItem,
        exerciseWithCategories: ExerciseWithCategories
    ) {
        viewModelScope.launch {
            val workoutId = _uiState.value.workout?.id ?: return@launch

            val sets = resolveFlexibleSlot(
                workoutExerciseId = unresolvedSlot.workoutExerciseId,
                exerciseId = exerciseWithCategories.exercise.id,
                setScheme = unresolvedSlot.routineSlot.setScheme
            )
            val newItem = WorkoutExerciseItem(
                workoutExercise = WorkoutExercise(
                    id = unresolvedSlot.workoutExerciseId,
                    workoutId = workoutId,
                    exerciseId = exerciseWithCategories.exercise.id,
                    order = unresolvedSlot.order,
                    routineSlotId = unresolvedSlot.routineSlot.id
                ),
                exercise = exerciseWithCategories.exercise,
                categories = exerciseWithCategories.categories.map { it.name },
                sets = sets,
                setScheme = unresolvedSlot.routineSlot.setScheme
            )
            _uiState.update { state ->
                state.copy(
                    exerciseItems = WorkoutOrdering.insertByOrder(
                        state.exerciseItems, newItem
                    ) { it.workoutExercise.order },
                    unresolvedSlots = state.unresolvedSlots - unresolvedSlot
                )
            }
        }
    }

    private suspend fun updateExerciseWeights(updatedSet: WorkoutSet) {
        val exerciseItem = _uiState.value.exerciseItems
            .find { it.workoutExercise.id == updatedSet.workoutExerciseId }
            ?: return
        val exercise = exerciseItem.exercise
        val allWeights = exerciseItem.sets.map { it.weight }
        val newPr = allWeights.maxOrNull() ?: 0f
        val newLatest = updatedSet.weight
        if (newPr > exercise.prWeight || newLatest != exercise.latestWeight) {
            val updatedExercise = exercise.copy(
                prWeight = maxOf(newPr, exercise.prWeight),
                latestWeight = newLatest
            )
            exerciseRepository.updateExercise(updatedExercise)
            _uiState.update { state ->
                state.copy(
                    exerciseItems = state.exerciseItems.map { item ->
                        if (item.workoutExercise.id == updatedSet.workoutExerciseId) {
                            item.copy(exercise = updatedExercise)
                        } else item
                    }
                )
            }
        }
    }
}