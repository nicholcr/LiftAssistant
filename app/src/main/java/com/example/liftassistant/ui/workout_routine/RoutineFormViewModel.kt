package com.example.liftassistant.ui.workout_routine

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.repos.CategoryRepository
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.data.repos.WorkoutRoutineRepository
import com.example.liftassistant.domain.routine.SaveRoutine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Backs both the add and the edit routine screens. With a routine id in the navigation arguments
 * it loads that routine and saves changes to it; without one it creates a new routine.
 */
class RoutineFormViewModel(
    private val workoutRoutineRepository: WorkoutRoutineRepository,
    private val routineSlotRepository: RoutineSlotRepository,
    private val exerciseRepository: ExerciseRepository,
    categoryRepository: CategoryRepository,
    private val saveRoutineUseCase: SaveRoutine,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }

    private val routineId: Int? = savedStateHandle[EditWorkoutRoutineDestination.routineIdArg]

    var formState by mutableStateOf(RoutineFormState())
        private set

    val availableExercises: StateFlow<List<ExerciseWithCategories>> =
        exerciseRepository.getAllExercisesWithCategoriesStream()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val availableTags: StateFlow<List<Category>> =
        categoryRepository.getAllCategoriesStream()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    init {
        if (routineId != null) {
            viewModelScope.launch { loadRoutine(routineId) }
        }
    }

    private suspend fun loadRoutine(routineId: Int) {
        val routine = workoutRoutineRepository
            .getWorkoutRoutineStream(routineId)
            .filterNotNull()
            .first()

        val slots = routineSlotRepository
            .getSlotsWithCategoriesForRoutineStream(routineId)
            .first()

        val slotFormStates = slots.map { (slot, tags) ->
            val fixedExercise = slot.fixedExerciseId?.let { exerciseId ->
                exerciseRepository
                    .getExerciseWithCategoriesStream(exerciseId)
                    .filterNotNull()
                    .first()
                    .exercise
            }
            RoutineSlotFormState(
                id = slot.id,
                order = slot.order,
                setScheme = slot.setScheme,
                slotType = if (slot.fixedExerciseId != null)
                    SlotType.Fixed else SlotType.Flexible,
                fixedExercise = fixedExercise,
                name = slot.name ?: "",
                tags = tags,
                note = slot.note ?: ""
            )
        }

        // Revalidate: a migrated flexible slot may have no tags yet and needs one before saving.
        formState = RoutineFormReducer.updateName(
            RoutineFormState(name = routine.name, slots = slotFormStates),
            routine.name
        )
    }

    fun updateName(name: String) {
        formState = RoutineFormReducer.updateName(formState, name)
    }

    fun addExercise(exercise: Exercise) {
        formState = RoutineFormReducer.addExercise(formState, exercise)
    }

    fun addFlexibleSlot() {
        formState = RoutineFormReducer.addFlexibleSlot(formState)
    }

    fun removeSlot(index: Int) {
        formState = RoutineFormReducer.removeSlot(formState, index)
    }

    fun updateSlot(index: Int, updatedSlot: RoutineSlotFormState) {
        formState = RoutineFormReducer.updateSlot(formState, index, updatedSlot)
    }

    fun reorderSlots(fromIndex: Int, toIndex: Int) {
        formState = RoutineFormReducer.reorderSlots(formState, fromIndex, toIndex)
    }

    suspend fun saveRoutine() {
        if (!formState.isValid) return
        saveRoutineUseCase(
            routineId = routineId,
            name = formState.name,
            slots = formState.slots.map { it.toRoutineSlot(routineId ?: 0) }
        )
    }
}
