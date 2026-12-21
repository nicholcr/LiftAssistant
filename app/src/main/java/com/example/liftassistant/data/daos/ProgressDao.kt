package com.example.liftassistant.data.daos

import androidx.room.Dao
import androidx.room.Query
import com.example.liftassistant.data.ProgressSet
import com.example.liftassistant.data.WorkoutTotals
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

    /**
     * Every finished workout, oldest first, with its completed set count and volume (weight ×
     * reps over completed sets with added weight), counted the same way as the workout summary.
     */
    @Query(
        """
        SELECT w.id AS workoutId, w.date AS date, w.endTime AS endTime,
            COUNT(ws.id) AS completedSets,
            COALESCE(SUM(CASE WHEN ws.weight > 0 THEN ws.weight * ws.reps ELSE 0 END), 0) AS volume
        FROM workouts w
        LEFT JOIN workout_exercises we ON we.workoutId = w.id
        LEFT JOIN workout_sets ws ON ws.workoutExerciseId = we.id AND ws.completedAt IS NOT NULL
        WHERE w.endTime IS NOT NULL
        GROUP BY w.id
        ORDER BY w.date, w.id
        """
    )
    fun getWorkoutTotals(): Flow<List<WorkoutTotals>>
}
