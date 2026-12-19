package com.example.liftassistant.ui.workout

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutOrderingTest {

    private data class Item(val name: String, val order: Int)

    @Test
    fun resolvedSlotIsInsertedAtItsPlace() {
        val items = listOf(Item("squat", 0), Item("bench", 2))
        val result = WorkoutOrdering.insertByOrder(items, Item("row", 1)) { it.order }
        assertEquals(listOf("squat", "row", "bench"), result.map { it.name })
    }

    @Test
    fun resolvedSlotGoesLastWhenItIsLast() {
        val items = listOf(Item("squat", 0), Item("bench", 1))
        val result = WorkoutOrdering.insertByOrder(items, Item("curl", 5)) { it.order }
        assertEquals(listOf("squat", "bench", "curl"), result.map { it.name })
    }

    @Test
    fun resolvedSlotGoesFirstWhenItIsFirst() {
        val items = listOf(Item("bench", 1))
        val result = WorkoutOrdering.insertByOrder(items, Item("squat", 0)) { it.order }
        assertEquals(listOf("squat", "bench"), result.map { it.name })
    }

    @Test
    fun moveReusesExistingOrderValues() {
        // Order 1 belongs to an unresolved slot, so the chosen exercises hold 0, 2 and 3.
        val items = listOf(Item("squat", 0), Item("bench", 2), Item("press", 3))
        val result = WorkoutOrdering.move(
            items, fromIndex = 2, toIndex = 0,
            orderOf = { it.order },
            withOrder = { item, order -> item.copy(order = order) }
        )
        assertEquals(
            listOf(Item("press", 0), Item("squat", 2), Item("bench", 3)),
            result
        )
    }

    @Test
    fun nextOrderFollowsTheHighestOrder() {
        assertEquals(0, WorkoutOrdering.nextOrder(emptyList()))
        assertEquals(4, WorkoutOrdering.nextOrder(listOf(0, 3, 1)))
    }
}
