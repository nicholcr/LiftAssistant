package com.example.liftassistant.data.repos

import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.daos.WorkoutSetDao
import kotlinx.coroutines.flow.Flow
import java.util.Date

class OfflineWorkoutSetRepository(
    private val workoutSetDao: WorkoutSetDao
) : WorkoutSetRepository {
    override fun getSetsForWorkoutExerciseStream(workoutExerciseId: Int): Flow<List<WorkoutSet>> =
        workoutSetDao.getSetsForWorkoutExercise(workoutExerciseId)

    override suspend fun insertWorkoutSet(workoutSet: WorkoutSet): Long =
        workoutSetDao.insert(workoutSet)

    override suspend fun insertAllWorkoutSets(workoutSets: List<WorkoutSet>) =
        workoutSetDao.insertAll(workoutSets)

    override suspend fun updateWorkoutSet(workoutSet: WorkoutSet) =
        workoutSetDao.update(workoutSet)

    override suspend fun deleteWorkoutSet(workoutSet: WorkoutSet) =
        workoutSetDao.delete(workoutSet)

    override suspend fun findSetsForWorkoutExercise(workoutExerciseId: Int): List<WorkoutSet> =
        workoutSetDao.findSetsForWorkoutExercise(workoutExerciseId)

    override suspend fun findLastTimeSets(exerciseId: Int, before: Date, excludeWorkoutId: Int): List<WorkoutSet> =
        workoutSetDao.findLastTimeSets(exerciseId, before, excludeWorkoutId)
}
