package com.example.liftassistant.ui.workout

/**
 * Helpers for keeping a workout's exercises in a single `order` sequence, shared by exercises
 * that are already chosen and flexible routine slots that are still waiting for one.
 */
object WorkoutOrdering {

    /**
     * Inserts [item] into [items] (sorted by [orderOf]) after every item whose order is less
     * than or equal to its own, so a resolved routine slot lands back at its place in the
     * routine instead of at the end.
     */
    fun <T> insertByOrder(items: List<T>, item: T, orderOf: (T) -> Int): List<T> {
        val order = orderOf(item)
        val index = items.indexOfFirst { orderOf(it) > order }
        return if (index == -1) items + item
        else items.toMutableList().apply { add(index, item) }
    }

    /**
     * Moves the item at [fromIndex] to [toIndex] and hands the items' existing order values
     * back out in their new sequence. Reusing the same values (instead of renumbering from 0)
     * keeps them distinct from the orders held by slots that have not been resolved yet.
     */
    fun <T> move(
        items: List<T>,
        fromIndex: Int,
        toIndex: Int,
        orderOf: (T) -> Int,
        withOrder: (T, Int) -> T
    ): List<T> {
        val orders = items.map(orderOf).sorted()
        val moved = items.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
        return moved.mapIndexed { index, item -> withOrder(item, orders[index]) }
    }

    /** The order for an exercise added at the end of the workout. */
    fun nextOrder(existingOrders: List<Int>): Int = (existingOrders.maxOrNull() ?: -1) + 1
}
