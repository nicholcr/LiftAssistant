package com.example.liftassistant.domain.progress

import com.example.liftassistant.data.WorkoutTiming
import java.util.Date

/** A finished workout that ran implausibly long, and the end time it most likely had. */
data class LongWorkout(
    val timing: WorkoutTiming,
    val suggestedEnd: Date,
    /** True when no set was ticked during the workout, so [suggestedEnd] uses a typical length. */
    val isEstimate: Boolean
) {
    val recordedMillis: Long get() = timing.endTime.time - timing.date.time
    val suggestedMillis: Long get() = suggestedEnd.time - timing.date.time
}

/**
 * Finds workouts left running (R-PG-17): ended more than [THRESHOLD_MILLIS] after they started.
 * The suggested end is [AFTER_LAST_SET_MILLIS] after the last set ticked by hand; with no such set,
 * it is the start plus the median length of the normal workouts (one hour if there are none).
 */
object LongWorkouts {
    const val THRESHOLD_MILLIS = 4 * 3_600_000L
    const val AFTER_LAST_SET_MILLIS = 5 * 60_000L
    const val DEFAULT_LENGTH_MILLIS = 3_600_000L

    /** How long after the last ticked set a live workout counts as forgotten when it is ended. */
    const val STALE_GAP_MILLIS = 3_600_000L

    /**
     * When a live workout is ended, the end to offer instead of [now] (R-WO-14): shortly after the
     * last ticked set, if the workout has run over the threshold and nothing was ticked for an
     * hour. Null when ending now is fine or there is no ticked set to go by.
     */
    fun staleEnd(start: Date, lastSetAt: Date?, now: Date): Date? {
        if (lastSetAt == null || !lastSetAt.after(start)) return null
        if (now.time - start.time <= THRESHOLD_MILLIS) return null
        if (now.time - lastSetAt.time <= STALE_GAP_MILLIS) return null
        return Date(lastSetAt.time + AFTER_LAST_SET_MILLIS)
    }

    /** Newest first. */
    fun find(timings: List<WorkoutTiming>): List<LongWorkout> {
        val durations = timings.map { it.endTime.time - it.date.time }
        val typical = durations.filter { it in 1..THRESHOLD_MILLIS }.sorted()
            .let { if (it.isEmpty()) DEFAULT_LENGTH_MILLIS else it[it.size / 2] }

        return timings.filter { it.endTime.time - it.date.time > THRESHOLD_MILLIS }
            .mapNotNull { timing ->
                val lastSet = timing.lastSetAt
                val suggested = if (lastSet != null) {
                    LongWorkout(timing, Date(lastSet.time + AFTER_LAST_SET_MILLIS), isEstimate = false)
                } else {
                    LongWorkout(timing, Date(timing.date.time + typical), isEstimate = true)
                }
                // Only offer a fix that shortens the workout.
                suggested.takeIf { it.suggestedEnd.before(timing.endTime) }
            }
            .sortedByDescending { it.timing.date }
    }
}
