package com.example.liftassistant.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.liftassistant.data.daos.CategoryDao
import com.example.liftassistant.data.daos.ExerciseDao
import com.example.liftassistant.data.daos.ProgressDao
import com.example.liftassistant.data.daos.RoutineSlotDao
import com.example.liftassistant.data.daos.WorkoutDao
import com.example.liftassistant.data.daos.WorkoutExerciseDao
import com.example.liftassistant.data.daos.WorkoutRoutineDao
import com.example.liftassistant.data.daos.WorkoutSetDao


@Database(
    entities = [
        Category::class,
        Exercise::class,
        ExerciseCategory::class,
        WorkoutRoutine::class,
        RoutineSlot::class,
        RoutineSlotCategory::class,
        Workout::class,
        WorkoutExercise::class,
        WorkoutSet::class
    ],
    version = 6,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class LiftAssistantDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutRoutineDao(): WorkoutRoutineDao
    abstract fun routineSlotDao(): RoutineSlotDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun workoutExerciseDao(): WorkoutExerciseDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var Instance: LiftAssistantDatabase? = null

        /** Categories every new install starts with. They are built in: locked against rename and delete. */
        val DEFAULT_CATEGORIES = listOf(
            "Push", "Pull", "Legs", "Core",
            "Chest", "Back", "Shoulders",
            "Biceps", "Triceps",
            "Quads", "Hamstrings", "Glutes", "Calves",
            "Abs", "Obliques",
            "Cardio", "Favorites"
        )

        /**
         * Seeds the default categories when the database is first created and turns on
         * foreign key enforcement every time it is opened. Seeding runs synchronously on the
         * creating connection, so the categories exist before the first query sees the database.
         */
        val CALLBACK = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                DEFAULT_CATEGORIES.forEach { name ->
                    db.execSQL("INSERT OR IGNORE INTO categories (name, isBuiltIn) VALUES (?, 1)", arrayOf(name))
                }
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.execSQL("PRAGMA foreign_keys = ON")
            }
        }

        fun getDatabase(context: Context): LiftAssistantDatabase {
            return Instance ?: synchronized(this) {
                Instance ?: Room.databaseBuilder(
                    context,
                    LiftAssistantDatabase::class.java,
                    "lift_assistant_database"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .addCallback(CALLBACK)
                    .build()
                    .also { Instance = it }
            }
        }
    }
}
