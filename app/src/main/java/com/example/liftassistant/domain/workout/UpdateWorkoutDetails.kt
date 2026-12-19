package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.repos.WorkoutRepository
import java.util.Date

/**
 * Changes a finished workout's name, start and end time (R-HI-4). The name must not be blank and
 * the end must come after the start. Workouts in progress keep their name and start (R-WO-3).
 */
class UpdateWorkoutDetails(private val workoutRepository: WorkoutRepository) {
    enum class Result { SAVED, BLANK_NAME, END_BEFORE_START, NOT_FINISHED }

    suspend operator fun invoke(workout: Workout, name: String, start: Date, end: Date): Result {
        if (workout.isInProgress) return Result.NOT_FINISHED
        if (name.isBlank()) return Result.BLANK_NAME
        if (!end.after(start)) return Result.END_BEFORE_START
        workoutRepository.updateWorkout(workout.copy(name = name.trim(), date = start, endTime = end))
        return Result.SAVED
    }
}
