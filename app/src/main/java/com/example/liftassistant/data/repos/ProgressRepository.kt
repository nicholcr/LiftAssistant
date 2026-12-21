package com.example.liftassistant.data.repos

import com.example.liftassistant.data.ProgressSet
import kotlinx.coroutines.flow.Flow

/** Read-only history for the progress screens, computed from finished workouts. */
interface ProgressRepository {
    /** Completed sets of one exercise, newest workout first (see [ProgressSet]). */
    fun getExerciseSetsStream(exerciseId: Int): Flow<List<ProgressSet>>
}
