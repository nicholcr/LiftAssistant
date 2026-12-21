package com.example.liftassistant.data

/**
 * One set planned by a routine slot's set scheme. [reps] is the target (the lower bound of a
 * range) and [repsMax] the top of the range, equal to [reps] when there is no range.
 */
data class PlannedSet(
    val reps: Int,
    val repsMax: Int = reps,
    val isAmrap: Boolean = false
)

/**
 * One comma-separated part of a set scheme: [sets] sets of [reps] reps, up to [repsMax] when it
 * is a range, AMRAP when [isAmrap]. "2x5, 1x5+" is two groups.
 */
data class SetGroup(
    val sets: Int,
    val reps: Int,
    val repsMax: Int = reps,
    val isAmrap: Boolean = false
) {
    val hasRange: Boolean get() = repsMax > reps
}

/**
 * Parses set schemes such as "3x5", "2x5, 1x5+" or "3x8-12".
 *
 * Each comma-separated part is `<sets>x<reps>`, where reps may be a range ("8-12": target 8,
 * top 12) and a trailing "+" marks the sets as AMRAP. A part without a set count
 * ("5", "x5" or "5+") is one set. Parts that can't be read are skipped.
 */
object SetScheme {
    /** The scheme a newly added routine exercise starts with. */
    val DEFAULT_GROUP = SetGroup(sets = 3, reps = 8, repsMax = 12)

    fun parse(scheme: String): List<PlannedSet> =
        parseGroups(scheme).flatMap { group ->
            List(group.sets) {
                PlannedSet(reps = group.reps, repsMax = group.repsMax, isAmrap = group.isAmrap)
            }
        }

    fun parseGroups(scheme: String): List<SetGroup> =
        scheme.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull(::parsePart)

    /** Writes groups back in the canonical form, e.g. "2x5, 1x5+" or "3x8-12". */
    fun format(groups: List<SetGroup>): String =
        groups.joinToString(", ") { group ->
            buildString {
                append(group.sets).append('x').append(group.reps)
                if (group.hasRange) append('-').append(group.repsMax)
                if (group.isAmrap) append('+')
            }
        }

    private fun parsePart(part: String): SetGroup? {
        val isAmrap = part.endsWith("+")
        val body = part.removeSuffix("+").trim()
        val xIndex = body.indexOf('x', ignoreCase = true)
        val count: Int
        val repsText: String
        if (xIndex == -1) {
            count = 1
            repsText = body
        } else {
            val countText = body.substring(0, xIndex).trim()
            count = (if (countText.isEmpty()) 1 else countText.toIntOrNull()) ?: return null
            repsText = body.substring(xIndex + 1).trim()
        }
        val bounds = repsText.split("-").map { it.trim() }
        val reps = bounds.first().toIntOrNull() ?: return null
        val repsMax = bounds.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(reps) ?: reps
        if (count <= 0 || reps < 0) return null
        return SetGroup(sets = count, reps = reps, repsMax = repsMax, isAmrap = isAmrap)
    }
}
