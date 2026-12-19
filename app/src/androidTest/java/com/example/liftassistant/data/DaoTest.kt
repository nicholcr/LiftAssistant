package com.example.liftassistant.data

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

/**
 * Pins down how the DAOs behave today, before the refactor changes them. Several of these
 * (stored PR and latest weight, single-category slots) are expected to change in schema v4;
 * update the test with the change rather than deleting it.
 */
@RunWith(AndroidJUnit4::class)
class DaoTest {
    private lateinit var db: LiftAssistantDatabase

    @Before
    fun setUp() {
        db = inMemoryDatabase()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun exercise(name: String): Int =
        db.exerciseDao().insert(Exercise(name = name)).toInt()

    private suspend fun routine(name: String = "Upper"): Int =
        db.workoutRoutineDao().insert(WorkoutRoutine(name = name)).toInt()

    private suspend fun workout(date: Long, endTime: Long? = date + 3_600_000): Int =
        db.workoutDao().insert(
            Workout(name = "Workout", date = Date(date), endTime = endTime?.let(::Date))
        ).toInt()

    private suspend fun workoutExercise(workoutId: Int, exerciseId: Int?, order: Int): Int =
        db.workoutExerciseDao().insert(
            WorkoutExercise(workoutId = workoutId, exerciseId = exerciseId, order = order)
        ).toInt()

    private suspend fun set(workoutExerciseId: Int, order: Int, reps: Int, weight: Float) {
        db.workoutSetDao().insert(
            WorkoutSet(workoutExerciseId = workoutExerciseId, order = order, reps = reps, weight = weight)
        )
    }

    @Test
    fun newDatabaseIsSeededWithDefaultCategories() = runTest {
        val names = db.categoryDao().getAllCategories().first().map { it.name }
        assertEquals(LiftAssistantDatabase.DEFAULT_CATEGORIES.sorted(), names)
    }

    @Test
    fun routineSlotsComeBackInTheirSavedOrder() = runTest {
        val bench = exercise("Bench")
        val routineId = routine()
        db.routineSlotDao().insertAll(
            listOf(
                RoutineSlot(routineId = routineId, order = 2, setScheme = "3x5", categoryLabel = "Push"),
                RoutineSlot(routineId = routineId, order = 0, setScheme = "3x5", fixedExerciseId = bench),
                RoutineSlot(routineId = routineId, order = 1, setScheme = "3x8", categoryLabel = "Pull")
            )
        )
        val orders = db.routineSlotDao().getSlotsForRoutine(routineId).first().map { it.order }
        assertEquals(listOf(0, 1, 2), orders)
    }

    @Test
    fun syncSlotsKeepsIdsOfSlotsThatStay() = runTest {
        val bench = exercise("Bench")
        val routineId = routine()
        db.routineSlotDao().insertAll(
            listOf(
                RoutineSlot(routineId = routineId, order = 0, setScheme = "3x5", fixedExerciseId = bench),
                RoutineSlot(routineId = routineId, order = 1, setScheme = "3x8", categoryLabel = "Pull")
            )
        )
        val before = db.routineSlotDao().getSlotsForRoutine(routineId).first()

        db.routineSlotDao().syncSlotsForRoutine(
            routineId,
            listOf(
                before[1].copy(order = 0),
                RoutineSlot(routineId = routineId, order = 1, setScheme = "2x10", categoryLabel = "Core")
            )
        )

        val after = db.routineSlotDao().getSlotsForRoutine(routineId).first()
        assertEquals(2, after.size)
        assertEquals(before[1].id, after[0].id)
        assertTrue(after.none { it.id == before[0].id })
    }

    @Test
    fun workoutExercisesComeBackInTheirSavedOrder() = runTest {
        val a = exercise("A")
        val b = exercise("B")
        val workoutId = workout(date = 1_000)
        workoutExercise(workoutId, b, order = 1)
        workoutExercise(workoutId, a, order = 0)
        val ids = db.workoutExerciseDao().getExercisesForWorkout(workoutId).first().map { it.exerciseId }
        assertEquals(listOf(a, b), ids)
    }

    @Test
    fun inProgressWorkoutIsTheOneWithoutAnEndTime() = runTest {
        workout(date = 1_000)
        val open = workout(date = 2_000, endTime = null)
        assertEquals(open, db.workoutDao().getInProgressWorkout().first()?.id)
    }

    @Test
    fun prAndLatestWeightQueriesReadHistory() = runTest {
        val bench = exercise("Bench")
        val older = workoutExercise(workout(date = 1_000), bench, order = 0)
        set(older, order = 0, reps = 5, weight = 185f)
        val newer = workoutExercise(workout(date = 2_000), bench, order = 0)
        set(newer, order = 0, reps = 5, weight = 135f)
        set(newer, order = 1, reps = 5, weight = 155f)

        assertEquals(185f, db.exerciseDao().getPrWeightForExercise(bench).first())
        assertEquals(155f, db.exerciseDao().getLatestWeightForExercise(bench).first())
    }

    @Test
    fun prQueryIsNullWithoutHistory() = runTest {
        assertNull(db.exerciseDao().getPrWeightForExercise(exercise("Squat")).first())
    }

    @Test
    fun deletingAWorkoutCascadesToItsExercisesAndSets() = runTest {
        val bench = exercise("Bench")
        val workoutId = workout(date = 1_000)
        val weId = workoutExercise(workoutId, bench, order = 0)
        set(weId, order = 0, reps = 5, weight = 135f)

        db.workoutDao().delete(db.workoutDao().getWorkout(workoutId).first())

        assertTrue(db.workoutExerciseDao().getExercisesForWorkout(workoutId).first().isEmpty())
        assertTrue(db.workoutSetDao().getSetsForWorkoutExercise(weId).first().isEmpty())
    }

    @Test
    fun anExerciseWithHistoryCannotBeDeletedDirectly() = runTest {
        val bench = exercise("Bench")
        workoutExercise(workout(date = 1_000), bench, order = 0)
        val row = db.exerciseDao().getExerciseWithCategories(bench).first()!!.exercise
        try {
            db.exerciseDao().delete(row)
            fail("Expected the RESTRICT foreign key to block the delete")
        } catch (expected: SQLiteConstraintException) {
            // The workout history still points at the exercise.
        }
    }

    @Test
    fun deleteIfUnusedReportsUsageInsteadOfThrowing() = runTest {
        val bench = exercise("Bench")
        workoutExercise(workout(date = 1_000), bench, order = 0)
        val row = db.exerciseDao().getExerciseWithCategories(bench).first()!!.exercise

        val usage = db.exerciseDao().deleteIfUnused(row)

        assertEquals(1, usage.workoutCount)
        assertTrue(usage.isInUse)
        assertEquals(bench, db.exerciseDao().getExerciseWithCategories(bench).first()?.exercise?.id)
    }

    @Test
    fun deletingARoutineDetachesItsWorkouts() = runTest {
        val routineId = routine()
        val workoutId = db.workoutDao().insert(
            Workout(name = "Upper", routineUsedId = routineId, endTime = Date())
        ).toInt()

        db.workoutRoutineDao().delete(db.workoutRoutineDao().getWorkoutRoutine(routineId).first())

        assertNull(db.workoutDao().getWorkout(workoutId).first().routineUsedId)
    }
}
