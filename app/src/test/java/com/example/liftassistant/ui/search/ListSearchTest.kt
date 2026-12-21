package com.example.liftassistant.ui.search

import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.RoutineSearchTerm
import com.example.liftassistant.data.WorkoutRoutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListSearchTest {

    private val push = Category(id = 1, name = "Push")
    private val chest = Category(id = 2, name = "Chest")
    private val pull = Category(id = 3, name = "Pull")

    private val exercises = listOf(
        ExerciseWithCategories(Exercise(id = 1, name = "Bench Press"), listOf(push, chest)),
        ExerciseWithCategories(Exercise(id = 2, name = "Incline Bench Press"), listOf(push, chest)),
        ExerciseWithCategories(Exercise(id = 3, name = "Barbell Row"), listOf(pull)),
        ExerciseWithCategories(Exercise(id = 4, name = "Overhead Press"), listOf(push))
    )

    private fun ids(list: List<ExerciseWithCategories>) = list.map { it.exercise.id }

    @Test
    fun blankQueryMatchesEverything() {
        assertEquals(listOf(1, 2, 3, 4), ids(ListSearch.filterExercises(exercises, "   ", null)))
    }

    @Test
    fun matchIgnoresCaseAndSurroundingSpaces() {
        assertEquals(listOf(1, 2), ids(ListSearch.filterExercises(exercises, "  BENCH ", null)))
    }

    @Test
    fun everyWordMustMatchInAnyOrder() {
        assertEquals(listOf(2), ids(ListSearch.filterExercises(exercises, "bench inc", null)))
        assertTrue(ListSearch.matches("press over", listOf("Overhead Press")))
        assertFalse(ListSearch.matches("press row", listOf("Overhead Press")))
    }

    @Test
    fun exerciseMatchesByTagName() {
        assertEquals(listOf(3), ids(ListSearch.filterExercises(exercises, "pull", null)))
    }

    @Test
    fun searchCombinesWithTagFilter() {
        assertEquals(listOf(1, 2, 4), ids(ListSearch.filterExercises(exercises, "press", categoryId = 1)))
        assertEquals(emptyList<Int>(), ids(ListSearch.filterExercises(exercises, "press", categoryId = 3)))
    }

    private val routines = listOf(
        WorkoutRoutine(id = 1, name = "Upper A"),
        WorkoutRoutine(id = 2, name = "Legs A"),
        WorkoutRoutine(id = 3, name = "Bench Day")
    )
    private val terms = listOf(
        RoutineSearchTerm(1, "Bench Press"),
        RoutineSearchTerm(1, "Barbell Row"),
        RoutineSearchTerm(1, "Upper accessory"),
        RoutineSearchTerm(2, "Squat"),
        RoutineSearchTerm(3, "Bench Press")
    )

    @Test
    fun routineMatchesByName() {
        val results = ListSearch.filterRoutines(routines, terms, "legs")
        assertEquals(listOf(2), results.map { it.routine.id })
        assertEquals(emptyList<String>(), results.single().matchedTerms)
    }

    @Test
    fun routineMatchesByExerciseAndShowsWhich() {
        val results = ListSearch.filterRoutines(routines, terms, "bench")
        assertEquals(listOf(1, 3), results.map { it.routine.id })
        assertEquals(listOf("Bench Press"), results[0].matchedTerms)
        // Found by its own name, so no hint is needed.
        assertEquals(emptyList<String>(), results[1].matchedTerms)
    }

    @Test
    fun routineWordsCanSpanNameAndContents() {
        val results = ListSearch.filterRoutines(routines, terms, "upper row")
        assertEquals(listOf(1), results.map { it.routine.id })
        assertEquals(listOf("Barbell Row", "Upper accessory"), results.single().matchedTerms)
    }

    @Test
    fun blankRoutineQueryKeepsAllRoutinesWithoutHints() {
        val results = ListSearch.filterRoutines(routines, terms, "")
        assertEquals(listOf(1, 2, 3), results.map { it.routine.id })
        assertTrue(results.all { it.matchedTerms.isEmpty() })
    }
}
