package com.example.liftassistant.ui.exercise

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class ProgressFormattingTest {
    private fun millis(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply { clear(); set(year, month, day, 12, 0) }.timeInMillis

    private val now = millis(2026, Calendar.DECEMBER, 21)

    @Test
    fun shortDateLeavesOutThisYear() {
        assertEquals(
            "Sat, Dec 19",
            formatShortDate(java.util.Date(millis(2026, Calendar.DECEMBER, 19)), now, Locale.US)
        )
    }

    @Test
    fun shortDateShowsAnotherYear() {
        assertEquals(
            "Wed, Dec 31, 2025",
            formatShortDate(java.util.Date(millis(2025, Calendar.DECEMBER, 31)), now, Locale.US)
        )
    }

    @Test
    fun compactWeights() {
        assertEquals("155", formatWeightCompact(155f, isBodyweight = false, bodyweightLabel = "BW"))
        assertEquals("152.5", formatWeightCompact(152.5f, isBodyweight = false, bodyweightLabel = "BW"))
        assertEquals("BW", formatWeightCompact(0f, isBodyweight = true, bodyweightLabel = "BW"))
        assertEquals("BW+25", formatWeightCompact(25f, isBodyweight = true, bodyweightLabel = "BW"))
        assertEquals("BW−40", formatWeightCompact(-40f, isBodyweight = true, bodyweightLabel = "BW"))
    }
}
