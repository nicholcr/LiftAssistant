package com.example.liftassistant.data

import java.util.Date

/**
 * A finished workout's start and end, with the last time a set in it was ticked by hand.
 * [lastSetAt] leaves out sets stamped at the end time itself (EndWorkout completes filled-in sets
 * then), since those say nothing about when the lifting stopped.
 */
data class WorkoutTiming(
    val workoutId: Int,
    val name: String,
    val date: Date,
    val endTime: Date,
    val lastSetAt: Date?
)
