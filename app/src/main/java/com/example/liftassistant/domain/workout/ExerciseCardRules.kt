package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.WorkoutSet
import kotlin.math.abs

/** A rep range; a single rep count such as "3x5" is the range 5 to 5. */
data class RepTarget(val min: Int, val max: Int)

/** The set's own target, copied from the set scheme when the set was planned. */
val WorkoutSet.repTarget: RepTarget?
    get() = targetReps?.let { RepTarget(min = it, max = targetRepsMax ?: it) }

enum class Direction { INCREASE, STAY, DECREASE }

/**
 * What to do with the weight this time (P-CARD-3), judged on last time's sets at
 * [referenceWeight], whose reps are [reps].
 */
data class Recommendation(
    val direction: Direction,
    val referenceWeight: Float,
    val reps: List<Int>
)

/** Why marking a set complete asks first (P-CARD-7): it is far above [baseline]. */
data class TypoWarning(
    val weight: Float,
    val baseline: Float,
    /** True when [baseline] is the PR, false when it is last time's reference weight. */
    val isPr: Boolean
) {
    val difference: Float get() = weight - baseline
}

/** Rules for the exercise card during a workout (requirements §6.1 and §6.2). */
object ExerciseCardRules {
    /** Bodyweight weights sit near 0, so they get a fixed jump instead of a percentage. */
    const val TYPO_RATIO = 1.25f
    const val BODYWEIGHT_TYPO_JUMP = 25f

    /**
     * P-CARD-2/3. The reference weight is the heaviest of last time's sets, and only sets at that
     * weight are judged, each against [targets] for its set number (this workout's plan) or, if
     * that has none, the target it was done with. No recommendation without history or targets.
     */
    fun recommend(lastTime: List<WorkoutSet>, targets: List<RepTarget?>): Recommendation? {
        val reference = lastTime.maxOfOrNull { it.weight } ?: return null
        val judged = lastTime.withIndex()
            .filter { it.value.weight == reference }
            .mapNotNull { (index, set) ->
                val target = targets.getOrNull(index) ?: set.repTarget ?: return@mapNotNull null
                set.reps to target
            }
        if (judged.isEmpty()) return null
        val direction = when {
            judged.all { (reps, target) -> reps >= target.max } -> Direction.INCREASE
            judged.all { (reps, target) -> reps >= target.min } -> Direction.STAY
            else -> Direction.DECREASE
        }
        return Recommendation(direction, reference, judged.map { it.first })
    }

    /**
     * P-CARD-4: the weight a new or untouched row starts with: last time's weight for the same
     * set number, else the previous row's weight.
     */
    fun prefillWeight(index: Int, lastTime: List<WorkoutSet>, previousRowWeight: Float?): Float? =
        lastTime.getOrNull(index)?.weight ?: previousRowWeight

    /** P-CARD-6: a completed set heavier than the PR. No PR yet means no badge. */
    fun isNewPr(set: WorkoutSet, prWeight: Float?): Boolean =
        prWeight != null && set.isCompleted && set.reps >= 1 && set.weight > prWeight

    /**
     * P-CARD-7: a warning when [weight] is more than 25% above the PR or the reference weight
     * (more than 25 lb for bodyweight exercises), measured from the higher of the two.
     */
    fun typoWarning(
        weight: Float,
        isBodyweight: Boolean,
        prWeight: Float?,
        referenceWeight: Float?
    ): TypoWarning? {
        val (baseline, isPr) = listOfNotNull(
            prWeight?.let { it to true },
            referenceWeight?.let { it to false }
        ).maxByOrNull { it.first } ?: return null
        val tooHeavy = if (isBodyweight) {
            weight - baseline > BODYWEIGHT_TYPO_JUMP
        } else {
            baseline > 0f && weight > baseline * TYPO_RATIO
        }
        return if (tooHeavy) TypoWarning(weight, baseline, isPr) else null
    }

    /** "155" or "152.5": weights without a needless ".0". */
    fun formatWeight(weight: Float): String =
        if (abs(weight - weight.toLong()) < 0.001f) weight.toLong().toString() else weight.toString()
}
