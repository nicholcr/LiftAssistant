package com.example.liftassistant.domain.exercise

import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.domain.TransactionRunner
import java.util.Date

/**
 * Sets or clears the user's PR and latest-weight overrides on an exercise (see ExerciseStats).
 * [Change.Keep] leaves a value alone, [Change.Clear] goes back to the computed value, and
 * [Change.Set] overrides it from now on.
 */
class OverrideStats(
    private val exerciseRepository: ExerciseRepository,
    private val transactionRunner: TransactionRunner,
    private val now: () -> Date = { Date() }
) {
    sealed interface Change {
        data object Keep : Change
        data object Clear : Change
        data class Set(val weight: Float) : Change
    }

    suspend operator fun invoke(exerciseId: Int, pr: Change, latest: Change) = transactionRunner.run {
        if (pr == Change.Keep && latest == Change.Keep) return@run
        val exercise = exerciseRepository.findExerciseWithCategories(exerciseId)?.exercise ?: return@run
        val at = now()
        var updated = exercise
        when (pr) {
            Change.Keep -> Unit
            Change.Clear -> updated = updated.copy(prOverride = null, prOverrideAt = null)
            is Change.Set -> updated = updated.copy(prOverride = pr.weight, prOverrideAt = at)
        }
        when (latest) {
            Change.Keep -> Unit
            Change.Clear -> updated = updated.copy(latestOverride = null, latestOverrideAt = null)
            is Change.Set -> updated = updated.copy(latestOverride = latest.weight, latestOverrideAt = at)
        }
        exerciseRepository.updateExercise(updated)
    }
}
