package com.example.liftassistant.ui.workout_routine

import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineFormReducerTest {
    private val bench = Exercise(id = 1, name = "Bench")
    private val push = Category(id = 1, name = "Push", isBuiltIn = true)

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
    fun slotsNeedASchemeAndAnExerciseOrANameAndTags() {
        assertTrue(RoutineFormReducer.isSlotValid(validFixed()))
        assertFalse(RoutineFormReducer.isSlotValid(validFixed(scheme = " ")))
        assertFalse(RoutineFormReducer.isSlotValid(validFixed().copy(fixedExercise = null)))
        assertTrue(
            RoutineFormReducer.isSlotValid(
                RoutineSlotFormState(setScheme = "3x8", slotType = SlotType.Flexible, name = "Upper push", tags = listOf(push))
            )
        )
        assertFalse(
            RoutineFormReducer.isSlotValid(
                RoutineSlotFormState(setScheme = "3x8", slotType = SlotType.Flexible, name = "", tags = listOf(push))
            )
        )
        assertFalse(
            RoutineFormReducer.isSlotValid(
                RoutineSlotFormState(setScheme = "3x8", slotType = SlotType.Flexible, name = "Upper push")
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
        val fixed = validFixed().copy(id = 4, name = "ignored", tags = listOf(push), note = " ").toRoutineSlot(routineId = 9)
        assertEquals(4, fixed.slot.id)
        assertEquals(9, fixed.slot.routineId)
        assertEquals(bench.id, fixed.slot.fixedExerciseId)
        assertEquals(null, fixed.slot.name)
        assertEquals(emptyList<Category>(), fixed.categories)
        assertEquals(null, fixed.slot.note)

        val flexible = RoutineSlotFormState(
            setScheme = "3x8", slotType = SlotType.Flexible, fixedExercise = bench, name = " Upper push ", tags = listOf(push)
        ).toRoutineSlot(routineId = 9)
        assertEquals(0, flexible.slot.id)
        assertEquals(null, flexible.slot.fixedExerciseId)
        assertEquals("Upper push", flexible.slot.name)
        assertEquals(listOf(push), flexible.categories)
    }

    @Test
    fun addingAnExerciseCreatesAReadyFixedSlotAtTheEnd() {
        val state = RoutineFormReducer.addExercise(formWith(validFixed("1x1")), bench)
        val added = state.slots.last()
        assertEquals(1, added.order)
        assertEquals(SlotType.Fixed, added.slotType)
        assertEquals(bench, added.fixedExercise)
        assertEquals("3x8-12", added.setScheme)
        assertTrue(state.isValid)
    }

    @Test
    fun addingAFlexibleSlotNeedsANameAndTagsBeforeItIsValid() {
        val state = RoutineFormReducer.addFlexibleSlot(formWith())
        val added = state.slots.single()
        assertEquals(SlotType.Flexible, added.slotType)
        assertEquals("3x8-12", added.setScheme)
        assertFalse(state.isValid)
    }

    @Test
    fun anUnreadableSchemeIsInvalid() {
        assertFalse(RoutineFormReducer.isSlotValid(validFixed(scheme = "heavy")))
    }
}
