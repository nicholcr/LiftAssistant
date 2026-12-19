package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.domain.FakeStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ExerciseCardRulesTest {
    private fun set(weight: Float, reps: Int, target: RepTarget? = null, completed: Boolean = true) = WorkoutSet(
        workoutExerciseId = 1, order = 0, reps = reps, weight = weight,
        completedAt = if (completed) Date(1) else null,
        targetReps = target?.min, targetRepsMax = target?.max
    )

    private val range = RepTarget(8, 12)
    private fun targets(n: Int) = List(n) { range }

    @Test
    fun increaseWhenEverySetAtTheHeaviestWeightHitTheTop() {
        // Spec example: 135×12, 145×12, 155×12 → reference 155, Increase.
        val lastTime = listOf(set(135f, 12), set(145f, 12), set(155f, 12))
        assertEquals(Recommendation(Direction.INCREASE, 155f, listOf(12)), ExerciseCardRules.recommend(lastTime, targets(3)))
    }

    @Test
    fun decreaseWhenASetAtTheReferenceFellShort() {
        // Spec example: 155×12, 155×10, 155×7 → a set below 8 → Decrease.
        val lastTime = listOf(set(155f, 12), set(155f, 10), set(155f, 7))
        assertEquals(Direction.DECREASE, ExerciseCardRules.recommend(lastTime, targets(3))?.direction)
    }

    @Test
    fun stayWhenEverySetHitAtLeastTheBottom() {
        val lastTime = listOf(set(155f, 12), set(155f, 9), set(135f, 3))
        val recommendation = ExerciseCardRules.recommend(lastTime, targets(3))
        assertEquals(Direction.STAY, recommendation?.direction)
        assertEquals(listOf(12, 9), recommendation?.reps)
    }

    @Test
    fun singleRepCountIsARangeOfOne() {
        val lastTime = listOf(set(225f, 5), set(225f, 5))
        assertEquals(Direction.INCREASE, ExerciseCardRules.recommend(lastTime, List(2) { RepTarget(5, 5) })?.direction)
    }

    @Test
    fun fallsBackToTheTargetTheSetWasDoneWith() {
        val lastTime = listOf(set(155f, 8, target = range))
        assertEquals(Direction.STAY, ExerciseCardRules.recommend(lastTime, emptyList())?.direction)
    }

    @Test
    fun noRecommendationWithoutHistoryOrTargets() {
        assertNull(ExerciseCardRules.recommend(emptyList(), targets(3)))
        assertNull(ExerciseCardRules.recommend(listOf(set(155f, 10)), emptyList()))
    }

    @Test
    fun assistedSetsUseHigherIsHeavier() {
        // −20 is heavier than −40, so the reference is −20.
        val lastTime = listOf(set(-40f, 12), set(-20f, 6))
        val recommendation = ExerciseCardRules.recommend(lastTime, targets(2))
        assertEquals(-20f, recommendation?.referenceWeight)
        assertEquals(Direction.DECREASE, recommendation?.direction)
    }

    @Test
    fun prefillUsesLastTimeThenTheRowAbove() {
        val lastTime = listOf(set(135f, 12), set(155f, 10))
        assertEquals(135f, ExerciseCardRules.prefillWeight(0, lastTime, null))
        assertEquals(155f, ExerciseCardRules.prefillWeight(1, lastTime, 135f))
        assertEquals(160f, ExerciseCardRules.prefillWeight(2, lastTime, 160f))
        assertNull(ExerciseCardRules.prefillWeight(0, emptyList(), null))
    }

    @Test
    fun prBadgeNeedsACompletedSetAboveAnExistingPr() {
        assertTrue(ExerciseCardRules.isNewPr(set(190f, 3), prWeight = 185f))
        assertFalse(ExerciseCardRules.isNewPr(set(185f, 3), prWeight = 185f))
        assertFalse(ExerciseCardRules.isNewPr(set(190f, 3, completed = false), prWeight = 185f))
        assertFalse(ExerciseCardRules.isNewPr(set(190f, 0), prWeight = 185f))
        assertFalse(ExerciseCardRules.isNewPr(set(190f, 3), prWeight = null))
    }

    @Test
    fun typoGuardIs25PercentAboveTheHigherBaseline() {
        // Spec example: 1600 lb is 1415 lb above a 185 lb PR.
        val warning = ExerciseCardRules.typoWarning(1600f, isBodyweight = false, prWeight = 185f, referenceWeight = 155f)
        assertEquals(TypoWarning(1600f, 185f, isPr = true), warning)
        assertEquals(1415f, warning!!.difference)
        assertNull(ExerciseCardRules.typoWarning(231f, isBodyweight = false, prWeight = 185f, referenceWeight = 155f))
        assertEquals(false, ExerciseCardRules.typoWarning(260f, isBodyweight = false, prWeight = null, referenceWeight = 200f)?.isPr)
        assertNull(ExerciseCardRules.typoWarning(1600f, isBodyweight = false, prWeight = null, referenceWeight = null))
    }

    @Test
    fun bodyweightTypoGuardIsAFixedJump() {
        assertNull(ExerciseCardRules.typoWarning(0f, isBodyweight = true, prWeight = -20f, referenceWeight = -30f))
        assertEquals(-20f, ExerciseCardRules.typoWarning(10f, isBodyweight = true, prWeight = -20f, referenceWeight = null)?.baseline)
    }

    @Test
    fun weightsDropANeedlessDecimal() {
        assertEquals("155", ExerciseCardRules.formatWeight(155f))
        assertEquals("152.5", ExerciseCardRules.formatWeight(152.5f))
        assertEquals("-20", ExerciseCardRules.formatWeight(-20f))
    }

    @Test
    fun lastTimeIsThePreviousFinishedWorkoutWithCompletedSets() = runTest {
        val store = FakeStore()
        fun workout(id: Int, date: Long, ended: Boolean = true) =
            Workout(id = id, name = "W$id", date = Date(date), endTime = if (ended) Date(date + 1) else null)
        store.workouts.insertWorkout(workout(1, 1_000))
        store.workouts.insertWorkout(workout(2, 2_000)) // only an unticked set: skipped
        store.workouts.insertWorkout(workout(3, 3_000, ended = false)) // the current workout
        listOf(1, 2, 3).forEach { store.workoutExercises.insertWorkoutExercise(WorkoutExercise(id = it, workoutId = it, exerciseId = 7, order = 0)) }
        store.sets.insertWorkoutSet(set(135f, 10).copy(id = 1, workoutExerciseId = 1, order = 1))
        store.sets.insertWorkoutSet(set(125f, 12).copy(id = 2, workoutExerciseId = 1, order = 0))
        store.sets.insertWorkoutSet(set(145f, 10, completed = false).copy(id = 3, workoutExerciseId = 2))

        val lastTime = store.sets.findLastTimeSets(7, before = Date(3_000), excludeWorkoutId = 3)
        assertEquals(listOf(2, 1), lastTime.map { it.id })
    }
}
