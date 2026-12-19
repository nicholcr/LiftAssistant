package com.example.liftassistant.data.repos

import com.example.liftassistant.data.RoutineSlot
import kotlinx.coroutines.flow.Flow

interface RoutineSlotRepository {
    fun getSlotsForRoutineStream(routineId: Int): Flow<List<RoutineSlot>>
    fun getRoutineSlotStream(id: Int): Flow<RoutineSlot?>
    suspend fun insertRoutineSlot(routineSlot: RoutineSlot)
    suspend fun insertAllRoutineSlots(routineSlots: List<RoutineSlot>)
    suspend fun updateRoutineSlot(routineSlot: RoutineSlot)
    suspend fun deleteRoutineSlot(routineSlot: RoutineSlot)
    suspend fun deleteAllSlotsForRoutine(routineId: Int)
    suspend fun syncSlotsForRoutine(routineId: Int, routineSlots: List<RoutineSlot>)
    suspend fun getAllSlotsWithCategoryLabel(categoryLabel: String): List<RoutineSlot>
    /** One-shot read, safe to call inside a transaction. */
    suspend fun findSlotsForRoutine(routineId: Int): List<RoutineSlot>
    suspend fun findRoutineSlot(id: Int): RoutineSlot?
}
