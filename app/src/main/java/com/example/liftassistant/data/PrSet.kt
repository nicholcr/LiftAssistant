package com.example.liftassistant.data

import java.util.Date

/**
 * One completed set (at least one rep) of any exercise in a finished workout, with enough about
 * the exercise and workout to work out when PRs were set.
 */
data class PrSet(
    val exerciseId: Int,
    val exerciseName: String,
    val isBodyweight: Boolean,
    val workoutId: Int,
    val date: Date,
    val weight: Float,
    val reps: Int
)

/** Completed sets of exercises with one tag, over some period. */
data class TagSetCount(
    val tag: String,
    val sets: Int
)
