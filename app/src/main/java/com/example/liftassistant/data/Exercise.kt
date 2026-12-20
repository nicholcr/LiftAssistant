package com.example.liftassistant.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date
import java.util.Locale

/**
 * An exercise. PR and latest weight are not stored here: they are computed from finished
 * workouts (see [ExerciseStats]).
 *
 * [nameKey] is the trimmed, lower-cased name and carries a unique index, so two active exercises
 * can't share a name (R-EX-7). The repository sets it on every write; callers can leave it null.
 * An archived exercise ([archivedAt] set) keeps its history but has no name key, which frees its
 * name for a new exercise, and it no longer appears in lists or pickers (R-EX-8).
 */
@Entity(
    tableName = "exercises",
    indices = [Index(value = ["nameKey"], unique = true)]
)
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val isBodyweight: Boolean = false,
    val nameKey: String? = null,
    val archivedAt: Date? = null,
    /** A PR the user typed in; it stands until a heavier set is done after [prOverrideAt]. */
    val prOverride: Float? = null,
    val prOverrideAt: Date? = null,
    /** A latest weight the user typed in; it stands until a workout ends after [latestOverrideAt]. */
    val latestOverride: Float? = null,
    val latestOverrideAt: Date? = null,
) {
    val isArchived: Boolean
        get() = archivedAt != null

    /** This exercise as it should be stored: trimmed name and a name key that matches it. */
    fun normalized(): Exercise {
        val trimmed = name.trim()
        return copy(name = trimmed, nameKey = if (isArchived) null else exerciseNameKey(trimmed))
    }
}

/** The key two exercise names clash on: surrounding spaces and case are ignored. */
fun exerciseNameKey(name: String): String = name.trim().lowercase(Locale.ROOT)
