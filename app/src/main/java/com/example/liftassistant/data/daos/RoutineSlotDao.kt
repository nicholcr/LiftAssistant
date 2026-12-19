package com.example.liftassistant.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.RoutineSlotCategory
import com.example.liftassistant.data.RoutineSlotWithCategories
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineSlotDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(routineSlot: RoutineSlot): Long

    @Update
    suspend fun update(routineSlot: RoutineSlot)

    @Delete
    suspend fun delete(routineSlot: RoutineSlot)

    @Transaction
    @Query("SELECT * FROM routine_slots WHERE routineId = :routineId ORDER BY `order` ASC, id ASC")
    fun getSlotsWithCategoriesForRoutine(routineId: Int): Flow<List<RoutineSlotWithCategories>>

    @Query("SELECT id FROM routine_slots WHERE routineId = :routineId")
    suspend fun getSlotIdsForRoutine(routineId: Int): List<Int>

    @Query("DELETE FROM routine_slots WHERE id IN (:ids)")
    suspend fun deleteSlotsById(ids: List<Int>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSlotCategories(links: List<RoutineSlotCategory>)

    @Query("DELETE FROM routine_slot_categories WHERE slotId = :slotId")
    suspend fun deleteCategoriesForSlot(slotId: Int)

    /**
     * Makes the stored slots for [routineId] match [slots] without recreating the ones that
     * still exist, and replaces each slot's tags. Slots with an id that is already stored are
     * updated in place, slots with id 0 (or an id that is not part of this routine) are
     * inserted, and stored slots that are missing from [slots] are deleted. Keeping ids stable
     * preserves the links from workouts (WorkoutExercise.routineSlotId) to their slots.
     *
     * Returns the stored id of each slot, in the order of [slots].
     */
    @Transaction
    suspend fun syncSlotsForRoutine(routineId: Int, slots: List<RoutineSlotWithCategories>): List<Int> {
        val existingIds = getSlotIdsForRoutine(routineId).toSet()
        val keptIds = slots.map { it.slot.id }.filter { it in existingIds }.toSet()
        val removedIds = existingIds - keptIds
        if (removedIds.isNotEmpty()) {
            deleteSlotsById(removedIds.toList())
        }
        return slots.map { item ->
            val owned = item.slot.copy(routineId = routineId)
            val id = if (owned.id in keptIds) {
                update(owned)
                owned.id
            } else {
                insert(owned.copy(id = 0)).toInt()
            }
            deleteCategoriesForSlot(id)
            val tagIds = if (owned.fixedExerciseId == null) item.categories.map { it.id }.distinct() else emptyList()
            if (tagIds.isNotEmpty()) {
                insertSlotCategories(tagIds.map { RoutineSlotCategory(slotId = id, categoryId = it) })
            }
            id
        }
    }

    @Transaction
    @Query("SELECT * FROM routine_slots WHERE routineId = :routineId ORDER BY `order` ASC, id ASC")
    suspend fun findSlotsWithCategoriesForRoutine(routineId: Int): List<RoutineSlotWithCategories>

    @Transaction
    @Query("SELECT * FROM routine_slots WHERE id = :id")
    suspend fun findSlotWithCategories(id: Int): RoutineSlotWithCategories?

    @Query("SELECT * FROM routine_slots WHERE fixedExerciseId = :exerciseId")
    suspend fun findSlotsWithFixedExercise(exerciseId: Int): List<RoutineSlot>

    @Query("SELECT slotId FROM routine_slot_categories WHERE categoryId = :categoryId")
    suspend fun findSlotIdsWithCategory(categoryId: Int): List<Int>
}
