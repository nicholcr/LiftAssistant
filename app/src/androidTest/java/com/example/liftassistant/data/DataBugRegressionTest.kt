package com.example.liftassistant.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.liftassistant.data.repos.OfflineExerciseRepository
import com.example.liftassistant.domain.exercise.DeleteExercise
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataBugRegressionTest {

    private lateinit var db: LiftAssistantDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LiftAssistantDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private suspend fun newExercise(name: String): Exercise {
        val id = db.exerciseDao().insert(Exercise(name = name)).toInt()
        return Exercise(id = id, name = name)
    }

    private suspend fun newRoutine(): Int =
        db.workoutRoutineDao().insert(WorkoutRoutine(name = "Routine")).toInt()

    private fun deleteExercise() = DeleteExercise(
        OfflineExerciseRepository(db.exerciseDao()),
        RoomTransactionRunner(db)
    )

    @Test
    fun deletingUnusedExerciseRemovesIt() = runBlocking {
        val exercise = newExercise("Squat")

        val outcome = deleteExercise()(exercise)

        assertEquals(DeleteExercise.Outcome.DELETED, outcome)
        assertNull(db.exerciseDao().getExerciseWithCategories(exercise.id).first())
    }

    @Test
    fun deletingExerciseUsedInWorkoutAndRoutineArchivesIt() = runBlocking {
        val exercise = newExercise("Squat")
        val routineId = newRoutine()
        db.routineSlotDao().insert(
            RoutineSlot(routineId = routineId, order = 0, setScheme = "3x5", fixedExerciseId = exercise.id)
        )
        val workoutId = db.workoutDao().insert(Workout(name = "W")).toInt()
        db.workoutExerciseDao().insert(
            WorkoutExercise(workoutId = workoutId, exerciseId = exercise.id, order = 0)
        )

        val outcome = deleteExercise()(exercise)

        assertEquals(DeleteExercise.Outcome.ARCHIVED, outcome)
        val stored = db.exerciseDao().getExerciseWithCategories(exercise.id).first()?.exercise
        assertNotNull(stored?.archivedAt)
        assertNull(stored?.nameKey)
        assertTrue(db.exerciseDao().getAllExercisesWithCategories().first().isEmpty())
        assertEquals(1, db.workoutExerciseDao().getExercisesForWorkout(workoutId).first().size)
    }

    @Test
    fun slotsAndWorkoutExercisesComeBackInOrder() = runBlocking {
        val routineId = newRoutine()
        val exercise = newExercise("Bench")
        // Insert out of order so that id order differs from the `order` column.
        listOf(2, 0, 1).forEach { order ->
            db.routineSlotDao().insert(
                RoutineSlot(routineId = routineId, order = order, setScheme = "1x$order", fixedExerciseId = exercise.id)
            )
        }
        val workoutId = db.workoutDao().insert(Workout(name = "W")).toInt()
        listOf(2, 0, 1).forEach { order ->
            db.workoutExerciseDao().insert(
                WorkoutExercise(workoutId = workoutId, exerciseId = exercise.id, order = order)
            )
        }

        val slots = db.routineSlotDao().getSlotsForRoutine(routineId).first()
        val workoutExercises = db.workoutExerciseDao().getExercisesForWorkout(workoutId).first()

        assertEquals(listOf(0, 1, 2), slots.map { it.order })
        assertEquals(listOf(0, 1, 2), workoutExercises.map { it.order })
    }

    @Test
    fun syncingSlotsKeepsIdsAndWorkoutLinks() = runBlocking {
        val routineId = newRoutine()
        val squat = newExercise("Squat")
        val bench = newExercise("Bench")
        db.routineSlotDao().insertAll(
            listOf(
                RoutineSlot(routineId = routineId, order = 0, setScheme = "3x5", fixedExerciseId = squat.id),
                RoutineSlot(routineId = routineId, order = 1, setScheme = "3x5", fixedExerciseId = bench.id)
            )
        )
        val (squatSlot, benchSlot) = db.routineSlotDao().getSlotsForRoutine(routineId).first()
        val workoutId = db.workoutDao().insert(Workout(name = "W")).toInt()
        val squatWeId = db.workoutExerciseDao().insert(
            WorkoutExercise(workoutId = workoutId, exerciseId = squat.id, order = 0, routineSlotId = squatSlot.id)
        ).toInt()
        val benchWeId = db.workoutExerciseDao().insert(
            WorkoutExercise(workoutId = workoutId, exerciseId = bench.id, order = 1, routineSlotId = benchSlot.id)
        ).toInt()

        // Edit: change the squat scheme, remove bench, add a flexible slot.
        db.routineSlotDao().syncSlotsForRoutine(
            routineId,
            listOf(
                squatSlot.copy(setScheme = "5x5"),
                RoutineSlot(routineId = routineId, order = 1, setScheme = "3x10", categoryLabel = "Back")
            )
        )

        val slots = db.routineSlotDao().getSlotsForRoutine(routineId).first()
        assertEquals(2, slots.size)
        assertEquals(squatSlot.id, slots[0].id)
        assertEquals("5x5", slots[0].setScheme)
        assertEquals("Back", slots[1].categoryLabel)
        assertTrue(slots[1].id != benchSlot.id)

        val squatWe = db.workoutExerciseDao().getWorkoutExercise(squatWeId).first()
        val benchWe = db.workoutExerciseDao().getWorkoutExercise(benchWeId).first()
        assertEquals(squatSlot.id, squatWe?.routineSlotId)
        // The removed slot's workout entry stays, with its link cleared by SET_NULL.
        assertNotNull(benchWe)
        assertNull(benchWe?.routineSlotId)
    }
}
