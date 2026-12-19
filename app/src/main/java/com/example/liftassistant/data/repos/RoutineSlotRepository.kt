package com.example.liftassistant.data.repos

import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.RoutineSlotCategory
import com.example.liftassistant.data.RoutineSlotWithCategories
import kotlinx.coroutines.flow.Flow

interface RoutineSlotRepository {
    fun getSlotsWithCategoriesForRoutineStream(routineId: Int): Flow<List<RoutineSlotWithCategories>>
    suspend fun updateRoutineSlot(routineSlot: RoutineSlot)

    /** See RoutineSlotDao.syncSlotsForRoutine. Returns the stored slot ids, in order. */
    suspend fun syncSlotsForRoutine(routineId: Int, slots: List<RoutineSlotWithCategories>): List<Int>
    suspend fun insertSlotCategories(links: List<RoutineSlotCategory>)
    suspend fun deleteCategoriesForSlot(slotId: Int)

    // One-shot reads, safe to call inside a transaction.
    suspend fun findSlotsWithCategoriesForRoutine(routineId: Int): List<RoutineSlotWithCategories>
    suspend fun findSlotWithCategories(id: Int): RoutineSlotWithCategories?
    suspend fun findSlotsWithFixedExercise(exerciseId: Int): List<RoutineSlot>
    suspend fun findSlotIdsWithCategory(categoryId: Int): List<Int>
}
