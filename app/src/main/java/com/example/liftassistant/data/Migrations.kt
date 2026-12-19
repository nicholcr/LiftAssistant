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

val ALL_MIGRATIONS: Array<Migration> = arrayOf(
    MIGRATION_1_2,
    MIGRATION_2_3
)
