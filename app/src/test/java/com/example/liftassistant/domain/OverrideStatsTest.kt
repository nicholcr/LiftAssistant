package com.example.liftassistant.domain

import com.example.liftassistant.data.Exercise
import com.example.liftassistant.domain.exercise.OverrideStats
import com.example.liftassistant.domain.exercise.OverrideStats.Change
import com.example.liftassistant.domain.exercise.SaveExercise
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Date

class OverrideStatsTest {
    private val store = FakeStore()
    private val at = Date(5_000)
    private val override = OverrideStats(store.exercises, store.transactionRunner, now = { at })

    private suspend fun stored(id: Int) = store.exercises.findExerciseWithCategories(id)!!.exercise

    @Test
    fun setsKeepsAndClearsOverrides() = runTest {
        val id = store.exercises.insertExercise(Exercise(name = "Bench")).toInt()

        override(id, pr = Change.Set(185f), latest = Change.Set(160f))
        assertEquals(listOf(185f, 160f), listOf(stored(id).prOverride, stored(id).latestOverride))
        assertEquals(listOf(at, at), listOf(stored(id).prOverrideAt, stored(id).latestOverrideAt))

        override(id, pr = Change.Keep, latest = Change.Clear)
        assertEquals(185f, stored(id).prOverride)
        assertEquals(null, stored(id).latestOverride)
        assertEquals(null, stored(id).latestOverrideAt)
    }

    @Test
    fun savingTheFormKeepsOverrides() = runTest {
        val id = store.exercises.insertExercise(Exercise(name = "Bench")).toInt()
        override(id, pr = Change.Set(185f), latest = Change.Keep)

        SaveExercise(store.exercises, store.transactionRunner)(Exercise(id = id, name = "Bench press"), emptyList())

        assertEquals("Bench press", stored(id).name)
        assertEquals(185f, stored(id).prOverride)
    }
}
