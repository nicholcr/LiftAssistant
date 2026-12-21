package com.example.liftassistant.ui.search

import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.RoutineSearchTerm
import com.example.liftassistant.data.WorkoutRoutine

/**
 * Search rules for the exercise and routine lists (R-EX-10, R-RT-9). The query is split into
 * words, case is ignored, and every word must appear somewhere in the item's text, in any
 * order. So "inc bench" finds "Incline Bench Press". A blank query matches everything.
 */
object ListSearch {

    fun words(query: String): List<String> =
        query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }

    /** True when every word of [query] is in at least one of [texts]. */
    fun matches(query: String, texts: List<String>): Boolean {
        val lowered = texts.map { it.lowercase() }
        return words(query).all { word -> lowered.any { it.contains(word) } }
    }

    /**
     * Exercises whose name or tag names match [query], limited to [categoryId] when a tag
     * filter is selected. Keeps the list's order.
     */
    fun filterExercises(
        exercises: List<ExerciseWithCategories>,
        query: String,
        categoryId: Int?
    ): List<ExerciseWithCategories> = exercises.filter { ewc ->
        (categoryId == null || ewc.categories.any { it.id == categoryId }) &&
            matches(query, listOf(ewc.exercise.name) + ewc.categories.map { it.name })
    }

    /**
     * Routines whose name, or the exercises and flexible slot names inside them, match
     * [query]. When a routine is found through its contents, [RoutineSearchResult.matchedTerms]
     * names the exercises or slots that matched, so the list can show why it is there.
     */
    fun filterRoutines(
        routines: List<WorkoutRoutine>,
        terms: List<RoutineSearchTerm>,
        query: String
    ): List<RoutineSearchResult> {
        val queryWords = words(query)
        if (queryWords.isEmpty()) return routines.map { RoutineSearchResult(it) }
        val termsByRoutine = terms.groupBy({ it.routineId }, { it.term })
        return routines.mapNotNull { routine ->
            val contents = termsByRoutine[routine.id].orEmpty().distinct()
            if (!matches(query, listOf(routine.name) + contents)) return@mapNotNull null
            val matchedTerms = if (matches(query, listOf(routine.name))) {
                emptyList()
            } else {
                contents.filter { term -> queryWords.any { term.lowercase().contains(it) } }
            }
            RoutineSearchResult(routine, matchedTerms)
        }
    }
}

/** A routine in the list, and the exercises or slots that made it match the search, if any. */
data class RoutineSearchResult(
    val routine: WorkoutRoutine,
    val matchedTerms: List<String> = emptyList()
)
