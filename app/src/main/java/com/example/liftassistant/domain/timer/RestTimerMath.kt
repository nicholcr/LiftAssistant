package com.example.liftassistant.domain.timer

import kotlin.math.ceil
import kotlin.math.floor

/** Rules for the rest timer and its radial dial (requirements §6.3). */
object RestTimerMath {
    const val MIN_SECONDS = 1
    const val MAX_SECONDS = 99 * 60 + 59
    const val DEFAULT_SECONDS = 90
    /** One full turn of the dial is a minute, like a clock's second hand. */
    const val DEGREES_PER_SECOND = 6f
    private const val EPSILON = 1e-3f

    fun clamp(seconds: Int): Int = seconds.coerceIn(MIN_SECONDS, MAX_SECONDS)

    /** Whole seconds left until [endAtMillis], rounded up so the display reaches 0:00 at the end. */
    fun remainingSeconds(endAtMillis: Long, nowMillis: Long): Int =
        ceil((endAtMillis - nowMillis).coerceAtLeast(0) / 1000.0).toInt()

    /** "1:30", "12:05". */
    fun format(totalSeconds: Int): String = "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)

    /** The smallest turn from [fromDegrees] to [toDegrees], in (-180, 180]; clockwise is positive. */
    fun angleDelta(fromDegrees: Float, toDegrees: Float): Float {
        var delta = (toDegrees - fromDegrees) % 360f
        if (delta > 180f) delta -= 360f
        if (delta <= -180f) delta += 360f
        return delta
    }

    enum class Haptic { NONE, TICK, MINUTE }

    /** A tick every 5 seconds crossed, a stronger one at each whole minute. */
    fun hapticFor(from: Int, to: Int): Haptic {
        if (from == to) return Haptic.NONE
        val range = if (to > from) (from + 1)..to else to until from
        return when {
            range.any { it % 60 == 0 } -> Haptic.MINUTE
            range.any { it % 5 == 0 } -> Haptic.TICK
            else -> Haptic.NONE
        }
    }

    /**
     * Turns drags on the dial into seconds. Keeps the fraction of a second left over between drag
     * events, so slow turns still add up, and stops at the range ends.
     */
    class Dial(initialSeconds: Int) {
        var seconds: Int = clamp(initialSeconds)
            private set
        private var leftover = 0f

        /** Moves the dial from one finger angle to another and returns the new seconds. */
        fun turn(fromDegrees: Float, toDegrees: Float): Int {
            val exact = leftover + angleDelta(fromDegrees, toDegrees) / DEGREES_PER_SECOND
            // A small tolerance so float rounding (10° = 1.6666… s) can't lose a second over a turn.
            val whole = if (exact >= 0f) floor(exact + EPSILON).toInt() else -floor(-exact + EPSILON).toInt()
            leftover = exact - whole
            val next = clamp(seconds + whole)
            if (next != seconds + whole) leftover = 0f
            seconds = next
            return seconds
        }

        /** Sets whole minutes typed in the centre, keeping the seconds. */
        fun setMinutes(minutes: Int): Int {
            seconds = clamp(minutes.coerceIn(0, 99) * 60 + seconds % 60)
            leftover = 0f
            return seconds
        }
    }
}
