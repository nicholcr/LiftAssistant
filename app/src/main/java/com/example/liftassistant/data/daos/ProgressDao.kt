package com.example.liftassistant.data.daos

import androidx.room.Dao
import androidx.room.Query
import com.example.liftassistant.data.PrSet
import com.example.liftassistant.data.ProgressSet
import com.example.liftassistant.data.TagSetCount
import com.example.liftassistant.data.WorkoutTiming
import com.example.liftassistant.data.WorkoutTotals
import kotlinx.coroutines.flow.Flow
import java.util.Date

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

    /**
     * Every completed set with at least one rep in a finished workout, archived exercises
     * included, oldest workout first. PR history is worked out from these.
     */
    @Query(
        """
        SELECT e.id AS exerciseId, e.name AS exerciseName, e.isBodyweight AS isBodyweight,
            w.id AS workoutId, w.date AS date, ws.weight AS weight, ws.reps AS reps
        FROM workout_sets ws
        INNER JOIN workout_exercises we ON ws.workoutExerciseId = we.id
        INNER JOIN workouts w ON we.workoutId = w.id
        INNER JOIN exercises e ON e.id = we.exerciseId
        WHERE w.endTime IS NOT NULL AND ws.completedAt IS NOT NULL AND ws.reps > 0
        ORDER BY w.date, w.id
        """
    )
    fun getAllCompletedSets(): Flow<List<PrSet>>

    /**
     * Completed sets per tag in finished workouts started from [since] up to (not including)
     * [until], most first. A set
     * counts once for each tag on its exercise. The built-in Favorites tag isn't a muscle group,
     * so it is left out.
     */
    @Query(
        """
        SELECT c.name AS tag, COUNT(*) AS sets
        FROM workout_sets ws
        INNER JOIN workout_exercises we ON ws.workoutExerciseId = we.id
        INNER JOIN workouts w ON we.workoutId = w.id
        INNER JOIN exercise_categories ec ON ec.exerciseId = we.exerciseId
        INNER JOIN categories c ON c.id = ec.categoryId
        WHERE w.endTime IS NOT NULL AND ws.completedAt IS NOT NULL AND ws.reps > 0
            AND w.date >= :since AND w.date < :until
            AND NOT (c.isBuiltIn AND c.name = 'Favorites')
        GROUP BY c.id
        ORDER BY sets DESC, c.name COLLATE NOCASE
        """
    )
    fun getSetsPerTag(since: Date, until: Date): Flow<List<TagSetCount>>

    /**
     * Every finished workout's start and end, oldest first, with its last set ticked at least a
     * minute before the end (sets EndWorkout completed carry the end time itself).
     */
    @Query(
        """
        SELECT w.id AS workoutId, w.name AS name, w.date AS date, w.endTime AS endTime,
            MAX(CASE WHEN ws.completedAt > w.date AND ws.completedAt < w.endTime - 60000
                THEN ws.completedAt END) AS lastSetAt
        FROM workouts w
        LEFT JOIN workout_exercises we ON we.workoutId = w.id
        LEFT JOIN workout_sets ws ON ws.workoutExerciseId = we.id
        WHERE w.endTime IS NOT NULL
        GROUP BY w.id
        ORDER BY w.date, w.id
        """
    )
    fun getWorkoutTimings(): Flow<List<WorkoutTiming>>
}
