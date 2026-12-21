package com.example.liftassistant.data.repos

import com.example.liftassistant.data.ProgressSet
import com.example.liftassistant.data.daos.ProgressDao
import kotlinx.coroutines.flow.Flow

class OfflineProgressRepository(
    private val progressDao: ProgressDao
) : ProgressRepository {
    override fun getExerciseSetsStream(exerciseId: Int): Flow<List<ProgressSet>> =
        progressDao.getExerciseSets(exerciseId)
}
