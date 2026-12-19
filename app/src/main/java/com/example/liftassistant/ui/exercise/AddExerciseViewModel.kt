package com.example.liftassistant.ui.exercise

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.repos.CategoryRepository
import com.example.liftassistant.domain.exercise.RenameCategory
import com.example.liftassistant.domain.exercise.SaveExercise
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AddExerciseViewModel(
    private val categoryRepository: CategoryRepository,
    private val saveExerciseUseCase: SaveExercise,
    private val renameCategoryUseCase: RenameCategory
) : ViewModel() {

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }

    var formState by mutableStateOf(ExerciseFormState())
        private set

    val availableCategories: StateFlow<List<Category>> =
        categoryRepository.getAllCategoriesStream()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    fun updateFormState(newState: ExerciseFormState) {
        formState = newState.copy(isValid = validateInput(newState))
    }

    private fun validateInput(state: ExerciseFormState): Boolean {
        return state.name.isNotBlank()
    }

    suspend fun saveExercise() {
        if (!validateInput(formState)) return
        saveExerciseUseCase(formState.toExercise(), formState.selectedCategories.map { it.id })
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