package com.example.liftassistant.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.liftassistant.data.repos.OfflineRoutineSlotRepository
import com.example.liftassistant.data.repos.OfflineWorkoutExerciseRepository
import com.example.liftassistant.data.repos.OfflineWorkoutRepository
import com.example.liftassistant.data.repos.OfflineWorkoutRoutineRepository
import com.example.liftassistant.data.repos.OfflineWorkoutSetRepository
import com.example.liftassistant.domain.workout.StartWorkout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomTransactionRunnerTest {
    private lateinit var db: LiftAssistantDatabase
    private lateinit var runner: RoomTransactionRunner

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        runner = RoomTransactionRunner(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun aFailingBlockRollsBackItsWrites() = runTest {
        try {
            runner.run {
                db.workoutDao().insert(Workout(name = "Half written"))
                error("boom")
            }
            fail("Expected the block's exception")
        } catch (expected: IllegalStateException) {
            // The insert above must not survive.
        }
        assertNull(db.workoutDao().findInProgressWorkout())
    }

    @Test
    fun startWorkoutWritesEverythingInOneTransaction() = runTest {
        val bench = db.exerciseDao().insert(Exercise(name = "Bench")).toInt()
        val routineId = db.workoutRoutineDao().insert(WorkoutRoutine(name = "Upper")).toInt()
        db.routineSlotDao().insertAll(
            listOf(
                RoutineSlot(routineId = routineId, order = 0, setScheme = "3x5", fixedExerciseId = bench),
                RoutineSlot(routineId = routineId, order = 1, setScheme = "3x8", categoryLabel = "Push")
            )
        )
        val startWorkout = StartWorkout(
            OfflineWorkoutRepository(db.workoutDao()),
            OfflineWorkoutRoutineRepository(db.workoutRoutineDao()),
            OfflineRoutineSlotRepository(db.routineSlotDao()),
            OfflineWorkoutExerciseRepository(db.workoutExerciseDao()),
            OfflineWorkoutSetRepository(db.workoutSetDao()),
            runner
        )

        val workoutId = startWorkout(routineId)

        val exercises = db.workoutExerciseDao().getExercisesForWorkout(workoutId).first()
        assertEquals(listOf(bench, null), exercises.map { it.exerciseId })
        assertEquals(3, db.workoutSetDao().findSetsForWorkoutExercise(exercises[0].id).size)
        assertEquals(workoutId, startWorkout(routineId))
    }
}
