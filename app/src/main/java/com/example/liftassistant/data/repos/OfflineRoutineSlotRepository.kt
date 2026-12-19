package com.example.liftassistant.data.repos

import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.RoutineSlotCategory
import com.example.liftassistant.data.RoutineSlotWithCategories
import com.example.liftassistant.data.daos.RoutineSlotDao
import kotlinx.coroutines.flow.Flow

class OfflineRoutineSlotRepository(
    private val routineSlotDao: RoutineSlotDao
) : RoutineSlotRepository {
    override fun getSlotsWithCategoriesForRoutineStream(routineId: Int): Flow<List<RoutineSlotWithCategories>> =
        routineSlotDao.getSlotsWithCategoriesForRoutine(routineId)

    override suspend fun updateRoutineSlot(routineSlot: RoutineSlot) =
        routineSlotDao.update(routineSlot)

    override suspend fun syncSlotsForRoutine(routineId: Int, slots: List<RoutineSlotWithCategories>): List<Int> =
        routineSlotDao.syncSlotsForRoutine(routineId, slots)

    override suspend fun insertSlotCategories(links: List<RoutineSlotCategory>) =
        routineSlotDao.insertSlotCategories(links)

    override suspend fun deleteCategoriesForSlot(slotId: Int) =
        routineSlotDao.deleteCategoriesForSlot(slotId)

    override suspend fun findSlotsWithCategoriesForRoutine(routineId: Int): List<RoutineSlotWithCategories> =
        routineSlotDao.findSlotsWithCategoriesForRoutine(routineId)

    override suspend fun findSlotWithCategories(id: Int): RoutineSlotWithCategories? =
        routineSlotDao.findSlotWithCategories(id)

    override suspend fun findSlotsWithFixedExercise(exerciseId: Int): List<RoutineSlot> =
        routineSlotDao.findSlotsWithFixedExercise(exerciseId)

    override suspend fun findSlotIdsWithCategory(categoryId: Int): List<Int> =
        routineSlotDao.findSlotIdsWithCategory(categoryId)
}
