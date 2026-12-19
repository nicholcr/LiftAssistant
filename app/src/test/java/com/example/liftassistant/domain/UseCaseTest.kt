package com.example.liftassistant.domain

import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutRoutine
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.domain.exercise.DeleteExercise
import com.example.liftassistant.domain.exercise.RenameCategory
import com.example.liftassistant.domain.exercise.SaveExercise
import com.example.liftassistant.domain.routine.SaveRoutine
import com.example.liftassistant.domain.workout.DeleteSet
import com.example.liftassistant.domain.workout.EndWorkout
import com.example.liftassistant.domain.workout.QuickAddExercise
import com.example.liftassistant.domain.workout.ReorderWorkoutExercises
import com.example.liftassistant.domain.workout.ResolveFlexibleSlot
import com.example.liftassistant.domain.workout.StartWorkout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Calendar
import java.util.Date

class UseCaseTest {
    private val store = FakeStore()
    private val tx = store.transactionRunner

    private val morning: Date = Calendar.getInstance().apply { set(2026, 11, 19, 7, 30) }.time

    private fun startWorkout() = StartWorkout(
        store.workouts, store.routines, store.slots, store.workoutExercises, store.sets, tx,
        now = { morning }
    )

    private suspend fun upperRoutine(): Pair<Int, Int> {
        val bench = store.exercises.insertExercise(Exercise(name = "Bench")).toInt()
        val routineId = store.routines.insertWorkoutRoutine(WorkoutRoutine(name = "Upper")).toInt()
        store.slots.insertAllRoutineSlots(
            listOf(
                RoutineSlot(routineId = routineId, order = 0, setScheme = "2x5, 1x5+", fixedExerciseId = bench),
                RoutineSlot(routineId = routineId, order = 1, setScheme = "3x8-12", categoryLabel = "Push")
            )
        )
        return routineId to bench
    }

    private inline fun <reified T : Throwable> assertThrows(block: () -> Unit) {
        try {
            block()
            fail("Expected ${T::class.simpleName}")
        } catch (e: Throwable) {
            if (e !is T) throw e
        }
    }

    // StartWorkout

    @Test
    fun startFreeformWorkoutIsNamedByTimeOfDay() = runTest {
        val id = startWorkout()(routineId = null)
        val workout = store.tables.workouts.getValue(id)
        assertEquals("Morning Workout", workout.name)
        assertNull(workout.routineUsedId)
        assertTrue(store.tables.workoutExercises.isEmpty())
    }

    @Test
    fun startFromRoutineCreatesExercisesPlaceholdersAndPlannedSets() = runTest {
        val (routineId, bench) = upperRoutine()

        val id = startWorkout()(routineId)

        val workout = store.tables.workouts.getValue(id)
        assertEquals("Upper", workout.name)
        assertEquals(routineId, workout.routineUsedId)
        val exercises = store.tables.workoutExercises.values.sortedBy { it.order }
        assertEquals(listOf(bench, null), exercises.map { it.exerciseId })
        val sets = store.tables.sets.values.sortedBy { it.order }
        assertEquals(listOf(0, 0, 0), sets.map { it.reps })
        assertEquals(listOf(5, 5, 5), sets.map { it.targetReps })
        assertEquals(listOf(false, false, true), sets.map { it.isAmrap })
        assertTrue(sets.all { it.workoutExerciseId == exercises[0].id })
        assertEquals(1, tx.runs)
    }

    @Test
    fun startReturnsTheWorkoutAlreadyInProgress() = runTest {
        val existing = store.workouts.insertWorkout(Workout(name = "Open")).toInt()
        val (routineId, _) = upperRoutine()

        assertEquals(existing, startWorkout()(routineId))
        assertEquals(1, store.tables.workouts.size)
    }

    @Test
    fun startRollsBackWhenAWriteFails() = runTest {
        val (routineId, _) = upperRoutine()
        val before = store.tables
        store.failOnWrite = "insertWorkoutSet"

        assertThrows<IllegalStateException> { startWorkout()(routineId) }

        assertEquals(before, store.tables)
    }

    // ResolveFlexibleSlot

    @Test
    fun resolvingASlotSetsTheExerciseAndItsPlannedSets() = runTest {
        val press = store.exercises.insertExercise(Exercise(name = "Press")).toInt()
        val placeholder = store.workoutExercises.insertWorkoutExercise(
            WorkoutExercise(workoutId = 1, exerciseId = null, order = 1)
        ).toInt()

        val sets = ResolveFlexibleSlot(store.workoutExercises, store.sets, tx)(placeholder, press, "3x8-12")

        assertEquals(press, store.tables.workoutExercises.getValue(placeholder).exerciseId)
        assertEquals(listOf(0, 1, 2), sets.map { it.order })
        assertEquals(listOf(8, 8, 8), sets.map { it.targetReps })
        assertEquals(listOf(12, 12, 12), sets.map { it.targetRepsMax })
    }

    // QuickAddExercise

    @Test
    fun quickAddCreatesTheExerciseAndAddsItToTheWorkout() = runTest {
        val result = QuickAddExercise(store.exercises, store.workoutExercises, tx)(
            workoutId = 7, name = "  Dips ", order = 3
        )
        assertEquals("Dips", result.exercise.exercise.name)
        val stored = store.tables.workoutExercises.getValue(result.workoutExercise.id)
        assertEquals(7, stored.workoutId)
        assertEquals(result.exercise.exercise.id, stored.exerciseId)
        assertEquals(3, stored.order)
    }

    @Test
    fun quickAddReusesAnExerciseWithTheSameName() = runTest {
        val dips = store.exercises.insertExercise(Exercise(name = "Dips")).toInt()

        val result = QuickAddExercise(store.exercises, store.workoutExercises, tx)(
            workoutId = 7, name = "dips ", order = 0
        )

        assertEquals(dips, result.exercise.exercise.id)
        assertEquals(1, store.tables.exercises.size)
    }

    @Test
    fun quickAddLeavesNoExerciseBehindWhenAddingFails() = runTest {
        store.failOnWrite = "insertWorkoutExercise"
        assertThrows<IllegalStateException> {
            QuickAddExercise(store.exercises, store.workoutExercises, tx)(workoutId = 7, name = "Dips", order = 0)
        }
        assertTrue(store.tables.exercises.isEmpty())
    }

    // DeleteSet

    @Test
    fun deletingASetRenumbersTheRest() = runTest {
        val sets = (0..3).map { order ->
            val id = store.sets.insertWorkoutSet(
                WorkoutSet(workoutExerciseId = 5, order = order, reps = 5, weight = 100f + order)
            ).toInt()
            store.tables.sets.getValue(id)
        }

        val remaining = DeleteSet(store.sets, tx)(sets[1])

        assertEquals(listOf(100f, 102f, 103f), remaining.map { it.weight })
        assertEquals(listOf(0, 1, 2), remaining.map { it.order })
        assertEquals(listOf(0, 1, 2), store.tables.sets.values.sortedBy { it.order }.map { it.order })
    }

    // ReorderWorkoutExercises

    @Test
    fun reorderSavesEveryNewOrder() = runTest {
        val a = store.workoutExercises.insertWorkoutExercise(WorkoutExercise(workoutId = 1, exerciseId = 1, order = 0)).toInt()
        val b = store.workoutExercises.insertWorkoutExercise(WorkoutExercise(workoutId = 1, exerciseId = 2, order = 1)).toInt()

        ReorderWorkoutExercises(store.workoutExercises, tx)(
            listOf(
                store.tables.workoutExercises.getValue(b).copy(order = 0),
                store.tables.workoutExercises.getValue(a).copy(order = 1)
            )
        )

        assertEquals(1, store.tables.workoutExercises.getValue(a).order)
        assertEquals(0, store.tables.workoutExercises.getValue(b).order)
    }

    // SaveRoutine

    @Test
    fun savingANewRoutineInsertsItAndItsSlots() = runTest {
        val id = SaveRoutine(store.routines, store.slots, tx)(
            routineId = null,
            name = " Legs ",
            slots = listOf(RoutineSlot(routineId = 0, order = 0, setScheme = "5x5", categoryLabel = "Legs"))
        )
        assertEquals("Legs", store.tables.routines.getValue(id).name)
        assertEquals(listOf(id), store.tables.slots.values.map { it.routineId })
    }

    @Test
    fun savingAnExistingRoutineKeepsIdsOfSlotsThatStay() = runTest {
        val (routineId, _) = upperRoutine()
        val before = store.slots.findSlotsForRoutine(routineId)

        SaveRoutine(store.routines, store.slots, tx)(
            routineId = routineId,
            name = "Upper A",
            slots = listOf(
                before[1].copy(order = 0),
                RoutineSlot(routineId = routineId, order = 1, setScheme = "3x10", categoryLabel = "Pull")
            )
        )

        val after = store.slots.findSlotsForRoutine(routineId)
        assertEquals("Upper A", store.tables.routines.getValue(routineId).name)
        assertEquals(before[1].id, after[0].id)
        assertEquals(2, after.size)
        assertTrue(after.none { it.id == before[0].id })
    }

    @Test
    fun aFailedRoutineSaveChangesNothing() = runTest {
        val (routineId, _) = upperRoutine()
        val before = store.tables
        store.failOnWrite = "insertRoutineSlot"

        assertThrows<IllegalStateException> {
            SaveRoutine(store.routines, store.slots, tx)(
                routineId = routineId,
                name = "Renamed",
                slots = listOf(RoutineSlot(routineId = routineId, order = 0, setScheme = "1x1", categoryLabel = "Core"))
            )
        }

        assertEquals(before, store.tables)
    }

    // SaveExercise

    private suspend fun saveExercise(exercise: Exercise, categoryIds: List<Int> = emptyList()) =
        SaveExercise(store.exercises, tx)(exercise, categoryIds)

    private suspend fun saveNew(name: String, categoryIds: List<Int> = emptyList()): Int =
        (saveExercise(Exercise(name = name), categoryIds) as SaveExercise.Result.Saved).id

    @Test
    fun savingANewExerciseLinksItsCategories() = runTest {
        val id = saveNew("Row", listOf(3, 4, 3))
        assertEquals(setOf(3, 4), store.tables.exerciseCategories.filter { it.exerciseId == id }.map { it.categoryId }.toSet())
    }

    @Test
    fun savingAnExistingExerciseReplacesItsCategories() = runTest {
        val id = saveNew("Row", listOf(3, 4))

        saveExercise(Exercise(id = id, name = "Barbell Row"), listOf(5))

        assertEquals("Barbell Row", store.tables.exercises.getValue(id).name)
        assertEquals(listOf(5), store.tables.exerciseCategories.map { it.categoryId })
    }

    @Test
    fun aNameAnotherExerciseHasIsRefused() = runTest {
        saveNew("Bench Press")

        val result = saveExercise(Exercise(name = " bench press "))

        assertEquals(SaveExercise.Result.NameTaken("Bench Press"), result)
        assertEquals(1, store.tables.exercises.size)
    }

    @Test
    fun anExerciseCanKeepItsOwnNameWithDifferentCase() = runTest {
        val id = saveNew("Bench Press")

        val result = saveExercise(Exercise(id = id, name = "Bench press"))

        assertEquals(SaveExercise.Result.Saved(id), result)
        assertEquals("Bench press", store.tables.exercises.getValue(id).name)
    }

    @Test
    fun aBlankExerciseNameIsRefused() = runTest {
        assertEquals(SaveExercise.Result.BlankName, saveExercise(Exercise(name = "  ")))
    }

    // DeleteExercise

    private val deletedAt = Date(42_000)
    private fun deleteExercise() = DeleteExercise(store.exercises, tx, now = { deletedAt })

    @Test
    fun deletingAnUnusedExerciseRemovesIt() = runTest {
        val id = saveNew("Row")

        val outcome = deleteExercise()(store.tables.exercises.getValue(id))

        assertEquals(DeleteExercise.Outcome.DELETED, outcome)
        assertTrue(store.tables.exercises.isEmpty())
    }

    @Test
    fun deletingAnExerciseWithHistoryArchivesItAndFreesItsName() = runTest {
        val id = saveNew("Row")
        store.workoutExercises.insertWorkoutExercise(WorkoutExercise(workoutId = 1, exerciseId = id, order = 0))

        val outcome = deleteExercise()(store.tables.exercises.getValue(id))

        assertEquals(DeleteExercise.Outcome.ARCHIVED, outcome)
        val archived = store.tables.exercises.getValue(id)
        assertEquals(deletedAt, archived.archivedAt)
        assertNull(archived.nameKey)
        assertTrue(store.exercises.getAllExercisesWithCategoriesStream().first().isEmpty())
        assertTrue(saveExercise(Exercise(name = "Row")) is SaveExercise.Result.Saved)
    }

    // EndWorkout

    private val endedAt = Date(99_000)
    private fun endWorkout() = EndWorkout(
        store.workouts, store.workoutExercises, store.sets, store.exercises, store.slots, tx,
        now = { endedAt }
    )

    @Test
    fun endingAWorkoutMarksFilledInSetsAndSnapshotsSchemes() = runTest {
        val (routineId, _) = upperRoutine()
        val pullUp = store.exercises.insertExercise(Exercise(name = "Pull-up", isBodyweight = true)).toInt()
        val workoutId = startWorkout()(routineId)
        val benchWe = store.tables.workoutExercises.values.first { it.exerciseId != null }
        val pullUpWe = store.workoutExercises.insertWorkoutExercise(
            WorkoutExercise(workoutId = workoutId, exerciseId = pullUp, order = 2)
        ).toInt()
        val benchSets = store.tables.sets.values.filter { it.workoutExerciseId == benchWe.id }.sortedBy { it.order }
        store.sets.updateWorkoutSet(benchSets[0].copy(reps = 5, weight = 185f))
        store.sets.updateWorkoutSet(benchSets[1].copy(reps = 5)) // no weight: not filled in
        store.sets.insertWorkoutSet(WorkoutSet(workoutExerciseId = pullUpWe, order = 0, reps = 8, weight = 0f))

        endWorkout()(workoutId)

        assertEquals(endedAt, store.tables.workouts.getValue(workoutId).endTime)
        val completed = store.tables.sets.values.filter { it.isCompleted }
        assertEquals(setOf(benchSets[0].id, completed.first { it.workoutExerciseId == pullUpWe }.id), completed.map { it.id }.toSet())
        assertTrue(completed.all { it.completedAt == endedAt })
        val schemes = store.tables.workoutExercises.values.sortedBy { it.order }.map { it.setScheme }
        assertEquals(listOf("2x5, 1x5+", "3x8-12", null), schemes)
    }

    @Test
    fun endingAFinishedWorkoutChangesNothing() = runTest {
        val workoutId = store.workouts.insertWorkout(Workout(name = "Done", endTime = Date(1_000))).toInt()
        val before = store.tables

        endWorkout()(workoutId)

        assertEquals(before, store.tables)
    }

    @Test
    fun endWorkoutRollsBackWhenAWriteFails() = runTest {
        val (routineId, _) = upperRoutine()
        val workoutId = startWorkout()(routineId)
        val before = store.tables
        store.failOnWrite = "setEndTime"

        assertThrows<IllegalStateException> { endWorkout()(workoutId) }

        assertEquals(before, store.tables)
    }

    // RenameCategory

    @Test
    fun renamingACategoryUpdatesSlotsThatUseItsName() = runTest {
        val push = Category(id = store.categories.insertCategory(Category(name = "Push")).toInt(), name = "Push")
        upperRoutine()

        val renamed = RenameCategory(store.categories, store.slots, tx)(push, " Pressing ")

        assertEquals("Pressing", renamed?.name)
        assertEquals("Pressing", store.tables.categories.getValue(push.id).name)
        assertEquals(listOf("Pressing"), store.tables.slots.values.mapNotNull { it.categoryLabel })
    }

    @Test
    fun aBlankCategoryNameIsIgnored() = runTest {
        val push = Category(id = store.categories.insertCategory(Category(name = "Push")).toInt(), name = "Push")
        assertNull(RenameCategory(store.categories, store.slots, tx)(push, "  "))
        assertEquals("Push", store.tables.categories.getValue(push.id).name)
    }
}
