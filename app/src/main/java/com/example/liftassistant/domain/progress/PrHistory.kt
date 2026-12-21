package com.example.liftassistant.domain.progress

import com.example.liftassistant.data.PrSet
import java.util.Date

/**
 * A workout in which an exercise's heaviest completed set beat every earlier finished workout
 * (R-PG-15). [reps] is the most reps done at [weight] that day. The first workout with an
 * exercise never counts, matching the end-of-workout PR list.
 */
data class PrEvent(
    val exerciseId: Int,
    val exerciseName: String,
    val isBodyweight: Boolean,
    val workoutId: Int,
    val date: Date,
    val weight: Float,
    val reps: Int,
    val previousBest: Float
)

/**
 * PR history worked out from logged sets alone. Manual PR overrides on the exercise form are
 * left out, since they say nothing about when a PR was set.
 */
object PrHistory {

    /** Every PR ever set, oldest first. [sets] must come oldest workout first, as the DAO returns them. */
    fun events(sets: List<PrSet>): List<PrEvent> {
        val events = mutableListOf<PrEvent>()
        sets.groupBy { it.exerciseId }.values.forEach { exerciseSets ->
            var best: Float? = null
            // LinkedHashMap keeps the DAO's workout order.
            exerciseSets.groupBy { it.workoutId }.values.forEach { workoutSets ->
                val top = workoutSets.maxOf { it.weight }
                val previous = best
                if (previous != null && top > previous) {
                    val first = workoutSets.first()
                    events += PrEvent(
                        exerciseId = first.exerciseId,
                        exerciseName = first.exerciseName,
                        isBodyweight = first.isBodyweight,
                        workoutId = first.workoutId,
                        date = first.date,
                        weight = top,
                        reps = workoutSets.filter { it.weight == top }.maxOf { it.reps },
                        previousBest = previous
                    )
                }
                if (previous == null || top > previous) best = top
            }
        }
        return events.sortedWith(compareBy<PrEvent> { it.date }.thenBy { it.workoutId })
    }

    /** The most recent [count] PRs, newest first. */
    fun recent(events: List<PrEvent>, count: Int = 10): List<PrEvent> =
        events.asReversed().take(count)

    /** The PRs set in one workout, in the order they appear in [events]. */
    fun inWorkout(events: List<PrEvent>, workoutId: Int): List<PrEvent> =
        events.filter { it.workoutId == workoutId }
}
