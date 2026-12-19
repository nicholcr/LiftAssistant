package com.example.liftassistant.ui.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseUsage
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.repos.CategoryRepository
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.domain.exercise.DeleteExercise
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExerciseListViewModel(
    private val exerciseRepository: ExerciseRepository,
    categoryRepository: CategoryRepository,
    private val deleteExerciseUseCase: DeleteExercise
) : ViewModel() {

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }

    val uiState: StateFlow<ExerciseListUiState> = combine(
        exerciseRepository.getAllExercisesWithCategoriesStream(),
        categoryRepository.getAllCategoriesStream(),
        exerciseRepository.getExerciseStatsStream()
    ) { exercises, categories, stats ->
        ExerciseListUiState(
            exerciseList = exercises,
            allCategories = categories,
            stats = stats
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
        initialValue = ExerciseListUiState()
    )

    private val _pendingDeletion = MutableStateFlow<PendingExerciseDeletion?>(null)

    /** The exercise the user asked to delete, waiting for them to confirm (R-EX-8). */
    val pendingDeletion: StateFlow<PendingExerciseDeletion?> = _pendingDeletion.asStateFlow()

    fun requestDelete(exercise: Exercise) {
        viewModelScope.launch {
            _pendingDeletion.value = PendingExerciseDeletion(
                exercise = exercise,
                usage = exerciseRepository.findExerciseUsage(exercise.id)
            )
        }
    }

    fun confirmDelete() {
        val pending = _pendingDeletion.value ?: return
        _pendingDeletion.value = null
        viewModelScope.launch { deleteExerciseUseCase(pending.exercise) }
    }

    fun dismissDelete() {
        _pendingDeletion.value = null
    }
}

/** An exercise waiting for delete confirmation. One that is in use will be archived. */
data class PendingExerciseDeletion(
    val exercise: Exercise,
    val usage: ExerciseUsage
)

data class ExerciseListUiState(
    val exerciseList: List<ExerciseWithCategories> = emptyList(),
    val allCategories: List<Category> = emptyList(),
    val stats: Map<Int, ExerciseStats> = emptyMap()
)
