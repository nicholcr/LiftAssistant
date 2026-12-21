package com.example.liftassistant.data.repos

import com.example.liftassistant.data.PrSet
import com.example.liftassistant.data.ProgressSet
import com.example.liftassistant.data.TagSetCount
import com.example.liftassistant.data.WorkoutTiming
import com.example.liftassistant.data.WorkoutTotals
import kotlinx.coroutines.flow.Flow
import java.util.Date

/** Read-only history for the progress screens, computed from finished workouts. */
interface ProgressRepository {
    /** Completed sets of one exercise, newest workout first (see [ProgressSet]). */
    fun getExerciseSetsStream(exerciseId: Int): Flow<List<ProgressSet>>

    /** Every finished workout with its totals, oldest first (see [WorkoutTotals]). */
    fun getWorkoutTotalsStream(): Flow<List<WorkoutTotals>>

    /** Every counted set of every exercise, oldest workout first (see [PrSet]). */
    fun getAllCompletedSetsStream(): Flow<List<PrSet>>

    /** Completed sets per tag in workouts started on or after [since], most first. */
    fun getSetsPerTagStream(since: Date, until: Date): Flow<List<TagSetCount>>

    /** Every finished workout's start, end and last ticked set, oldest first. */
    fun getWorkoutTimingsStream(): Flow<List<WorkoutTiming>>
}
