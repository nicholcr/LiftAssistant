package com.example.liftassistant.data.daos

import androidx.room.Dao
import androidx.room.Query
import com.example.liftassistant.data.ProgressSet
import kotlinx.coroutines.flow.Flow

/** Read-only queries behind the progress screens. */
@Dao
interface ProgressDao {
    /**
     * Every completed set of [exerciseId] with at least one rep, from finished workouts only:
     * newest workout first, then in the order the sets were done.
     */
    @Query(
        """
        SELECT w.id AS workoutId, w.name AS workoutName, w.date AS date,
            ws.weight AS weight, ws.reps AS reps, ws.isAmrap AS isAmrap
        FROM workout_sets ws
        INNER JOIN workout_exercises we ON ws.workoutExerciseId = we.id
        INNER JOIN workouts w ON we.workoutId = w.id
        WHERE we.exerciseId = :exerciseId AND w.endTime IS NOT NULL
            AND ws.completedAt IS NOT NULL AND ws.reps > 0
        ORDER BY w.date DESC, w.id DESC, we.`order`, we.id, ws.`order`, ws.id
        """
    )
    fun getExerciseSets(exerciseId: Int): Flow<List<ProgressSet>>
}
