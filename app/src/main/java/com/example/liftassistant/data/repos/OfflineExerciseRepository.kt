package com.example.liftassistant.data.repos

import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseCategory
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseUsage
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.daos.ExerciseDao
import com.example.liftassistant.data.exerciseNameKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OfflineExerciseRepository(
    private val exerciseDao: ExerciseDao
) : ExerciseRepository {
    override fun getAllExercisesWithCategoriesStream(): Flow<List<ExerciseWithCategories>> =
        exerciseDao.getAllExercisesWithCategories()

    override fun getExerciseWithCategoriesStream(id: Int): Flow<ExerciseWithCategories?> =
        exerciseDao.getExerciseWithCategories(id)

    override fun getExercisesWithCategoriesByCategoryNameStream(categoryName: String): Flow<List<ExerciseWithCategories>> =
        exerciseDao.getExercisesWithCategoriesByCategoryName(categoryName)

    override fun getExerciseStatsStream(): Flow<Map<Int, ExerciseStats>> =
        exerciseDao.getAllExerciseStats().map { stats -> stats.associateBy { it.exerciseId } }

    override suspend fun insertExercise(exercise: Exercise): Long =
        exerciseDao.insert(exercise.normalized())

    override suspend fun insertExerciseCategory(exerciseCategory: ExerciseCategory) =
        exerciseDao.insertExerciseCategory(exerciseCategory)

    override suspend fun insertAllExerciseCategories(exerciseCategories: List<ExerciseCategory>) =
        exerciseDao.insertAllExerciseCategories(exerciseCategories)

    override suspend fun deleteAllCategoriesForExercise(exerciseId: Int) =
        exerciseDao.deleteAllCategoriesForExercise(exerciseId)

    override suspend fun updateExercise(exercise: Exercise) =
        exerciseDao.update(exercise.normalized())

    override suspend fun deleteExercise(exercise: Exercise) =
        exerciseDao.delete(exercise)

    override suspend fun findExerciseUsage(exerciseId: Int): ExerciseUsage =
        ExerciseUsage(
            workoutCount = exerciseDao.countWorkoutsUsingExercise(exerciseId),
            routineCount = exerciseDao.countRoutinesUsingExercise(exerciseId)
        )

    override suspend fun findActiveExerciseByName(name: String): Exercise? =
        exerciseDao.findActiveByNameKey(exerciseNameKey(name))

    override suspend fun findExerciseWithCategories(id: Int): ExerciseWithCategories? =
        exerciseDao.findExerciseWithCategories(id)
}
