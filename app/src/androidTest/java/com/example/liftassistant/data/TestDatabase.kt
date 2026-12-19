package com.example.liftassistant.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider

/** An in-memory database built the same way as the app's, seeding and foreign keys included. */
fun inMemoryDatabase(): LiftAssistantDatabase =
    Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        LiftAssistantDatabase::class.java
    )
        .addCallback(LiftAssistantDatabase.CALLBACK)
        .allowMainThreadQueries()
        .build()

/** Stores [slots] as the routine's slots (no tags) and returns their ids, in order. */
suspend fun LiftAssistantDatabase.insertSlots(routineId: Int, vararg slots: RoutineSlot): List<Int> =
    routineSlotDao().syncSlotsForRoutine(routineId, slots.map { RoutineSlotWithCategories(it) })

/** The routine's slots in their saved order. */
suspend fun LiftAssistantDatabase.slotsOf(routineId: Int): List<RoutineSlot> =
    routineSlotDao().findSlotsWithCategoriesForRoutine(routineId).map { it.slot }
