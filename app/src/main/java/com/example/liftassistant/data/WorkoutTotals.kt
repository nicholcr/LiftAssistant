package com.example.liftassistant.data

import java.util.Date

/** One finished workout with what it added up to, for the Progress tab. */
data class WorkoutTotals(
    val workoutId: Int,
    val date: Date,
    val endTime: Date,
    val completedSets: Int,
    val volume: Double
) {
    val durationMillis: Long
        get() = (endTime.time - date.time).coerceAtLeast(0)
}
