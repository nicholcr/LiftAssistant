package com.example.liftassistant.ui.exercise

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.liftassistant.R
import com.example.liftassistant.domain.workout.ExerciseCardRules

/** A weight for display: "185 lb", or "Bodyweight", "BW + 25 lb", "BW − 40 lb" on bodyweight exercises. */
@Composable
internal fun formatWeight(weight: Float, isBodyweight: Boolean): String =
    if (isBodyweight) formatBodyweightString(weight)
    else stringResource(R.string.weight_value, ExerciseCardRules.formatWeight(weight))

@Composable
private fun formatBodyweightString(weight: Float): String {
    return when {
        weight > 0f -> stringResource(R.string.bodyweight_added, ExerciseCardRules.formatWeight(weight))
        weight < 0f -> stringResource(R.string.bodyweight_assisted, ExerciseCardRules.formatWeight(-weight))
        else -> stringResource(R.string.bodyweight_only)
    }
}

/**
 * A weight with no unit, for dense rows under an "lb" heading: "155", or "BW", "BW+25", "BW−40"
 * on bodyweight exercises.
 */
internal fun formatWeightCompact(weight: Float, isBodyweight: Boolean, bodyweightLabel: String): String =
    when {
        !isBodyweight -> ExerciseCardRules.formatWeight(weight)
        weight > 0f -> "$bodyweightLabel+${ExerciseCardRules.formatWeight(weight)}"
        weight < 0f -> "$bodyweightLabel−${ExerciseCardRules.formatWeight(-weight)}"
        else -> bodyweightLabel
    }
