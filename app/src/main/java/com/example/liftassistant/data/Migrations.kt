package com.example.liftassistant.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.Locale

/*
 * Database migrations. To change the schema:
 * 1. Bump `version` in LiftAssistantDatabase.
 * 2. Add a MIGRATION_X_Y below and list it in ALL_MIGRATIONS.
 * 3. Build once so Room exports app/schemas/<version>.json, and commit that file.
 * 4. Add a case to the migration test in androidTest.
 *
 * SQLite can add columns with ALTER TABLE, but dropping or changing one means creating a new
 * table, copying the rows, dropping the old table and renaming the new one (see MIGRATION_1_2).
 */

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
    CREATE TABLE `workout_exercises_new` (
        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        `workoutId` INTEGER NOT NULL,
        `exerciseId` INTEGER,
        `order` INTEGER NOT NULL,
        `routineSlotId` INTEGER,
        FOREIGN KEY(`workoutId`) REFERENCES `workouts`(`id`) ON DELETE CASCADE,
        FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON DELETE RESTRICT,
        FOREIGN KEY(`routineSlotId`) REFERENCES `routine_slots`(`id`) ON DELETE SET NULL
    )
""")
        db.execSQL("""
    INSERT INTO `workout_exercises_new` 
    SELECT `id`, `workoutId`, `exerciseId`, `order`, `routineSlotId` 
    FROM `workout_exercises`
""")
        db.execSQL("DROP TABLE `workout_exercises`")
        db.execSQL("ALTER TABLE `workout_exercises_new` RENAME TO `workout_exercises`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_exercises_workoutId` ON `workout_exercises` (`workoutId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_exercises_exerciseId` ON `workout_exercises` (`exerciseId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_exercises_routineSlotId` ON `workout_exercises` (`routineSlotId`)")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_workout_sets_workoutExerciseId` ON `workout_sets` (`workoutExerciseId`)"
        )
    }
}

/**
 * Schema v4:
 * - exercises: PR and latest weight are no longer stored (they are computed from finished
 *   workouts). New `nameKey` (unique, trimmed lower-case name; null when archived) and
 *   `archivedAt`. Existing names are trimmed, and names that clash get " (2)", " (3)"... added
 *   so the unique index can be built.
 * - workout_sets: new `completedAt`, `targetReps`, `targetRepsMax`. Sets in finished workouts
 *   that were filled in (reps, and a weight unless bodyweight) are marked completed at the
 *   workout's end time. Rep targets are left empty for old sets.
 * - workout_exercises: new `setScheme`, copied from the routine slot for finished workouts.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE `exercises_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `isBodyweight` INTEGER NOT NULL, `nameKey` TEXT, " +
                "`archivedAt` INTEGER)"
        )
        db.execSQL(
            "INSERT INTO `exercises_new` (`id`, `name`, `isBodyweight`) " +
                "SELECT `id`, `name`, `isBodyweight` FROM `exercises`"
        )
        db.execSQL("DROP TABLE `exercises`")
        db.execSQL("ALTER TABLE `exercises_new` RENAME TO `exercises`")
        fillExerciseNameKeys(db)
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_exercises_nameKey` ON `exercises` (`nameKey`)")

        db.execSQL("ALTER TABLE `workout_sets` ADD COLUMN `completedAt` INTEGER")
        db.execSQL("ALTER TABLE `workout_sets` ADD COLUMN `targetReps` INTEGER")
        db.execSQL("ALTER TABLE `workout_sets` ADD COLUMN `targetRepsMax` INTEGER")
        db.execSQL(
            """
            UPDATE `workout_sets` SET `completedAt` = (
                SELECT w.`endTime` FROM `workout_exercises` we
                INNER JOIN `workouts` w ON we.`workoutId` = w.`id`
                WHERE we.`id` = `workout_sets`.`workoutExerciseId`
            )
            WHERE `reps` > 0 AND `workoutExerciseId` IN (
                SELECT we.`id` FROM `workout_exercises` we
                INNER JOIN `workouts` w ON we.`workoutId` = w.`id`
                INNER JOIN `exercises` e ON we.`exerciseId` = e.`id`
                WHERE w.`endTime` IS NOT NULL
                    AND (e.`isBodyweight` = 1 OR `workout_sets`.`weight` != 0)
            )
            """
        )

        db.execSQL("ALTER TABLE `workout_exercises` ADD COLUMN `setScheme` TEXT")
        db.execSQL(
            """
            UPDATE `workout_exercises` SET `setScheme` = (
                SELECT rs.`setScheme` FROM `routine_slots` rs WHERE rs.`id` = `workout_exercises`.`routineSlotId`
            )
            WHERE `routineSlotId` IS NOT NULL
                AND `workoutId` IN (SELECT `id` FROM `workouts` WHERE `endTime` IS NOT NULL)
            """
        )
    }

    /** Trims names and fills `nameKey`, renaming clashes so every key is unique. */
    private fun fillExerciseNameKeys(db: SupportSQLiteDatabase) {
        val rows = mutableListOf<Pair<Int, String>>()
        db.query("SELECT `id`, `name` FROM `exercises` ORDER BY `id`").use { cursor ->
            while (cursor.moveToNext()) rows += cursor.getInt(0) to cursor.getString(1)
        }
        val taken = mutableSetOf<String>()
        rows.forEach { (id, rawName) ->
            val base = rawName.trim()
            var name = base
            var suffix = 2
            while (!taken.add(exerciseNameKey(name))) {
                name = "$base (${suffix++})"
            }
            db.execSQL(
                "UPDATE `exercises` SET `name` = ?, `nameKey` = ? WHERE `id` = ?",
                arrayOf<Any>(name, exerciseNameKey(name), id)
            )
        }
    }
}

/**
 * Schema v5 (tags, section 5.1):
 * - categories: new `isBuiltIn`, set for the default tags that still have their default name.
 * - routine_slots: `categoryLabel` becomes `name` (the flexible slot's display name).
 * - routine_slot_categories: new join table of flexible slots and their tags. Each flexible slot
 *   is linked to the tags its old label names (see linkSlotsToTags). A label that names no tag
 *   keeps its name and gets no tags (its picker shows every exercise).
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `categories` ADD COLUMN `isBuiltIn` INTEGER NOT NULL DEFAULT 0")
        val defaults = LiftAssistantDatabase.DEFAULT_CATEGORIES
        db.execSQL(
            "UPDATE `categories` SET `isBuiltIn` = 1 WHERE `name` IN (${defaults.joinToString { "?" }})",
            defaults.toTypedArray()
        )

        db.execSQL(
            "CREATE TABLE `routine_slots_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`routineId` INTEGER NOT NULL, `order` INTEGER NOT NULL, `setScheme` TEXT NOT NULL, " +
                "`fixedExerciseId` INTEGER, `name` TEXT, `note` TEXT, " +
                "FOREIGN KEY(`routineId`) REFERENCES `workout_routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`fixedExerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )"
        )
        db.execSQL(
            "INSERT INTO `routine_slots_new` (`id`, `routineId`, `order`, `setScheme`, `fixedExerciseId`, `name`, `note`) " +
                "SELECT `id`, `routineId`, `order`, `setScheme`, `fixedExerciseId`, " +
                "CASE WHEN `fixedExerciseId` IS NULL THEN TRIM(`categoryLabel`) END, `note` FROM `routine_slots`"
        )
        db.execSQL("DROP TABLE `routine_slots`")
        db.execSQL("ALTER TABLE `routine_slots_new` RENAME TO `routine_slots`")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `routine_slot_categories` (`slotId` INTEGER NOT NULL, " +
                "`categoryId` INTEGER NOT NULL, PRIMARY KEY(`slotId`, `categoryId`), " +
                "FOREIGN KEY(`slotId`) REFERENCES `routine_slots`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_routine_slot_categories_categoryId` " +
                "ON `routine_slot_categories` (`categoryId`)"
        )
        linkSlotsToTags(db)
    }
}

/** Links each flexible slot to the tags its old label names (see [tagIdsNamedBy]). */
private fun linkSlotsToTags(db: SupportSQLiteDatabase) {
    val tags = mutableMapOf<Int, String>()
    db.query("SELECT `id`, `name` FROM `categories`").use { c ->
        while (c.moveToNext()) tags[c.getInt(0)] = c.getString(1)
    }
    val slots = mutableListOf<Pair<Int, String>>()
    db.query("SELECT `id`, `name` FROM `routine_slots` WHERE `fixedExerciseId` IS NULL AND `name` IS NOT NULL").use { c ->
        while (c.moveToNext()) slots += c.getInt(0) to c.getString(1)
    }
    slots.forEach { (slotId, label) ->
        tagIdsNamedBy(label, tags).forEach { tagId ->
            db.execSQL(
                "INSERT OR IGNORE INTO `routine_slot_categories` (`slotId`, `categoryId`) VALUES (?, ?)",
                arrayOf<Any>(slotId, tagId)
            )
        }
    }
}

/**
 * The ids of the [tags] (id to name) that an old flexible-slot label names. A tag matches when
 * the whole label or any word in it is the tag's name, ignoring case and a plural "s":
 * "Pull accessory" names Pull, "Bicep accessory" names Biceps, "Quad Exercise" names Quads.
 */
internal fun tagIdsNamedBy(label: String, tags: Map<Int, String>): Set<Int> {
    fun key(text: String) = text.trim().lowercase(Locale.ROOT).removeSuffix("s")
    val keys = (label.split(Regex("[^\\p{L}\\p{N}]+")) + label)
        .map(::key)
        .filter { it.isNotEmpty() }
        .toSet()
    return tags.filterValues { key(it) in keys }.keys
}

/**
 * Schema v6: exercises get manual PR and latest-weight overrides, each with the time it was set
 * (see ExerciseStats). All null, so nothing changes until the user sets one.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `prOverride` REAL")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `prOverrideAt` INTEGER")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `latestOverride` REAL")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `latestOverrideAt` INTEGER")
    }
}

val ALL_MIGRATIONS: Array<Migration> = arrayOf(
    MIGRATION_1_2,
    MIGRATION_2_3,
    MIGRATION_3_4,
    MIGRATION_4_5,
    MIGRATION_5_6
)
