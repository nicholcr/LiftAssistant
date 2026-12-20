package com.example.liftassistant.ui.exercise

import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseCategory

data class ExerciseFormState(
    val name: String = "",
    val isBodyweight: Boolean = false,
    val selectedCategories: List<Category> = emptyList(),
    val isValid: Boolean = false,
    /** Set when saving failed because another exercise already has this name (R-EX-7). */
    val nameTakenBy: String? = null,
    /** PR and latest weight as typed; shown only when editing an existing exercise. */
    val prText: String = "",
    val latestText: String = "",
    /** The values shown when the form opened, to tell whether the user changed them. */
    val loadedPr: Float? = null,
    val loadedLatest: Float? = null,
    val canOverrideStats: Boolean = false
)

fun ExerciseFormState.toExercise(id: Int = 0): Exercise = Exercise(
    id = id,
    name = name.trim(),
    isBodyweight = isBodyweight
)

fun ExerciseFormState.toExerciseCategoryList(exerciseId: Int): List<ExerciseCategory> =
    selectedCategories.map { category ->
        ExerciseCategory(
            exerciseId = exerciseId,
            categoryId = category.id
        )
    }