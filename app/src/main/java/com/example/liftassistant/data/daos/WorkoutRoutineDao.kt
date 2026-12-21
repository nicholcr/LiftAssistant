package com.example.liftassistant.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.liftassistant.data.RoutineSearchTerm
import com.example.liftassistant.data.WorkoutRoutine
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutRoutineDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(workoutRoutine: WorkoutRoutine): Long

    @Update
    suspend fun update(workoutRoutine: WorkoutRoutine)

    @Delete
    suspend fun delete(workoutRoutine: WorkoutRoutine)

    @Query("SELECT * from workout_routines WHERE id = :id")
    fun getWorkoutRoutine(id: Int): Flow<WorkoutRoutine?>

    @Query("SELECT * FROM workout_routines ORDER BY name ASC")
    fun getAllWorkoutRoutine(): Flow<List<WorkoutRoutine>>

    /**
     * For each routine slot, the text the routine list search matches besides the routine's
     * name: the fixed exercise's name, or the flexible slot's name.
     */
    @Query(
        """
        SELECT s.routineId AS routineId, COALESCE(e.name, s.name) AS term
        FROM routine_slots s
        LEFT JOIN exercises e ON e.id = s.fixedExerciseId
        WHERE COALESCE(e.name, s.name) IS NOT NULL
        ORDER BY s.routineId, s.`order`, s.id
        """
    )
    fun getRoutineSearchTerms(): Flow<List<RoutineSearchTerm>>

    @Query("SELECT * FROM workout_routines WHERE id = :id")
    suspend fun findWorkoutRoutine(id: Int): WorkoutRoutine?
}
