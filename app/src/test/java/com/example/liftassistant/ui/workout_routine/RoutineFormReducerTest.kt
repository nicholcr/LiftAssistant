package com.example.liftassistant.ui.workout_routine

import com.example.liftassistant.data.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineFormReducerTest {
    private val bench = Exercise(id = 1, name = "Bench")

    private fun validFixed(scheme: String = "3x5") =
        RoutineSlotFormState(setScheme = scheme, slotType = SlotType.Fixed, fixedExercise = bench)

    private fun formWith(vararg slots: RoutineSlotFormState): RoutineFormState {
        var state = RoutineFormReducer.updateName(RoutineFormState(), "Upper")
        slots.forEach { slot ->
            state = RoutineFormReducer.addSlot(state)
            state = RoutineFormReducer.updateSlot(state, state.slots.lastIndex, slot)
        }
        return state
    }

    @Test
    fun aNamedRoutineWithNoSlotsIsValid() {
        assertTrue(RoutineFormReducer.updateName(RoutineFormState(), "Upper").isValid)
    }

    @Test
    fun aBlankNameIsInvalid() {
        assertFalse(RoutineFormReducer.updateName(formWith(validFixed()), "  ").isValid)
    }

    @Test
    fun aNewSlotIsInvalidUntilFilledIn() {
        val state = RoutineFormReducer.addSlot(formWith())
        assertFalse(state.isValid)
        assertFalse(state.slots.single().isValid)
        assertEquals(0, state.slots.single().order)
    }

    @Test
    fun slotsNeedASchemeAndAnExerciseOrCategory() {
        assertTrue(RoutineFormReducer.isSlotValid(validFixed()))
        assertFalse(RoutineFormReducer.isSlotValid(validFixed(scheme = " ")))
        assertFalse(RoutineFormReducer.isSlotValid(validFixed().copy(fixedExercise = null)))
        assertTrue(
            RoutineFormReducer.isSlotValid(
                RoutineSlotFormState(setScheme = "3x8", slotType = SlotType.Flexible, categoryLabel = "Push")
            )
        )
        assertFalse(
            RoutineFormReducer.isSlotValid(
                RoutineSlotFormState(setScheme = "3x8", slotType = SlotType.Flexible, categoryLabel = "")
            )
        )
    }

    @Test
    fun removingASlotRenumbersTheRest() {
        val state = RoutineFormReducer.removeSlot(
            formWith(validFixed("1x1"), validFixed("2x2"), validFixed("3x3")),
            index = 0
        )
        assertEquals(listOf("2x2", "3x3"), state.slots.map { it.setScheme })
        assertEquals(listOf(0, 1), state.slots.map { it.order })
        assertTrue(state.isValid)
    }

    @Test
    fun reorderingMovesTheSlotAndRenumbers() {
        val state = RoutineFormReducer.reorderSlots(
            formWith(validFixed("1x1"), validFixed("2x2"), validFixed("3x3")),
            fromIndex = 2,
            toIndex = 0
        )
        assertEquals(listOf("3x3", "1x1", "2x2"), state.slots.map { it.setScheme })
        assertEquals(listOf(0, 1, 2), state.slots.map { it.order })
    }

    @Test
    fun slotsBecomeRoutineSlotsOfTheirType() {
        val fixed = validFixed().copy(id = 4, categoryLabel = "ignored", note = " ").toRoutineSlot(routineId = 9)
        assertEquals(4, fixed.id)
        assertEquals(9, fixed.routineId)
        assertEquals(bench.id, fixed.fixedExerciseId)
        assertEquals(null, fixed.categoryLabel)
        assertEquals(null, fixed.note)

        val flexible = RoutineSlotFormState(setScheme = "3x8", slotType = SlotType.Flexible, fixedExercise = bench, categoryLabel = "Push")
            .toRoutineSlot(routineId = 9)
        assertEquals(0, flexible.id)
        assertEquals(null, flexible.fixedExerciseId)
        assertEquals("Push", flexible.categoryLabel)
    }
}
