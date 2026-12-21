package com.example.liftassistant.domain.progress

import com.example.liftassistant.data.ProgressSet
import java.util.Date

/** One completed set as the progress screens show it. */
data class SessionSet(
    val weight: Float,
    val reps: Int,
    val isAmrap: Boolean = false
)

/**
 * The completed sets of one exercise in one finished workout. [sets] is never empty, in the order
 * they were done.
 */
data class ExerciseSession(
    val workoutId: Int,
    val workoutName: String,
    val date: Date,
    val sets: List<SessionSet>
) {
    /** The heaviest set's weight (for bodyweight exercises, the most added weight). */
    val topWeight: Float
        get() = sets.maxOf { it.weight }

    /** The most reps done at [topWeight]. */
    val repsAtTopWeight: Int
        get() = sets.filter { it.weight == topWeight }.maxOf { it.reps }

    /** Total weight × reps over sets with added weight, as the workout summary counts it. */
    val volume: Float
        get() = sets.filter { it.weight > 0f }.fold(0f) { total, set -> total + set.weight * set.reps }
}

/**
 * The most reps ever done at one weight (R-HI-5: "155 × 12"), and the first workout it was done in.
 * [isBeaten] is true when a heavier weight has been done for at least as many reps, so this row
 * is no longer a record worth chasing.
 */
data class RepRecord(
    val weight: Float,
    val reps: Int,
    val date: Date,
    val isBeaten: Boolean,
    /** The workout the record was set in, so tapping the row can open it for correction. */
    val workoutId: Int = 0
)

/** Pure functions behind the exercise progress screen. */
object ExerciseProgress {

    /**
     * Groups [sets] into one session per workout, keeping their order. The DAO returns the newest
     * workout first, so sessions come out newest first.
     */
    fun sessions(sets: List<ProgressSet>): List<ExerciseSession> {
        val byWorkout = LinkedHashMap<Int, MutableList<ProgressSet>>()
        sets.forEach { byWorkout.getOrPut(it.workoutId) { mutableListOf() }.add(it) }
        return byWorkout.map { (workoutId, workoutSets) ->
            val first = workoutSets.first()
            ExerciseSession(
                workoutId = workoutId,
                workoutName = first.workoutName,
                date = first.date,
                sets = workoutSets.map { SessionSet(it.weight, it.reps, it.isAmrap) }
            )
        }
    }

    /**
     * For every weight ever used, the most reps done at it, heaviest weight first. When the same
     * best was hit more than once, [RepRecord.date] and [RepRecord.workoutId] are the first time.
     */
    fun bestRepsByWeight(sessions: List<ExerciseSession>): List<RepRecord> {
        data class Best(val reps: Int, val date: Date, val workoutId: Int)

        val best = HashMap<Float, Best>()
        sessions.forEach { session ->
            session.sets.forEach { set ->
                val current = best[set.weight]
                if (current == null || set.reps > current.reps ||
                    (set.reps == current.reps && session.date < current.date)
                ) {
                    best[set.weight] = Best(set.reps, session.date, session.workoutId)
                }
            }
        }

        var mostRepsHeavier = 0
        return best.entries
            .sortedByDescending { it.key }
            .map { (weight, record) ->
                RepRecord(
                    weight = weight,
                    reps = record.reps,
                    date = record.date,
                    isBeaten = mostRepsHeavier >= record.reps,
                    workoutId = record.workoutId
                ).also { mostRepsHeavier = maxOf(mostRepsHeavier, record.reps) }
            }
    }
}
