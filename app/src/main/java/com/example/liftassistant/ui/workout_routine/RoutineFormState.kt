package com.example.liftassistant.ui.workout_routine

import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.RoutineSlotWithCategories
import com.example.liftassistant.data.SetScheme

enum class SlotType { Fixed, Flexible }

data class RoutineSlotFormState(
    val id: Int? = null,
    val order: Int = 0,
    val setScheme: String = "",
    val slotType: SlotType = SlotType.Fixed,
    val fixedExercise: Exercise? = null,
    /** A flexible slot's name and tags. */
    val name: String = "",
    val tags: List<Category> = emptyList(),
    val note: String = "",
    val isValid: Boolean = false
)

data class RoutineFormState(
    val name: String = "",
    val slots: List<RoutineSlotFormState> = emptyList(),
    val isValid: Boolean = false
)

fun RoutineSlotFormState.toRoutineSlot(routineId: Int): RoutineSlotWithCategories =
    RoutineSlotWithCategories(
        slot = RoutineSlot(
            id = id ?: 0,
            routineId = routineId,
            order = order,
            setScheme = setScheme.trim(),
            fixedExerciseId = if (slotType == SlotType.Fixed) fixedExercise?.id else null,
            name = if (slotType == SlotType.Flexible) name.trim() else null,
            note = note.trim().ifBlank { null }
        ),
        categories = if (slotType == SlotType.Flexible) tags else emptyList()
    )

/**
 * The routine form's edits as pure functions: each takes the current state and returns the next
 * one, with slot orders renumbered and validity recomputed.
 */
object RoutineFormReducer {
    val DEFAULT_SCHEME: String = SetScheme.format(listOf(SetScheme.DEFAULT_GROUP))

    fun updateName(state: RoutineFormState, name: String): RoutineFormState =
        state.copy(name = name).revalidated()

    fun addSlot(state: RoutineFormState, slot: RoutineSlotFormState = RoutineSlotFormState()): RoutineFormState =
        state.copy(slots = state.slots + slot.copy(order = state.slots.size)).revalidated()

    /** Adds a fixed slot for [exercise] at the end, with the default set scheme. */
    fun addExercise(state: RoutineFormState, exercise: Exercise): RoutineFormState =
        addSlot(state, RoutineSlotFormState(setScheme = DEFAULT_SCHEME, slotType = SlotType.Fixed, fixedExercise = exercise))

    /** Adds an empty flexible slot at the end, with the default set scheme. */
    fun addFlexibleSlot(state: RoutineFormState): RoutineFormState =
        addSlot(state, RoutineSlotFormState(setScheme = DEFAULT_SCHEME, slotType = SlotType.Flexible))

    fun removeSlot(state: RoutineFormState, index: Int): RoutineFormState =
        state.copy(slots = state.slots.filterIndexed { i, _ -> i != index }.renumbered()).revalidated()

    fun updateSlot(state: RoutineFormState, index: Int, slot: RoutineSlotFormState): RoutineFormState =
        state.copy(slots = state.slots.toMutableList().also { it[index] = slot }).revalidated()

    fun reorderSlots(state: RoutineFormState, fromIndex: Int, toIndex: Int): RoutineFormState {
        val slots = state.slots.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
        return state.copy(slots = slots.renumbered()).revalidated()
    }

    fun isSlotValid(slot: RoutineSlotFormState): Boolean {
        if (SetScheme.parseGroups(slot.setScheme).isEmpty()) return false
        return when (slot.slotType) {
            SlotType.Fixed -> slot.fixedExercise != null
            SlotType.Flexible -> slot.name.isNotBlank() && slot.tags.isNotEmpty()
        }
    }

    private fun List<RoutineSlotFormState>.renumbered() = mapIndexed { i, slot -> slot.copy(order = i) }

    private fun RoutineFormState.revalidated(): RoutineFormState {
        val slots = slots.map { it.copy(isValid = isSlotValid(it)) }
        return copy(slots = slots, isValid = name.isNotBlank() && slots.all { it.isValid })
    }
}
