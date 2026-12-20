package com.example.liftassistant.domain

import com.example.liftassistant.domain.timer.RestTimerMath
import com.example.liftassistant.domain.timer.RestTimerMath.Haptic
import org.junit.Assert.assertEquals
import org.junit.Test

class RestTimerMathTest {
    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("1:30", RestTimerMath.format(90))
        assertEquals("0:05", RestTimerMath.format(5))
        assertEquals("99:59", RestTimerMath.format(5999))
    }

    @Test
    fun remainingRoundsUpAndStopsAtZero() {
        assertEquals(90, RestTimerMath.remainingSeconds(endAtMillis = 90_000, nowMillis = 0))
        assertEquals(1, RestTimerMath.remainingSeconds(endAtMillis = 1_000, nowMillis = 1))
        assertEquals(0, RestTimerMath.remainingSeconds(endAtMillis = 1_000, nowMillis = 5_000))
    }

    @Test
    fun angleDeltaTakesTheShortWayAcrossTheTop() {
        assertEquals(12f, RestTimerMath.angleDelta(354f, 6f), 0.001f)
        assertEquals(-12f, RestTimerMath.angleDelta(6f, 354f), 0.001f)
        assertEquals(30f, RestTimerMath.angleDelta(-90f, -60f), 0.001f)
    }

    @Test
    fun aFullClockwiseTurnAddsAMinute() {
        val dial = RestTimerMath.Dial(90)
        var angle = 0f
        repeat(36) { dial.turn(angle, angle + 10f); angle += 10f }
        assertEquals(150, dial.seconds)
    }

    @Test
    fun slowTurnsAddUp() {
        val dial = RestTimerMath.Dial(60)
        repeat(6) { i -> dial.turn(i * 2f, i * 2f + 2f) } // 12° in 2° steps
        assertEquals(62, dial.seconds)
    }

    @Test
    fun dialStaysInRange() {
        val low = RestTimerMath.Dial(3)
        low.turn(0f, -60f)
        assertEquals(1, low.seconds)
        val high = RestTimerMath.Dial(5990)
        high.turn(0f, 120f)
        assertEquals(5999, high.seconds)
    }

    @Test
    fun typedMinutesKeepTheSeconds() {
        val dial = RestTimerMath.Dial(95)
        assertEquals(12 * 60 + 35, dial.setMinutes(12))
        assertEquals(35, dial.setMinutes(0))
    }

    @Test
    fun hapticsEveryFiveSecondsAndStrongerOnTheMinute() {
        assertEquals(Haptic.NONE, RestTimerMath.hapticFor(61, 62))
        assertEquals(Haptic.TICK, RestTimerMath.hapticFor(64, 65))
        assertEquals(Haptic.TICK, RestTimerMath.hapticFor(66, 64))
        assertEquals(Haptic.MINUTE, RestTimerMath.hapticFor(59, 61))
        assertEquals(Haptic.MINUTE, RestTimerMath.hapticFor(61, 59))
        assertEquals(Haptic.NONE, RestTimerMath.hapticFor(30, 30))
    }
}
