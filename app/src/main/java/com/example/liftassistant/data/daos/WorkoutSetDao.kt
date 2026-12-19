package com.example.liftassistant.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.liftassistant.data.WorkoutSet
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface WorkoutSetDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(workoutSet: WorkoutSet): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(workoutSets: List<WorkoutSet>)

    @Update
    suspend fun update(workoutSet: WorkoutSet)

    @Delete
    suspend fun delete(workoutSet: WorkoutSet)

    @Query("SELECT * FROM workout_sets WHERE workoutExerciseId = :workoutExerciseId ORDER BY `order` ASC")
    fun getSetsForWorkoutExercise(workoutExerciseId: Int): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM workout_sets WHERE workoutExerciseId = :workoutExerciseId ORDER BY `order` ASC")
    suspend fun findSetsForWorkoutExercise(workoutExerciseId: Int): List<WorkoutSet>

    /**
     * "Last time" for an exercise (P-CARD-1): the completed sets of the most recent finished
     * workout, started before [before], that has completed sets of it. [excludeWorkoutId] keeps
     * the workout being shown out. Sets come in workout order, then set order.
     */
    @Query(
        """
        SELECT ws.* FROM workout_sets ws
        INNER JOIN workout_exercises we ON we.id = ws.workoutExerciseId
        WHERE we.exerciseId = :exerciseId AND ws.completedAt IS NOT NULL AND we.workoutId = (
            SELECT w.id FROM workouts w
            INNER JOIN workout_exercises we2 ON we2.workoutId = w.id
            INNER JOIN workout_sets ws2 ON ws2.workoutExerciseId = we2.id
            WHERE we2.exerciseId = :exerciseId AND ws2.completedAt IS NOT NULL
                AND w.endTime IS NOT NULL AND w.id != :excludeWorkoutId AND w.date < :before
            ORDER BY w.date DESC, w.id DESC
            LIMIT 1
        )
        ORDER BY we.`order`, we.id, ws.`order`, ws.id
        """
    )
    suspend fun findLastTimeSets(exerciseId: Int, before: Date, excludeWorkoutId: Int): List<WorkoutSet>
}
