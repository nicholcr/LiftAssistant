package com.example.liftassistant.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseCategory
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseUsage
import com.example.liftassistant.data.ExerciseWithCategories
import kotlinx.coroutines.flow.Flow

private const val COUNTED_SETS = """
    SELECT we.exerciseId AS exerciseId, w.date AS date, ws.weight AS weight
    FROM workout_sets ws
    INNER JOIN workout_exercises we ON ws.workoutExerciseId = we.id
    INNER JOIN workouts w ON we.workoutId = w.id
    WHERE w.endTime IS NOT NULL AND ws.completedAt IS NOT NULL AND ws.reps > 0
        AND we.exerciseId IS NOT NULL
"""

private const val STATS_QUERY = """
    SELECT s.exerciseId AS exerciseId,
        MAX(s.weight) AS prWeight,
        MAX(CASE WHEN s.date = recent.date THEN s.weight END) AS latestWeight
    FROM ($COUNTED_SETS) s
    INNER JOIN (
        SELECT exerciseId, MAX(date) AS date FROM ($COUNTED_SETS) GROUP BY exerciseId
    ) recent ON recent.exerciseId = s.exerciseId
    GROUP BY s.exerciseId
"""

@Dao
interface ExerciseDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(exercise: Exercise): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExerciseCategory(exerciseCategory: ExerciseCategory)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAllExerciseCategories(exerciseCategories: List<ExerciseCategory>)

    @Update
    suspend fun update(exercise: Exercise)

    @Delete
    suspend fun delete(exercise: Exercise)

    @Query("SELECT COUNT(DISTINCT workoutId) FROM workout_exercises WHERE exerciseId = :exerciseId")
    suspend fun countWorkoutsUsingExercise(exerciseId: Int): Int

    @Query("SELECT COUNT(DISTINCT routineId) FROM routine_slots WHERE fixedExerciseId = :exerciseId")
    suspend fun countRoutinesUsingExercise(exerciseId: Int): Int

    /** The active (not archived) exercise with this name key, if any. */
    @Query("SELECT * FROM exercises WHERE nameKey = :nameKey LIMIT 1")
    suspend fun findActiveByNameKey(nameKey: String): Exercise?

    @Query("DELETE FROM exercise_categories WHERE exerciseId = :exerciseId")
    suspend fun deleteAllCategoriesForExercise(exerciseId: Int)

    @Transaction
    @Query("SELECT * from exercises WHERE id = :id")
    fun getExerciseWithCategories(id: Int): Flow<ExerciseWithCategories?>

    @Transaction
    @Query("SELECT * from exercises WHERE archivedAt IS NULL ORDER BY name COLLATE NOCASE ASC")
    fun getAllExercisesWithCategories(): Flow<List<ExerciseWithCategories>>

    @Transaction
    @Query("""
        SELECT DISTINCT e.* FROM exercises e
        INNER JOIN exercise_categories ec ON e.id = ec.exerciseId
        INNER JOIN categories c ON ec.categoryId = c.id
        WHERE c.name = :categoryName AND e.archivedAt IS NULL
        ORDER BY e.name COLLATE NOCASE ASC
    """)
    fun getExercisesWithCategoriesByCategoryName(categoryName: String): Flow<List<ExerciseWithCategories>>

    /**
     * PR and latest weight for every exercise that has a completed set (at least one rep) in a
     * finished workout. See [ExerciseStats] for the definitions.
     */
    @Query(STATS_QUERY)
    fun getAllExerciseStats(): Flow<List<ExerciseStats>>

    @Transaction
    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun findExerciseWithCategories(id: Int): ExerciseWithCategories?
}
