package com.example.liftassistant.data

import java.util.Date

/**
 * One completed set (at least one rep) of an exercise in a finished workout, with the workout it
 * belongs to. Progress screens are built from these rows; only sets that count towards PR and
 * latest weight (R-WT-3) are included.
 */
data class ProgressSet(
    val workoutId: Int,
    val workoutName: String,
    val date: Date,
    val weight: Float,
    val reps: Int,
    val isAmrap: Boolean
)
