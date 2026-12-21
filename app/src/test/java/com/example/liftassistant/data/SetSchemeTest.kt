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

    @Test
    fun parsesGroupsWithRangesAndAmrap() {
        assertEquals(
            listOf(SetGroup(sets = 2, reps = 5), SetGroup(sets = 1, reps = 8, repsMax = 12, isAmrap = true)),
            SetScheme.parseGroups("2x5, 1x8-12+")
        )
    }

    @Test
    fun formatsGroupsCanonically() {
        assertEquals(
            "2x5, 1x5+, 3x8-12",
            SetScheme.format(
                listOf(
                    SetGroup(sets = 2, reps = 5),
                    SetGroup(sets = 1, reps = 5, isAmrap = true),
                    SetGroup(sets = 3, reps = 8, repsMax = 12)
                )
            )
        )
        assertEquals("", SetScheme.format(emptyList()))
    }

    @Test
    fun formattingRoundTripsThroughParse() {
        listOf("3x5", "2x5, 1x5+", "3x8-12", "1x10-15+").forEach { scheme ->
            assertEquals(scheme, SetScheme.format(SetScheme.parseGroups(scheme)))
        }
        assertEquals("1x5, 2x3", SetScheme.format(SetScheme.parseGroups(" 5 , 2 X 3 ")))
    }
}
