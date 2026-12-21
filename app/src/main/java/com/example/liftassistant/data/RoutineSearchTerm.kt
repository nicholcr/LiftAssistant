package com.example.liftassistant.data

/**
 * A piece of text that a routine can be found by, besides its own name: the exercise of a
 * fixed slot, or the name of a flexible slot.
 */
data class RoutineSearchTerm(
    val routineId: Int,
    val term: String
)
