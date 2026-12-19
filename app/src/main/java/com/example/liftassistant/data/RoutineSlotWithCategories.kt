package com.example.liftassistant.data

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

/** A routine slot with its tags (empty for fixed slots). */
data class RoutineSlotWithCategories(
    @Embedded val slot: RoutineSlot,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = RoutineSlotCategory::class,
            parentColumn = "slotId",
            entityColumn = "categoryId"
        )
    )
    val categories: List<Category> = emptyList()
) {
    /** Whether [exercise] can fill this flexible slot: it has at least one of the slot's tags. */
    fun matches(exercise: ExerciseWithCategories): Boolean {
        val tagIds = categories.map { it.id }.toSet()
        return exercise.categories.any { it.id in tagIds }
    }
}
