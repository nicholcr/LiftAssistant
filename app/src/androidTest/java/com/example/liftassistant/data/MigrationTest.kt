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
            execSQL("INSERT INTO workout_exercises (id, workoutId, exerciseId, `order`, routineSlotId) VALUES (2, 1, 1, 1, 2)")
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
            // Version 1 required an exercise; placeholders (null) only exist from version 2.
            assertEquals(1, c.getInt(0))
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

    @Test
    fun migrateFromVersion3ComputesWhatV4Needs() {
        helper.createDatabase(dbName, 3).apply {
            execSQL("INSERT INTO categories (id, name) VALUES (1, 'Push')")
            execSQL("INSERT INTO exercises (id, name, isBodyweight, prWeight, latestWeight) VALUES (1, ' Bench ', 0, 185.0, 175.0)")
            execSQL("INSERT INTO exercises (id, name, isBodyweight, prWeight, latestWeight) VALUES (2, 'bench', 0, 0, 0)")
            execSQL("INSERT INTO exercises (id, name, isBodyweight, prWeight, latestWeight) VALUES (3, 'Pull-up', 1, 0, 0)")
            execSQL("INSERT INTO exercise_categories (exerciseId, categoryId) VALUES (1, 1)")
            execSQL("INSERT INTO workout_routines (id, name) VALUES (1, 'Upper')")
            execSQL("INSERT INTO routine_slots (id, routineId, `order`, setScheme, fixedExerciseId, categoryLabel, note) VALUES (1, 1, 0, '3x5', 1, NULL, NULL)")
            // A finished workout and one still in progress.
            execSQL("INSERT INTO workouts (id, name, date, endTime, routineUsedId) VALUES (1, 'Upper', 1000, 4600000, 1)")
            execSQL("INSERT INTO workouts (id, name, date, endTime, routineUsedId) VALUES (2, 'Upper', 9000000, NULL, 1)")
            execSQL("INSERT INTO workout_exercises (id, workoutId, exerciseId, `order`, routineSlotId) VALUES (1, 1, 1, 0, 1)")
            execSQL("INSERT INTO workout_exercises (id, workoutId, exerciseId, `order`, routineSlotId) VALUES (2, 1, 3, 1, NULL)")
            execSQL("INSERT INTO workout_exercises (id, workoutId, exerciseId, `order`, routineSlotId) VALUES (3, 2, 1, 0, 1)")
            // Logged, untouched planned set (reps but no weight), logged bodyweight, in progress.
            execSQL("INSERT INTO workout_sets (id, workoutExerciseId, `order`, reps, weight, isAmrap) VALUES (1, 1, 0, 5, 185.0, 0)")
            execSQL("INSERT INTO workout_sets (id, workoutExerciseId, `order`, reps, weight, isAmrap) VALUES (2, 1, 1, 5, 0, 0)")
            execSQL("INSERT INTO workout_sets (id, workoutExerciseId, `order`, reps, weight, isAmrap) VALUES (3, 2, 0, 8, 0, 0)")
            execSQL("INSERT INTO workout_sets (id, workoutExerciseId, `order`, reps, weight, isAmrap) VALUES (4, 3, 0, 5, 195.0, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 4, true, *ALL_MIGRATIONS)

        db.query("SELECT name, nameKey, archivedAt FROM exercises ORDER BY id").use { c ->
            val rows = buildList {
                while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1), c.isNull(2)))
            }
            assertEquals(
                listOf(
                    Triple("Bench", "bench", true),
                    Triple("bench (2)", "bench (2)", true),
                    Triple("Pull-up", "pull-up", true)
                ),
                rows
            )
        }
        db.query("SELECT COUNT(*) FROM exercise_categories").use { c ->
            c.moveToFirst()
            assertEquals(1, c.getInt(0))
        }
        db.query("SELECT id, completedAt FROM workout_sets ORDER BY id").use { c ->
            val completed = buildList {
                while (c.moveToNext()) add(c.getInt(0) to (if (c.isNull(1)) null else c.getLong(1)))
            }
            assertEquals(listOf(1 to 4600000L, 2 to null, 3 to 4600000L, 4 to null), completed)
        }
        db.query("SELECT id, setScheme FROM workout_exercises ORDER BY id").use { c ->
            val schemes = buildList { while (c.moveToNext()) add(c.getInt(0) to c.getString(1)) }
            assertEquals(listOf(1 to "3x5", 2 to null, 3 to null), schemes)
        }
        db.close()
    }

    @Test
    fun migrateFromVersion4LinksFlexibleSlotsToTags() {
        helper.createDatabase(dbName, 4).apply {
            execSQL("INSERT INTO categories (id, name) VALUES (1, 'Push')")
            execSQL("INSERT INTO categories (id, name) VALUES (2, 'Machine')")
            execSQL("INSERT INTO categories (id, name) VALUES (3, 'Pressing')") // a renamed default
            execSQL("INSERT INTO exercises (id, name, isBodyweight, nameKey, archivedAt) VALUES (1, 'Bench', 0, 'bench', NULL)")
            execSQL("INSERT INTO workout_routines (id, name) VALUES (1, 'Upper')")
            execSQL("INSERT INTO routine_slots (id, routineId, `order`, setScheme, fixedExerciseId, categoryLabel, note) VALUES (1, 1, 0, '3x5', 1, NULL, NULL)")
            execSQL("INSERT INTO routine_slots (id, routineId, `order`, setScheme, fixedExerciseId, categoryLabel, note) VALUES (2, 1, 1, '3x8', NULL, ' push ', 'any press')")
            execSQL("INSERT INTO routine_slots (id, routineId, `order`, setScheme, fixedExerciseId, categoryLabel, note) VALUES (3, 1, 2, '3x8', NULL, 'Push accessory', NULL)")
            execSQL("INSERT INTO workouts (id, name, date, endTime, routineUsedId) VALUES (1, 'Upper', 1000, NULL, 1)")
            execSQL("INSERT INTO workout_exercises (id, workoutId, exerciseId, `order`, routineSlotId, setScheme) VALUES (1, 1, NULL, 0, 2, NULL)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 5, true, *ALL_MIGRATIONS)

        db.query("SELECT name, isBuiltIn FROM categories ORDER BY id").use { c ->
            val rows = buildList { while (c.moveToNext()) add(c.getString(0) to c.getInt(1)) }
            assertEquals(listOf("Push" to 1, "Machine" to 0, "Pressing" to 0), rows)
        }
        db.query("SELECT id, name, note FROM routine_slots ORDER BY id").use { c ->
            val rows = buildList { while (c.moveToNext()) add(Triple(c.getInt(0), c.getString(1), c.getString(2))) }
            assertEquals(
                listOf(Triple(1, null, null), Triple(2, "push", "any press"), Triple(3, "Push accessory", null)),
                rows
            )
        }
        db.query("SELECT slotId, categoryId FROM routine_slot_categories").use { c ->
            val rows = buildList { while (c.moveToNext()) add(c.getInt(0) to c.getInt(1)) }
            // ' push ' and 'Push accessory' both name Push; nothing names Machine.
            assertEquals(setOf(2 to 1, 3 to 1), rows.toSet())
        }
        db.query("SELECT routineSlotId FROM workout_exercises WHERE id = 1").use { c ->
            c.moveToFirst()
            assertEquals(2, c.getInt(0))
        }
        db.close()
    }

    @Test
    fun migrateFromVersion5AddsEmptyStatOverrides() {
        helper.createDatabase(dbName, 5).apply {
            execSQL("INSERT INTO exercises (id, name, isBodyweight, nameKey, archivedAt) VALUES (1, 'Bench', 0, 'bench', NULL)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 6, true, *ALL_MIGRATIONS)

        db.query("SELECT name, prOverride, prOverrideAt, latestOverride, latestOverrideAt FROM exercises").use { c ->
            c.moveToFirst()
            assertEquals("Bench", c.getString(0))
            assertEquals(listOf(true, true, true, true), (1..4).map { c.isNull(it) })
        }
        db.close()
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
