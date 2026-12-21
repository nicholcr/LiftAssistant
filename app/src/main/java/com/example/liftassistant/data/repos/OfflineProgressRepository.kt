package com.example.liftassistant.data.repos

import com.example.liftassistant.data.PrSet
import com.example.liftassistant.data.ProgressSet
import com.example.liftassistant.data.TagSetCount
import com.example.liftassistant.data.WorkoutTiming
import com.example.liftassistant.data.WorkoutTotals
import com.example.liftassistant.data.daos.ProgressDao
import kotlinx.coroutines.flow.Flow
import java.util.Date

class OfflineProgressRepository(
    private val progressDao: ProgressDao
) : ProgressRepository {
    override fun getExerciseSetsStream(exerciseId: Int): Flow<List<ProgressSet>> =
        progressDao.getExerciseSets(exerciseId)

    override fun getWorkoutTotalsStream(): Flow<List<WorkoutTotals>> =
        progressDao.getWorkoutTotals()

    override fun getAllCompletedSetsStream(): Flow<List<PrSet>> =
        progressDao.getAllCompletedSets()

    override fun getSetsPerTagStream(since: Date, until: Date): Flow<List<TagSetCount>> =
        progressDao.getSetsPerTag(since, until)

    override fun getWorkoutTimingsStream(): Flow<List<WorkoutTiming>> = progressDao.getWorkoutTimings()
}
