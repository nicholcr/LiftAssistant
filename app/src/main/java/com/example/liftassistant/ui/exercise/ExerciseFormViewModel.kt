package com.example.liftassistant.ui.exercise

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.repos.CategoryRepository
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.domain.exercise.RenameCategory
import com.example.liftassistant.domain.exercise.SaveExercise
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Backs both the add and the edit exercise screens. With an exercise id in the navigation
 * arguments it loads that exercise and saves changes to it; without one it creates a new exercise.
 */
class ExerciseFormViewModel(
    private val exerciseRepository: ExerciseRepository,
    private val categoryRepository: CategoryRepository,
    private val saveExerciseUseCase: SaveExercise,
    private val renameCategoryUseCase: RenameCategory,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }

    private val exerciseId: Int? = savedStateHandle[EditExerciseDestination.exerciseIdArg]

    var formState by mutableStateOf(ExerciseFormState())
        private set

    val availableCategories: StateFlow<List<Category>> =
        categoryRepository.getAllCategoriesStream()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    init {
        if (exerciseId != null) loadExercise(exerciseId)
    }

    private fun loadExercise(exerciseId: Int) {
        viewModelScope.launch {
            val exerciseWithCategories = exerciseRepository
                .getExerciseWithCategoriesStream(exerciseId)
                .filterNotNull()
                .first()
            formState = ExerciseFormState(
                name = exerciseWithCategories.exercise.name,
                isBodyweight = exerciseWithCategories.exercise.isBodyweight,
                selectedCategories = exerciseWithCategories.categories,
                prWeight = exerciseWithCategories.exercise.prWeight,
                latestWeight = exerciseWithCategories.exercise.latestWeight,
                isValid = true
            )
        }
    }

    fun updateFormState(newState: ExerciseFormState) {
        formState = newState.copy(isValid = validateInput(newState))
    }

    private fun validateInput(state: ExerciseFormState): Boolean {
        return state.name.isNotBlank()
    }

    suspend fun saveExercise() {
        if (!validateInput(formState)) return
        saveExerciseUseCase(
            formState.toExercise(id = exerciseId ?: 0),
            formState.selectedCategories.map { it.id }
        )
    }

    suspend fun addCategory(name: String) {
        if (name.isBlank()) return
        categoryRepository.insertCategory(Category(name = name.trim()))
    }

    suspend fun deleteCategory(category: Category) {
        categoryRepository.deleteCategory(category)
        formState = formState.copy(
            selectedCategories = formState.selectedCategories.filter {
                it.id != category.id
            }
        )
    }

    suspend fun renameCategory(category: Category, newName: String) {
        val renamed = renameCategoryUseCase(category, newName) ?: return
        formState = formState.copy(
            selectedCategories = formState.selectedCategories.map {
                if (it.id == category.id) renamed else it
            }
        )
    }

    suspend fun getExerciseCountForCategory(categoryId: Int): Int =
        categoryRepository.getExerciseCountForCategory(categoryId)
}