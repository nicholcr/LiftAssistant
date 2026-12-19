package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.WorkoutSet

/**
 * The set as it should be saved after its weight or reps change. A set is completed only with
 * the ✓ button (P-CARD-5); clearing a completed set's reps takes the completion away, so an
 * empty set never counts.
 */
fun WorkoutSet.withCompletionKept(isBodyweight: Boolean): WorkoutSet =
    if (isCompleted && !isFilledIn(isBodyweight)) copy(completedAt = null) else this
