package com.example.liftassistant.data.repos

import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseCategory
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseUsage
import com.example.liftassistant.data.ExerciseWithCategories
import kotlinx.coroutines.flow.Flow

/**
 * Exercises. Lists and the category filter leave out archived exercises; reads by id don't, so
 * past workouts can still show them. Inserts and updates store [Exercise.normalized].
 */
interface ExerciseRepository {
    fun getAllExercisesWithCategoriesStream(): Flow<List<ExerciseWithCategories>>
    fun getExerciseWithCategoriesStream(id: Int): Flow<ExerciseWithCategories?>
    fun getExercisesWithCategoriesByCategoryNameStream(categoryName: String): Flow<List<ExerciseWithCategories>>

    /** Computed PR and latest weight, keyed by exercise id. Exercises with no history are absent. */
    fun getExerciseStatsStream(): Flow<Map<Int, ExerciseStats>>
    suspend fun insertExercise(exercise: Exercise): Long
    suspend fun insertExerciseCategory(exerciseCategory: ExerciseCategory)
    suspend fun insertAllExerciseCategories(exerciseCategories: List<ExerciseCategory>)
    suspend fun deleteAllCategoriesForExercise(exerciseId: Int)
    suspend fun updateExercise(exercise: Exercise)
    suspend fun deleteExercise(exercise: Exercise)

    /** How many workouts and routines refer to the exercise. */
    suspend fun findExerciseUsage(exerciseId: Int): ExerciseUsage

    /** The active exercise whose name matches [name], ignoring case and surrounding spaces. */
    suspend fun findActiveExerciseByName(name: String): Exercise?

    /** One-shot read, safe to call inside a transaction. */
    suspend fun findExerciseWithCategories(id: Int): ExerciseWithCategories?
}
