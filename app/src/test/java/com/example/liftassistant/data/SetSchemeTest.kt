package com.example.liftassistant.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SetSchemeTest {

    @Test
    fun parsesSimpleScheme() {
        assertEquals(List(3) { PlannedSet(reps = 5) }, SetScheme.parse("3x5"))
    }

    @Test
    fun keepsRepTargetsAndAmrapAcrossParts() {
        assertEquals(
            listOf(
                PlannedSet(reps = 5),
                PlannedSet(reps = 5),
                PlannedSet(reps = 5, isAmrap = true)
            ),
            SetScheme.parse("2x5, 1x5+")
        )
    }

    @Test
    fun usesLowerBoundOfRepRange() {
        assertEquals(List(3) { PlannedSet(reps = 8, repsMax = 12) }, SetScheme.parse("3x8-12"))
    }

    @Test
    fun acceptsUppercaseXAndSpaces() {
        assertEquals(List(2) { PlannedSet(reps = 10) }, SetScheme.parse(" 2 X 10 "))
    }

    @Test
    fun treatsPartWithoutSetCountAsOneSet() {
        assertEquals(
            listOf(PlannedSet(reps = 5), PlannedSet(reps = 3, isAmrap = true)),
            SetScheme.parse("5, x3+")
        )
    }

    @Test
    fun skipsUnreadableParts() {
        assertEquals(listOf(PlannedSet(reps = 5)), SetScheme.parse("abc, 1x5, 2xheavy"))
        assertTrue(SetScheme.parse("").isEmpty())
    }
}
