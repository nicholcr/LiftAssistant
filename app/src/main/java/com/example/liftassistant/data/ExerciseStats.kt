package com.example.liftassistant.data

/**
 * PR and latest weight for one exercise, computed from finished workouts (R-WT-2, R-WT-3).
 * Only completed sets with at least one rep count.
 *
 * - [prWeight]: the heaviest such set in any finished workout.
 * - [latestWeight]: the heaviest such set in the most recent finished workout that has one.
 *
 * The user can override either value on the exercise (Exercise.prOverride, latestOverride). A
 * PR override holds until a heavier set is done in a workout that ends later; a latest override
 * holds until a workout with the exercise ends later.
 *
 * An exercise with no completed sets and no overrides has no stats at all.
 */
data class ExerciseStats(
    val exerciseId: Int,
    val prWeight: Float,
    val latestWeight: Float
)
