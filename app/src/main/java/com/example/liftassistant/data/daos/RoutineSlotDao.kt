package com.example.liftassistant.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.liftassistant.data.RoutineSlot
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineSlotDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(routineSlot: RoutineSlot)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(routineSlots: List<RoutineSlot>)

    @Update
    suspend fun update(routineSlot: RoutineSlot)

    @Delete
    suspend fun delete(routineSlot: RoutineSlot)

    @Query("SELECT * FROM routine_slots WHERE id = :id")
    fun getRoutineSlot(id: Int): Flow<RoutineSlot?>

    @Query("SELECT * FROM routine_slots WHERE routineId = :routineId ORDER BY `order` ASC, id ASC")
    fun getSlotsForRoutine(routineId: Int): Flow<List<RoutineSlot>>

    @Query("DELETE FROM routine_slots WHERE routineId = :routineId")
    suspend fun deleteAllSlotsForRoutine(routineId: Int)

    @Query("SELECT id FROM routine_slots WHERE routineId = :routineId")
    suspend fun getSlotIdsForRoutine(routineId: Int): List<Int>

    @Query("DELETE FROM routine_slots WHERE id IN (:ids)")
    suspend fun deleteSlotsById(ids: List<Int>)

    /**
     * Makes the stored slots for [routineId] match [slots] without recreating the ones that
     * still exist. Slots with an id that is already stored are updated in place, slots with
     * id 0 (or an id that is not part of this routine) are inserted, and stored slots that are
     * missing from [slots] are deleted. Keeping ids stable preserves the links from workouts
     * (WorkoutExercise.routineSlotId) to the slots they were started from.
     */
    @Transaction
    suspend fun syncSlotsForRoutine(routineId: Int, slots: List<RoutineSlot>) {
        val existingIds = getSlotIdsForRoutine(routineId).toSet()
        val keptIds = slots.map { it.id }.filter { it in existingIds }.toSet()
        val removedIds = existingIds - keptIds
        if (removedIds.isNotEmpty()) {
            deleteSlotsById(removedIds.toList())
        }
        slots.forEach { slot ->
            val owned = slot.copy(routineId = routineId)
            if (owned.id in keptIds) {
                update(owned)
            } else {
                insert(owned.copy(id = 0))
            }
        }
    }

    @Query("SELECT * FROM routine_slots WHERE categoryLabel = :categoryLabel")
    suspend fun getAllSlotsWithCategoryLabel(categoryLabel: String): List<RoutineSlot>

    @Query("SELECT * FROM routine_slots WHERE routineId = :routineId ORDER BY `order` ASC, id ASC")
    suspend fun findSlotsForRoutine(routineId: Int): List<RoutineSlot>

    @Query("SELECT * FROM routine_slots WHERE id = :id")
    suspend fun findRoutineSlot(id: Int): RoutineSlot?
}
