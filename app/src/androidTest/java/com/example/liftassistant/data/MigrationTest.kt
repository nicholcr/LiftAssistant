package com.example.liftassistant.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs every migration against the schemas exported in app/schemas and checks that a real-shaped
 * workout survives. Add a case here whenever a migration is added.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val dbName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        LiftAssistantDatabase::class.java
    )

    @Test
    fun migrateFromVersion1KeepsWorkoutData() {
        helper.createDatabase(dbName, 1).apply {
            execSQL("INSERT INTO categories (id, name) VALUES (1, 'Push')")
            execSQL("INSERT INTO exercises (id, name, isBodyweight, prWeight, latestWeight) VALUES (1, 'Bench', 0, 185.0, 175.0)")
            execSQL("INSERT INTO exercise_categories (exerciseId, categoryId) VALUES (1, 1)")
            execSQL("INSERT INTO workout_routines (id, name) VALUES (1, 'Upper')")
            execSQL("INSERT INTO routine_slots (id, routineId, `order`, setScheme, fixedExerciseId, categoryLabel, note) VALUES (1, 1, 0, '3x5', 1, NULL, NULL)")
            execSQL("INSERT INTO routine_slots (id, routineId, `order`, setScheme, fixedExerciseId, categoryLabel, note) VALUES (2, 1, 1, '3x8-12', NULL, 'Push', 'any press')")
            execSQL("INSERT INTO workouts (id, name, date, endTime, routineUsedId) VALUES (1, 'Upper', 1000, 4600000, 1)")
            execSQL("INSERT INTO workout_exercises (id, workoutId, exerciseId, `order`, routineSlotId) VALUES (1, 1, 1, 0, 1)")
            execSQL("INSERT INTO workout_exercises (id, workoutId, exerciseId, `order`, routineSlotId) VALUES (2, 1, NULL, 1, 2)")
            execSQL("INSERT INTO workout_sets (id, workoutExerciseId, `order`, reps, weight, isAmrap) VALUES (1, 1, 0, 5, 185.0, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 3, true, *ALL_MIGRATIONS)

        db.query("SELECT exerciseId, routineSlotId FROM workout_exercises ORDER BY id").use { c ->
            assertEquals(2, c.count)
            c.moveToFirst()
            assertEquals(1, c.getInt(0))
            assertEquals(1, c.getInt(1))
            c.moveToNext()
            assertEquals(true, c.isNull(0))
            assertEquals(2, c.getInt(1))
        }
        db.query("SELECT reps, weight FROM workout_sets WHERE workoutExerciseId = 1").use { c ->
            c.moveToFirst()
            assertEquals(5, c.getInt(0))
            assertEquals(185.0f, c.getFloat(1))
        }
        db.close()
    }

    @Test
    fun migrateFromVersion2() {
        helper.createDatabase(dbName, 2).close()
        helper.runMigrationsAndValidate(dbName, 3, true, *ALL_MIGRATIONS).close()
    }

    /** Opens the migrated file with Room itself, which checks it against the current entities. */
    @Test
    fun roomOpensAMigratedDatabase() {
        helper.createDatabase(dbName, 1).close()
        Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            LiftAssistantDatabase::class.java,
            dbName
        )
            .addMigrations(*ALL_MIGRATIONS)
            .build()
            .apply {
                openHelper.writableDatabase
                close()
            }
    }
}
