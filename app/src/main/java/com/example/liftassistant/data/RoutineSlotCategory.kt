package com.example.liftassistant.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Links a flexible routine slot to one of its tags. */
@Entity(
    tableName = "routine_slot_categories",
    primaryKeys = ["slotId", "categoryId"],
    foreignKeys = [
        ForeignKey(
            entity = RoutineSlot::class,
            parentColumns = ["id"],
            childColumns = ["slotId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["categoryId"])]
)
data class RoutineSlotCategory(
    val slotId: Int,
    val categoryId: Int
)
