package com.example.liftassistant.data

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.liftassistant.data.repos.OfflineExerciseRepository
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
 * Pins down how the DAOs behave. Single-category slots are expected to change in schema v5;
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

    private suspend fun set(
        workoutExerciseId: Int,
        order: Int,
        reps: Int,
        weight: Float,
        completed: Boolean = true
    ) {
        db.workoutSetDao().insert(
            WorkoutSet(
                workoutExerciseId = workoutExerciseId,
                order = order,
                reps = reps,
                weight = weight,
                completedAt = if (completed) Date() else null
            )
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
        db.insertSlots(
            routineId,
            RoutineSlot(routineId = routineId, order = 2, setScheme = "3x5", name = "Push"),
            RoutineSlot(routineId = routineId, order = 0, setScheme = "3x5", fixedExerciseId = bench),
            RoutineSlot(routineId = routineId, order = 1, setScheme = "3x8", name = "Pull")
        )
        val orders = db.slotsOf(routineId).map { it.order }
        assertEquals(listOf(0, 1, 2), orders)
    }

    @Test
    fun syncSlotsKeepsIdsOfSlotsThatStay() = runTest {
        val bench = exercise("Bench")
        val routineId = routine()
        db.insertSlots(
            routineId,
            RoutineSlot(routineId = routineId, order = 0, setScheme = "3x5", fixedExerciseId = bench),
            RoutineSlot(routineId = routineId, order = 1, setScheme = "3x8", name = "Pull")
        )
        val before = db.slotsOf(routineId)

        db.insertSlots(
            routineId,
            before[1].copy(order = 0),
            RoutineSlot(routineId = routineId, order = 1, setScheme = "2x10", name = "Core")
        )

        val after = db.slotsOf(routineId)
        assertEquals(2, after.size)
        assertEquals(before[1].id, after[0].id)
        assertTrue(after.none { it.id == before[0].id })
    }

    @Test
    fun slotTagsAreSavedReplacedAndDroppedForFixedSlots() = runTest {
        val bench = exercise("Bench")
        val routineId = routine()
        val tags = db.categoryDao().getAllCategories().first().associateBy { it.name }
        val push = tags.getValue("Push")
        val chest = tags.getValue("Chest")
        val ids = db.routineSlotDao().syncSlotsForRoutine(
            routineId,
            listOf(
                RoutineSlotWithCategories(RoutineSlot(routineId = routineId, order = 0, setScheme = "3x8", name = "Upper push"), listOf(push, chest)),
                RoutineSlotWithCategories(RoutineSlot(routineId = routineId, order = 1, setScheme = "3x5", fixedExerciseId = bench), listOf(push))
            )
        )
        var saved = db.routineSlotDao().findSlotsWithCategoriesForRoutine(routineId)
        assertEquals(setOf("Push", "Chest"), saved[0].categories.map { it.name }.toSet())
        assertTrue(saved[1].categories.isEmpty())
        assertEquals(listOf(ids[0]), db.routineSlotDao().findSlotIdsWithCategory(push.id))

        db.routineSlotDao().syncSlotsForRoutine(routineId, listOf(saved[0].copy(categories = listOf(chest))))

        saved = db.routineSlotDao().findSlotsWithCategoriesForRoutine(routineId)
        assertEquals(listOf("Chest"), saved.single().categories.map { it.name })
    }

    @Test
    fun defaultTagsAreBuiltIn() = runTest {
        val categories = db.categoryDao().getAllCategories().first()
        assertTrue(categories.all { it.isBuiltIn })
        val id = db.categoryDao().insert(Category(name = "Machine")).toInt()
        assertEquals(false, db.categoryDao().findCategory(id)?.isBuiltIn)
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
    fun workoutExerciseDetailsCarryExerciseAndOrderedSets() = runTest {
        val a = exercise("A")
        val b = exercise("B")
        val workoutId = workout(date = 1_000)
        val second = workoutExercise(workoutId, b, order = 1)
        val first = workoutExercise(workoutId, a, order = 0)
        set(first, order = 1, reps = 5, weight = 100f)
        set(first, order = 0, reps = 8, weight = 90f)
        db.exerciseDao().update(db.exerciseDao().findExerciseWithCategories(b)!!.exercise.copy(archivedAt = Date(), nameKey = null))

        val details = db.workoutExerciseDao().getWorkoutExerciseDetails(workoutId).first()
        assertEquals(listOf(first, second), details.map { it.workoutExercise.id })
        assertEquals("A", details[0].exercise?.exercise?.name)
        assertEquals(listOf(8, 5), details[0].orderedSets.map { it.reps })
        // Archived exercises still show in past workouts.
        assertEquals("B", details[1].exercise?.exercise?.name)
        assertTrue(details[1].sets.isEmpty())
    }

    @Test
    fun progressSetsAreCompletedSetsOfFinishedWorkoutsNewestFirst() = runTest {
        val bench = exercise("Bench")
        val row = exercise("Row")
        val older = workout(date = 1_000)
        val newer = workout(date = 2_000)
        val inProgress = workout(date = 3_000, endTime = null)
        val olderWe = workoutExercise(older, bench, order = 0)
        set(olderWe, order = 1, reps = 10, weight = 135f)
        set(olderWe, order = 0, reps = 12, weight = 125f)
        set(olderWe, order = 2, reps = 5, weight = 145f, completed = false)
        set(olderWe, order = 3, reps = 0, weight = 155f)
        val newerWe = workoutExercise(newer, bench, order = 1)
        set(newerWe, order = 0, reps = 8, weight = 140f)
        set(workoutExercise(newer, row, order = 0), order = 0, reps = 8, weight = 999f)
        set(workoutExercise(inProgress, bench, order = 0), order = 0, reps = 8, weight = 150f)

        val sets = db.progressDao().getExerciseSets(bench).first()
        // Unticked, zero-rep, other-exercise and in-progress sets are all left out.
        assertEquals(
            listOf(Triple(newer, 140f, 8), Triple(older, 125f, 12), Triple(older, 135f, 10)),
            sets.map { Triple(it.workoutId, it.weight, it.reps) }
        )
        assertEquals("Workout", sets.first().workoutName)
        assertEquals(Date(2_000), sets.first().date)
    }

    @Test
    fun workoutTotalsCountCompletedSetsAndAddedWeightVolume() = runTest {
        val bench = exercise("Bench")
        val dip = exercise("Dip")
        val later = workout(date = 5_000, endTime = 5_000 + 3_000_000)
        val earlier = workout(date = 1_000, endTime = 1_000 + 2_000_000)
        val empty = workout(date = 2_000, endTime = 2_000 + 60_000)
        val inProgress = workout(date = 9_000, endTime = null)
        val benchWe = workoutExercise(later, bench, order = 0)
        set(benchWe, order = 0, reps = 10, weight = 100f)
        set(benchWe, order = 1, reps = 8, weight = 110f)
        set(benchWe, order = 2, reps = 8, weight = 120f, completed = false)
        val dipWe = workoutExercise(later, dip, order = 1)
        set(dipWe, order = 0, reps = 12, weight = 0f)
        set(dipWe, order = 1, reps = 6, weight = -20f)
        set(workoutExercise(earlier, bench, order = 0), order = 0, reps = 5, weight = 135f)
        set(workoutExercise(inProgress, bench, order = 0), order = 0, reps = 5, weight = 135f)

        val totals = db.progressDao().getWorkoutTotals().first()
        assertEquals(listOf(earlier, empty, later), totals.map { it.workoutId })
        assertEquals(listOf(1, 0, 4), totals.map { it.completedSets })
        assertEquals(listOf(675.0, 0.0, 1880.0), totals.map { it.volume })
        assertEquals(3_000_000L, totals.last().durationMillis)
    }

    @Test
    fun allCompletedSetsComeOldestWorkoutFirstWithTheirExercise() = runTest {
        val bench = exercise("Bench")
        val later = workout(date = 5_000)
        val earlier = workout(date = 1_000)
        val inProgress = workout(date = 9_000, endTime = null)
        set(workoutExercise(later, bench, order = 0), order = 0, reps = 5, weight = 145f)
        val earlierWe = workoutExercise(earlier, bench, order = 0)
        set(earlierWe, order = 0, reps = 8, weight = 135f)
        set(earlierWe, order = 1, reps = 0, weight = 155f)
        set(earlierWe, order = 2, reps = 6, weight = 165f, completed = false)
        set(workoutExercise(inProgress, bench, order = 0), order = 0, reps = 5, weight = 185f)

        val sets = db.progressDao().getAllCompletedSets().first()
        assertEquals(listOf(earlier to 135f, later to 145f), sets.map { it.workoutId to it.weight })
        assertEquals("Bench", sets.first().exerciseName)
    }

    @Test
    fun setsPerTagCountRecentCompletedSetsAndSkipFavorites() = runTest {
        val tags = db.categoryDao().getAllCategories().first().associateBy { it.name }
        val bench = exercise("Bench")
        val row = exercise("Row")
        db.exerciseDao().insertAllExerciseCategories(
            listOf(
                ExerciseCategory(bench, tags.getValue("Chest").id),
                ExerciseCategory(bench, tags.getValue("Triceps").id),
                ExerciseCategory(bench, tags.getValue("Favorites").id),
                ExerciseCategory(row, tags.getValue("Back").id),
            )
        )
        val recent = workout(date = 10_000)
        val old = workout(date = 1_000)
        val benchWe = workoutExercise(recent, bench, order = 0)
        set(benchWe, order = 0, reps = 8, weight = 135f)
        set(benchWe, order = 1, reps = 8, weight = 135f)
        set(benchWe, order = 2, reps = 8, weight = 135f, completed = false)
        set(workoutExercise(recent, row, order = 1), order = 0, reps = 10, weight = 95f)
        set(workoutExercise(old, row, order = 0), order = 0, reps = 10, weight = 95f)

        val counts = db.progressDao().getSetsPerTag(since = Date(5_000), until = Date(20_000)).first()
        assertEquals(listOf("Chest" to 2, "Triceps" to 2, "Back" to 1), counts.map { it.tag to it.sets })
    }

    @Test
    fun workoutTimingsIgnoreSetsCompletedAtTheEnd() = runTest {
        val bench = exercise("Bench")
        val start = 1_000_000L
        val end = start + 50 * 3_600_000L
        val workoutId = workout(date = start, endTime = end)
        val we = workoutExercise(workoutId, bench, order = 0)
        db.workoutSetDao().insert(WorkoutSet(workoutExerciseId = we, order = 0, reps = 8, weight = 135f, completedAt = Date(start + 600_000)))
        db.workoutSetDao().insert(WorkoutSet(workoutExerciseId = we, order = 1, reps = 8, weight = 135f, completedAt = Date(start + 1_800_000)))
        // Completed by Finish, at the end time.
        db.workoutSetDao().insert(WorkoutSet(workoutExerciseId = we, order = 2, reps = 8, weight = 135f, completedAt = Date(end)))
        val empty = workout(date = end + 1_000, endTime = end + 3_600_000)
        workout(date = end + 9_000_000, endTime = null)

        val timings = db.progressDao().getWorkoutTimings().first()
        assertEquals(listOf(workoutId, empty), timings.map { it.workoutId })
        assertEquals(Date(start + 1_800_000), timings[0].lastSetAt)
        assertNull(timings[1].lastSetAt)
    }

    @Test
    fun lastTimeIsThePreviousFinishedWorkoutWithCompletedSets() = runTest {
        val bench = exercise("Bench")
        val older = workout(date = 1_000)
        val unticked = workout(date = 2_000)
        val current = workout(date = 3_000, endTime = null)
        val olderWe = workoutExercise(older, bench, order = 0)
        set(olderWe, order = 1, reps = 10, weight = 135f)
        set(olderWe, order = 0, reps = 12, weight = 125f)
        set(olderWe, order = 2, reps = 5, weight = 145f, completed = false)
        set(workoutExercise(unticked, bench, order = 0), order = 0, reps = 8, weight = 150f, completed = false)
        set(workoutExercise(current, bench, order = 0), order = 0, reps = 8, weight = 155f)

        val lastTime = db.workoutSetDao().findLastTimeSets(bench, before = Date(3_000), excludeWorkoutId = current)
        assertEquals(listOf(125f to 12, 135f to 10), lastTime.map { it.weight to it.reps })
        // Editing the older workout sees nothing before it.
        assertTrue(db.workoutSetDao().findLastTimeSets(bench, before = Date(1_000), excludeWorkoutId = older).isEmpty())
    }

    @Test
    fun inProgressWorkoutIsTheOneWithoutAnEndTime() = runTest {
        workout(date = 1_000)
        val open = workout(date = 2_000, endTime = null)
        assertEquals(open, db.workoutDao().getInProgressWorkout().first()?.id)
    }

    private suspend fun stats(exerciseId: Int): ExerciseStats? =
        db.exerciseDao().getAllExerciseStats().first().find { it.exerciseId == exerciseId }

    @Test
    fun statsCountOnlyCompletedSetsInFinishedWorkouts() = runTest {
        val bench = exercise("Bench")
        val older = workoutExercise(workout(date = 1_000), bench, order = 0)
        set(older, order = 0, reps = 5, weight = 185f)
        set(older, order = 1, reps = 0, weight = 225f) // no reps: not counted
        set(older, order = 2, reps = 5, weight = 205f, completed = false) // not completed
        val newer = workoutExercise(workout(date = 2_000), bench, order = 0)
        set(newer, order = 0, reps = 5, weight = 135f)
        set(newer, order = 1, reps = 5, weight = 155f)
        val open = workoutExercise(workout(date = 3_000, endTime = null), bench, order = 0)
        set(open, order = 0, reps = 5, weight = 315f) // workout not finished

        assertEquals(ExerciseStats(bench, prWeight = 185f, latestWeight = 155f), stats(bench))
    }

    @Test
    fun latestWeightSkipsWorkoutsWithNothingCompleted() = runTest {
        val bench = exercise("Bench")
        val older = workoutExercise(workout(date = 1_000), bench, order = 0)
        set(older, order = 0, reps = 5, weight = 185f)
        val newer = workoutExercise(workout(date = 2_000), bench, order = 0)
        set(newer, order = 0, reps = 5, weight = 135f, completed = false)

        assertEquals(185f, stats(bench)?.latestWeight)
    }

    @Test
    fun statOverridesHoldUntilBeatenOrSuperseded() = runTest {
        val bench = exercise("Bench")
        // A typo made the computed PR 1600; latest 155.
        set(workoutExercise(workout(date = 1_000, endTime = 2_000), bench, order = 0), order = 0, reps = 5, weight = 1600f)
        set(workoutExercise(workout(date = 3_000, endTime = 4_000), bench, order = 0), order = 0, reps = 5, weight = 155f)
        val stored = db.exerciseDao().findExerciseWithCategories(bench)!!.exercise
        db.exerciseDao().update(
            stored.copy(prOverride = 185f, prOverrideAt = Date(5_000), latestOverride = 160f, latestOverrideAt = Date(5_000))
        )
        assertEquals(ExerciseStats(bench, prWeight = 185f, latestWeight = 160f), stats(bench))

        // A lighter set later: PR override stands, latest moves on.
        set(workoutExercise(workout(date = 6_000, endTime = 7_000), bench, order = 0), order = 0, reps = 5, weight = 165f)
        assertEquals(ExerciseStats(bench, prWeight = 185f, latestWeight = 165f), stats(bench))

        // A heavier set later beats the override.
        set(workoutExercise(workout(date = 8_000, endTime = 9_000), bench, order = 0), order = 0, reps = 3, weight = 190f)
        assertEquals(ExerciseStats(bench, prWeight = 190f, latestWeight = 190f), stats(bench))
    }

    @Test
    fun latestIsCappedAtALoweredPr() = runTest {
        val bench = exercise("Bench")
        set(workoutExercise(workout(date = 1_000, endTime = 2_000), bench, order = 0), order = 0, reps = 5, weight = 1600f)
        val stored = db.exerciseDao().findExerciseWithCategories(bench)!!.exercise
        db.exerciseDao().update(stored.copy(prOverride = 185f, prOverrideAt = Date(5_000)))
        assertEquals(ExerciseStats(bench, prWeight = 185f, latestWeight = 185f), stats(bench))
    }

    @Test
    fun overridesGiveStatsWithoutHistory() = runTest {
        val squat = exercise("Squat")
        val stored = db.exerciseDao().findExerciseWithCategories(squat)!!.exercise
        db.exerciseDao().update(stored.copy(prOverride = 315f, prOverrideAt = Date(1_000)))
        assertEquals(ExerciseStats(squat, prWeight = 315f, latestWeight = 315f), stats(squat))
    }

    /** Regression: deleting the workout a summary screen was showing crashed the app. */
    @Test
    fun observingADeletedWorkoutOrRoutineEmitsNull() = runTest {
        val workoutId = workout(date = 1_000)
        val routineId = routine()
        db.workoutDao().delete(db.workoutDao().getWorkout(workoutId).first()!!)
        db.workoutRoutineDao().delete(db.workoutRoutineDao().getWorkoutRoutine(routineId).first()!!)
        assertNull(db.workoutDao().getWorkout(workoutId).first())
        assertNull(db.workoutRoutineDao().getWorkoutRoutine(routineId).first())
    }

    @Test
    fun noStatsWithoutHistory() = runTest {
        assertNull(stats(exercise("Squat")))
    }

    @Test
    fun activeExerciseNamesAreUniqueIgnoringCaseAndSpaces() = runTest {
        val repo = OfflineExerciseRepository(db.exerciseDao())
        val id = repo.insertExercise(Exercise(name = " Bench Press ")).toInt()
        assertEquals("Bench Press", repo.findExerciseWithCategories(id)?.exercise?.name)
        assertEquals(id, repo.findActiveExerciseByName("bench press")?.id)
        try {
            repo.insertExercise(Exercise(name = "BENCH PRESS"))
            fail("Expected the unique name index to refuse a second Bench Press")
        } catch (expected: SQLiteConstraintException) {
        }
    }

    @Test
    fun archivingAnExerciseFreesItsName() = runTest {
        val repo = OfflineExerciseRepository(db.exerciseDao())
        val id = repo.insertExercise(Exercise(name = "Bench")).toInt()
        val stored = repo.findExerciseWithCategories(id)!!.exercise
        repo.updateExercise(stored.copy(archivedAt = Date()))

        assertNull(repo.findActiveExerciseByName("Bench"))
        repo.insertExercise(Exercise(name = "Bench"))
        assertEquals(listOf("Bench"), db.exerciseDao().getAllExercisesWithCategories().first().map { it.exercise.name })
    }

    @Test
    fun deletingAWorkoutCascadesToItsExercisesAndSets() = runTest {
        val bench = exercise("Bench")
        val workoutId = workout(date = 1_000)
        val weId = workoutExercise(workoutId, bench, order = 0)
        set(weId, order = 0, reps = 5, weight = 135f)

        db.workoutDao().delete(db.workoutDao().getWorkout(workoutId).first()!!)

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
    fun deletingARoutineDetachesItsWorkouts() = runTest {
        val routineId = routine()
        val workoutId = db.workoutDao().insert(
            Workout(name = "Upper", routineUsedId = routineId, endTime = Date())
        ).toInt()

        db.workoutRoutineDao().delete(db.workoutRoutineDao().getWorkoutRoutine(routineId).first()!!)

        assertNull(db.workoutDao().getWorkout(workoutId).first()!!.routineUsedId)
    }
}
