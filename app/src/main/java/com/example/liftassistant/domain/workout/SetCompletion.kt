package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutSet

/**
 * The set as it should be saved after an edit. During a workout, completion is decided when the
 * workout ends (EndWorkout), so it is left alone. In a finished workout (R-HI-4) a set counts as
 * completed exactly when it is filled in, so editing old sets corrects PR and latest weight
 * (R-WT-3). A set that becomes completed takes the workout's end time.
 */
fun WorkoutSet.withCompletionFor(workout: Workout, isBodyweight: Boolean): WorkoutSet {
    val endTime = workout.endTime ?: return this
    return copy(completedAt = if (isFilledIn(isBodyweight)) completedAt ?: endTime else null)
}
