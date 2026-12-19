package com.example.liftassistant.ui.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseUsage
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.repos.CategoryRepository
import com.example.liftassistant.data.repos.ExerciseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExerciseListViewModel(
    private val exerciseRepository: ExerciseRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }

    val uiState: StateFlow<ExerciseListUiState> = combine(
        exerciseRepository.getAllExercisesWithCategoriesStream(),
        categoryRepository.getAllCategoriesStream()
    ) { exercises, categories ->
        ExerciseListUiState(
            exerciseList = exercises,
            allCategories = categories
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
        initialValue = ExerciseListUiState()
    )

    private val _blockedDeletion = MutableStateFlow<BlockedExerciseDeletion?>(null)

    /** Set when a delete was refused because the exercise is still in use. */
    val blockedDeletion: StateFlow<BlockedExerciseDeletion?> = _blockedDeletion.asStateFlow()

    fun deleteExercise(exercise: Exercise) =
        viewModelScope.launch {
            val usage = exerciseRepository.deleteExerciseIfUnused(exercise)
            if (usage.isInUse) {
                _blockedDeletion.value = BlockedExerciseDeletion(exercise.name, usage)
            }
        }

    fun dismissBlockedDeletion() {
        _blockedDeletion.value = null
    }
}

data class BlockedExerciseDeletion(
    val exerciseName: String,
    val usage: ExerciseUsage
)

data class ExerciseListUiState(
    val exerciseList: List<ExerciseWithCategories> = emptyList(),
    val allCategories: List<Category> = emptyList()
)