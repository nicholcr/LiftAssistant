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
import com.example.liftassistant.domain.exercise.DeleteCategory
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
    private val deleteCategoryUseCase: DeleteCategory,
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
                isValid = true
            )
        }
    }

    fun updateFormState(newState: ExerciseFormState) {
        val nameTakenBy = newState.nameTakenBy.takeIf { newState.name == formState.name }
        formState = newState.copy(isValid = validateInput(newState), nameTakenBy = nameTakenBy)
    }

    private fun validateInput(state: ExerciseFormState): Boolean {
        return state.name.isNotBlank()
    }

    /** Saves the exercise and returns true, or returns false and shows why it can't be saved. */
    suspend fun saveExercise(): Boolean {
        if (!validateInput(formState)) return false
        val result = saveExerciseUseCase(
            formState.toExercise(id = exerciseId ?: 0),
            formState.selectedCategories.map { it.id }
        )
        return when (result) {
            is SaveExercise.Result.Saved -> true
            is SaveExercise.Result.NameTaken -> {
                formState = formState.copy(nameTakenBy = result.existingName)
                false
            }
            SaveExercise.Result.BlankName -> false
        }
    }

    suspend fun addCategory(name: String) {
        if (name.isBlank()) return
        categoryRepository.insertCategory(Category(name = name.trim()))
    }

    /**
     * Deletes a custom tag. If routine slots use it, nothing is deleted until the user picks a
     * [replacementId]; the result says how many slots need one.
     */
    suspend fun deleteCategory(category: Category, replacementId: Int?): DeleteCategory.Result {
        val result = deleteCategoryUseCase(category, replacementId)
        if (result == DeleteCategory.Result.Deleted) {
            formState = formState.copy(
                selectedCategories = formState.selectedCategories.filter { it.id != category.id }
            )
        }
        return result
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