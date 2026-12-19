package com.example.liftassistant.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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

val ALL_MIGRATIONS: Array<Migration> = arrayOf(
    MIGRATION_1_2,
    MIGRATION_2_3,
    MIGRATION_3_4
)
