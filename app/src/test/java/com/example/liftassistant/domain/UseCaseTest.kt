package com.example.liftassistant.domain

import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.RoutineSlotWithCategories
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutRoutine
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.domain.exercise.DeleteCategory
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

    private suspend fun tag(name: String, builtIn: Boolean = false): Category {
        val id = store.categories.insertCategory(Category(name = name, isBuiltIn = builtIn)).toInt()
        return store.tables.categories.getValue(id)
    }

    private fun flexible(routineId: Int, order: Int, scheme: String, name: String, vararg tags: Category) =
        RoutineSlotWithCategories(
            RoutineSlot(routineId = routineId, order = order, setScheme = scheme, name = name),
            tags.toList()
        )

    private fun fixed(routineId: Int, order: Int, scheme: String, exerciseId: Int, id: Int = 0) =
        RoutineSlotWithCategories(
            RoutineSlot(id = id, routineId = routineId, order = order, setScheme = scheme, fixedExerciseId = exerciseId)
        )

    /** Upper: Bench (fixed, "2x5, 1x5+") then "Upper push" (flexible, tag Push, "3x8-12"). */
    private suspend fun upperRoutine(): Pair<Int, Int> {
        val bench = store.exercises.insertExercise(Exercise(name = "Bench")).toInt()
        val push = tag("Push", builtIn = true)
        val routineId = store.routines.insertWorkoutRoutine(WorkoutRoutine(name = "Upper")).toInt()
        store.slots.syncSlotsForRoutine(
            routineId,
            listOf(
                fixed(routineId, 0, "2x5, 1x5+", bench),
                flexible(routineId, 1, "3x8-12", "Upper push", push)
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

    @Test
    fun undoingADeletePutsTheSetBackInPlace() = runTest {
        val sets = (0..3).map { order ->
            val id = store.sets.insertWorkoutSet(
                WorkoutSet(workoutExerciseId = 5, order = order, reps = 5, weight = 100f + order)
            ).toInt()
            store.tables.sets.getValue(id)
        }
        val deleteSet = DeleteSet(store.sets, tx)
        deleteSet(sets[1])

        val restored = deleteSet.undo(sets[1], index = 1)

        assertEquals(sets.map { it.id }, restored.map { it.id })
        assertEquals(listOf(0, 1, 2, 3), restored.map { it.order })
        assertEquals(
            listOf(100f, 101f, 102f, 103f),
            store.tables.sets.values.sortedBy { it.order }.map { it.weight }
        )
        assertEquals(sets[1].id, store.tables.sets.values.single { it.order == 1 }.id)
    }

    @Test
    fun undoAfterOtherDeletesClampsToTheEnd() = runTest {
        val sets = (0..1).map { order ->
            val id = store.sets.insertWorkoutSet(
                WorkoutSet(workoutExerciseId = 5, order = order, reps = 5, weight = 100f + order)
            ).toInt()
            store.tables.sets.getValue(id)
        }
        val deleteSet = DeleteSet(store.sets, tx)
        deleteSet(sets[1])
        deleteSet(sets[0])

        val restored = deleteSet.undo(sets[1], index = 1)

        assertEquals(listOf(sets[1].id), restored.map { it.id })
        assertEquals(0, store.tables.sets.getValue(sets[1].id).order)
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

    private fun saveRoutine() = SaveRoutine(
        store.routines, store.slots, store.workouts, store.workoutExercises, store.sets, store.exercises, tx
    )

    @Test
    fun savingANewRoutineInsertsItAndItsSlotsWithTags() = runTest {
        val legs = tag("Legs")
        val id = saveRoutine()(
            routineId = null,
            name = " Legs ",
            slots = listOf(flexible(0, 0, "5x5", "Squat pattern", legs))
        )
        assertEquals("Legs", store.tables.routines.getValue(id).name)
        val saved = store.slots.findSlotsWithCategoriesForRoutine(id)
        assertEquals(listOf(id), saved.map { it.slot.routineId })
        assertEquals(listOf(listOf("Legs")), saved.map { s -> s.categories.map { it.name } })
    }

    @Test
    fun savingAnExistingRoutineKeepsIdsOfSlotsThatStay() = runTest {
        val (routineId, _) = upperRoutine()
        val pull = tag("Pull")
        val before = store.slots.findSlotsWithCategoriesForRoutine(routineId)

        saveRoutine()(
            routineId = routineId,
            name = "Upper A",
            slots = listOf(
                before[1].copy(slot = before[1].slot.copy(order = 0), categories = before[1].categories + pull),
                flexible(routineId, 1, "3x10", "Rows", pull)
            )
        )

        val after = store.slots.findSlotsWithCategoriesForRoutine(routineId)
        assertEquals("Upper A", store.tables.routines.getValue(routineId).name)
        assertEquals(before[1].slot.id, after[0].slot.id)
        assertEquals(setOf("Push", "Pull"), after[0].categories.map { it.name }.toSet())
        assertEquals(2, after.size)
        assertTrue(after.none { it.slot.id == before[0].slot.id })
    }

    @Test
    fun aFailedRoutineSaveChangesNothing() = runTest {
        val (routineId, _) = upperRoutine()
        val before = store.tables
        store.failOnWrite = "insertRoutineSlot"

        assertThrows<IllegalStateException> {
            saveRoutine()(
                routineId = routineId,
                name = "Renamed",
                slots = listOf(flexible(routineId, 0, "1x1", "Core"))
            )
        }

        assertEquals(before, store.tables)
    }

    @Test
    fun editingARoutineUpdatesTheWorkoutInProgress() = runTest {
        val (routineId, bench) = upperRoutine()
        val row = store.exercises.insertExercise(Exercise(name = "Row")).toInt()
        val workoutId = startWorkout()(routineId)
        val slots = store.slots.findSlotsWithCategoriesForRoutine(routineId)
        val benchWe = store.tables.workoutExercises.values.first { it.exerciseId == bench }
        val benchSets = store.sets.findSetsForWorkoutExercise(benchWe.id)
        store.sets.updateWorkoutSet(benchSets[0].copy(reps = 5, weight = 185f)) // logged

        saveRoutine()(
            routineId = routineId,
            name = "Upper",
            slots = listOf(
                // Bench: scheme 3x5 -> 2x8. Logged set 1 keeps its values; set 3 (empty) goes.
                slots[0].copy(slot = slots[0].slot.copy(setScheme = "2x8")),
                // "Upper push" removed (it was unresolved, so it leaves the workout).
                fixed(routineId, 1, "3x10", row)
            )
        )

        val exercises = store.workoutExercises.findExercisesForWorkout(workoutId)
        assertEquals(listOf(bench, row), exercises.map { it.exerciseId })
        val newBenchSets = store.sets.findSetsForWorkoutExercise(benchWe.id)
        assertEquals(listOf(5, 0), newBenchSets.map { it.reps })
        assertEquals(185f, newBenchSets[0].weight)
        assertEquals(listOf(8, 8), newBenchSets.map { it.targetReps })
        assertEquals(listOf(false, false), newBenchSets.map { it.isAmrap })
        val rowSets = store.sets.findSetsForWorkoutExercise(exercises[1].id)
        assertEquals(listOf(10, 10, 10), rowSets.map { it.targetReps })
    }

    @Test
    fun removingASlotWithLoggedSetsKeepsItsExercise() = runTest {
        val (routineId, bench) = upperRoutine()
        val workoutId = startWorkout()(routineId)
        val slots = store.slots.findSlotsWithCategoriesForRoutine(routineId)
        val benchWe = store.tables.workoutExercises.values.first { it.exerciseId == bench }
        val set = store.sets.findSetsForWorkoutExercise(benchWe.id).first()
        store.sets.updateWorkoutSet(set.copy(reps = 5, weight = 135f))

        saveRoutine()(routineId = routineId, name = "Upper", slots = listOf(slots[1]))

        val kept = store.workoutExercises.findExercisesForWorkout(workoutId).first { it.exerciseId == bench }
        assertNull(kept.routineSlotId)
        assertEquals(3, store.sets.findSetsForWorkoutExercise(kept.id).size)
    }

    @Test
    fun editingARoutineLeavesFinishedWorkoutsAlone() = runTest {
        val (routineId, _) = upperRoutine()
        val workoutId = startWorkout()(routineId)
        store.workouts.setEndTime(workoutId, Date(1_000))
        val before = store.tables.workoutExercises to store.tables.sets
        val slots = store.slots.findSlotsWithCategoriesForRoutine(routineId)

        saveRoutine()(
            routineId = routineId,
            name = "Upper",
            slots = listOf(slots[0].copy(slot = slots[0].slot.copy(setScheme = "5x5")))
        )

        assertEquals(before.second, store.tables.sets)
        assertEquals(before.first.keys, store.tables.workoutExercises.keys)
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
    private fun deleteExercise() = DeleteExercise(store.exercises, store.slots, tx, now = { deletedAt })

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

    @Test
    fun deletingAFixedSlotsExerciseMakesTheSlotFlexibleWithItsTags() = runTest {
        val pull = tag("Pull", builtIn = true)
        val id = saveNew("Row", listOf(pull.id))
        val routineId = store.routines.insertWorkoutRoutine(WorkoutRoutine(name = "R")).toInt()
        store.slots.syncSlotsForRoutine(routineId, listOf(fixed(routineId, 0, "3x8", id)))

        deleteExercise()(store.tables.exercises.getValue(id))

        val slot = store.slots.findSlotsWithCategoriesForRoutine(routineId).single()
        assertNull(slot.slot.fixedExerciseId)
        assertEquals("Row", slot.slot.name)
        assertEquals(listOf("Pull"), slot.categories.map { it.name })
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
    fun endingWithoutCompletingFilledInSetsKeepsOnlyTickedOnes() = runTest {
        val (routineId, _) = upperRoutine()
        val workoutId = startWorkout()(routineId)
        val benchWe = store.tables.workoutExercises.values.first { it.exerciseId != null }
        val benchSets = store.tables.sets.values.filter { it.workoutExerciseId == benchWe.id }.sortedBy { it.order }
        val ticked = Date(50_000)
        store.sets.updateWorkoutSet(benchSets[0].copy(reps = 5, weight = 185f, completedAt = ticked))
        store.sets.updateWorkoutSet(benchSets[1].copy(reps = 5, weight = 185f))

        endWorkout()(workoutId, completeFilledIn = false)

        val completed = store.tables.sets.values.filter { it.isCompleted }
        assertEquals(listOf(benchSets[0].id to ticked), completed.map { it.id to it.completedAt })
    }

    @Test
    fun aWorkoutLeftRunningCanEndAtAnEarlierTime() = runTest {
        val workoutId = store.workouts.insertWorkout(Workout(name = "Forgot", date = Date(1_000))).toInt()

        endWorkout()(workoutId, endAt = Date(5_000))

        assertEquals(Date(5_000), store.tables.workouts.getValue(workoutId).endTime)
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

    // RenameCategory / DeleteCategory

    @Test
    fun renamingATagKeepsItsSlotLinks() = runTest {
        val machine = tag("Machine")
        val routineId = store.routines.insertWorkoutRoutine(WorkoutRoutine(name = "R")).toInt()
        store.slots.syncSlotsForRoutine(routineId, listOf(flexible(routineId, 0, "3x10", "Any machine", machine)))

        val renamed = RenameCategory(store.categories, tx)(machine, " Machines ")

        assertEquals("Machines", renamed?.name)
        assertEquals(listOf("Machines"), store.slots.findSlotsWithCategoriesForRoutine(routineId).single().categories.map { it.name })
    }

    @Test
    fun builtInTagsAndBlankNamesCantBeRenamed() = runTest {
        val push = tag("Push", builtIn = true)
        val machine = tag("Machine")
        assertNull(RenameCategory(store.categories, tx)(push, "Pressing"))
        assertNull(RenameCategory(store.categories, tx)(machine, "  "))
        assertEquals(listOf("Machine", "Push"), store.tables.categories.values.map { it.name }.sorted())
    }

    private fun deleteCategory() = DeleteCategory(store.categories, store.slots, tx)

    @Test
    fun builtInTagsCantBeDeleted() = runTest {
        val push = tag("Push", builtIn = true)
        assertEquals(DeleteCategory.Result.BuiltIn, deleteCategory()(push))
        assertTrue(push.id in store.tables.categories)
    }

    @Test
    fun deletingATagUsedBySlotsNeedsAReplacement() = runTest {
        val machine = tag("Machine")
        val cable = tag("Cable")
        val routineId = store.routines.insertWorkoutRoutine(WorkoutRoutine(name = "R")).toInt()
        store.slots.syncSlotsForRoutine(routineId, listOf(flexible(routineId, 0, "3x10", "Accessory", machine)))

        assertEquals(DeleteCategory.Result.NeedsReplacement(1), deleteCategory()(machine))
        assertTrue(machine.id in store.tables.categories)

        assertEquals(DeleteCategory.Result.Deleted, deleteCategory()(machine, replacementId = cable.id))
        assertTrue(machine.id !in store.tables.categories)
        assertEquals(listOf("Cable"), store.slots.findSlotsWithCategoriesForRoutine(routineId).single().categories.map { it.name })
    }

    @Test
    fun anUnusedCustomTagIsDeleted() = runTest {
        val machine = tag("Machine")
        assertEquals(DeleteCategory.Result.Deleted, deleteCategory()(machine))
        assertTrue(store.tables.categories.isEmpty())
    }
}
