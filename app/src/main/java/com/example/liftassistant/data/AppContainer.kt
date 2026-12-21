package com.example.liftassistant.data

import com.example.liftassistant.settings.AppSettings
import android.content.Context
import com.example.liftassistant.timer.RestTimer
import com.example.liftassistant.data.repos.CategoryRepository
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.OfflineCategoryRepository
import com.example.liftassistant.data.repos.OfflineExerciseRepository
import com.example.liftassistant.data.repos.OfflineRoutineSlotRepository
import com.example.liftassistant.data.repos.OfflineWorkoutExerciseRepository
import com.example.liftassistant.data.repos.OfflineWorkoutRepository
import com.example.liftassistant.data.repos.OfflineWorkoutRoutineRepository
import com.example.liftassistant.data.repos.OfflineWorkoutSetRepository
import com.example.liftassistant.data.repos.OfflineProgressRepository
import com.example.liftassistant.data.repos.ProgressRepository
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.WorkoutRepository
import com.example.liftassistant.data.repos.WorkoutRoutineRepository
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.TransactionRunner
import com.example.liftassistant.domain.exercise.RenameCategory
import com.example.liftassistant.domain.exercise.DeleteCategory
import com.example.liftassistant.domain.exercise.DeleteExercise
import com.example.liftassistant.domain.exercise.OverrideStats
import com.example.liftassistant.domain.exercise.SaveExercise
import com.example.liftassistant.domain.routine.SaveRoutine
import com.example.liftassistant.domain.workout.DeleteSet
import com.example.liftassistant.domain.workout.ReplaceWorkoutExercise
import com.example.liftassistant.domain.workout.EndWorkout
import com.example.liftassistant.domain.workout.QuickAddExercise
import com.example.liftassistant.domain.workout.ReorderWorkoutExercises
import com.example.liftassistant.domain.workout.ResolveFlexibleSlot
import com.example.liftassistant.domain.workout.StartWorkout
import com.example.liftassistant.domain.workout.UpdateWorkoutDetails

interface AppContainer {
    val restTimer: RestTimer
    val settings: AppSettings
    val workoutReminder: com.example.liftassistant.reminder.WorkoutReminder
    val categoryRepository: CategoryRepository
    val exerciseRepository: ExerciseRepository
    val workoutRepository: WorkoutRepository
    val workoutRoutineRepository: WorkoutRoutineRepository
    val routineSlotRepository: RoutineSlotRepository
    val workoutExerciseRepository: WorkoutExerciseRepository
    val workoutSetRepository: WorkoutSetRepository
    val progressRepository: ProgressRepository

    val startWorkout: StartWorkout
    val resolveFlexibleSlot: ResolveFlexibleSlot
    val quickAddExercise: QuickAddExercise
    val deleteSet: DeleteSet
    val replaceWorkoutExercise: ReplaceWorkoutExercise
    val reorderWorkoutExercises: ReorderWorkoutExercises
    val saveRoutine: SaveRoutine
    val saveExercise: SaveExercise
    val overrideStats: OverrideStats
    val deleteExercise: DeleteExercise
    val renameCategory: RenameCategory
    val deleteCategory: DeleteCategory
    val endWorkout: EndWorkout
    val updateWorkoutDetails: UpdateWorkoutDetails
}

class AppDataContainer(private val context: Context) : AppContainer {
    override val restTimer by lazy { RestTimer(context) }
    override val settings by lazy { AppSettings(context) }
    override val workoutReminder by lazy { com.example.liftassistant.reminder.WorkoutReminder(context) }
    private val transactionRunner: TransactionRunner by lazy {
        RoomTransactionRunner(LiftAssistantDatabase.getDatabase(context))
    }

    override val categoryRepository: CategoryRepository by lazy {
        OfflineCategoryRepository(LiftAssistantDatabase.getDatabase(context).categoryDao())
    }
    override val exerciseRepository: ExerciseRepository by lazy {
        OfflineExerciseRepository(LiftAssistantDatabase.getDatabase(context).exerciseDao())
    }
    override val workoutRepository: WorkoutRepository by lazy {
        OfflineWorkoutRepository(LiftAssistantDatabase.getDatabase(context).workoutDao())
    }
    override val workoutRoutineRepository: WorkoutRoutineRepository by lazy {
        OfflineWorkoutRoutineRepository(LiftAssistantDatabase.getDatabase(context).workoutRoutineDao())
    }
    override val routineSlotRepository: RoutineSlotRepository by lazy {
        OfflineRoutineSlotRepository(LiftAssistantDatabase.getDatabase(context).routineSlotDao())
    }
    override val workoutExerciseRepository: WorkoutExerciseRepository by lazy {
        OfflineWorkoutExerciseRepository(LiftAssistantDatabase.getDatabase(context).workoutExerciseDao())
    }
    override val workoutSetRepository: WorkoutSetRepository by lazy {
        OfflineWorkoutSetRepository(LiftAssistantDatabase.getDatabase(context).workoutSetDao())
    }
    override val progressRepository: ProgressRepository by lazy {
        OfflineProgressRepository(LiftAssistantDatabase.getDatabase(context).progressDao())
    }

    override val startWorkout by lazy {
        StartWorkout(
            workoutRepository,
            workoutRoutineRepository,
            routineSlotRepository,
            workoutExerciseRepository,
            workoutSetRepository,
            transactionRunner
        )
    }
    override val resolveFlexibleSlot by lazy {
        ResolveFlexibleSlot(workoutExerciseRepository, workoutSetRepository, transactionRunner)
    }
    override val quickAddExercise by lazy {
        QuickAddExercise(exerciseRepository, workoutExerciseRepository, transactionRunner)
    }
    override val deleteSet by lazy { DeleteSet(workoutSetRepository, transactionRunner) }
    override val replaceWorkoutExercise by lazy {
        ReplaceWorkoutExercise(workoutExerciseRepository, workoutSetRepository, transactionRunner)
    }
    override val reorderWorkoutExercises by lazy {
        ReorderWorkoutExercises(workoutExerciseRepository, transactionRunner)
    }
    override val saveRoutine by lazy {
        SaveRoutine(
            workoutRoutineRepository,
            routineSlotRepository,
            workoutRepository,
            workoutExerciseRepository,
            workoutSetRepository,
            exerciseRepository,
            transactionRunner
        )
    }
    override val saveExercise by lazy { SaveExercise(exerciseRepository, transactionRunner) }
    override val overrideStats by lazy { OverrideStats(exerciseRepository, transactionRunner) }
    override val deleteExercise by lazy { DeleteExercise(exerciseRepository, routineSlotRepository, transactionRunner) }
    override val updateWorkoutDetails by lazy { UpdateWorkoutDetails(workoutRepository) }
    override val endWorkout by lazy {
        EndWorkout(
            workoutRepository,
            workoutExerciseRepository,
            workoutSetRepository,
            exerciseRepository,
            routineSlotRepository,
            transactionRunner
        )
    }
    override val renameCategory by lazy {
        RenameCategory(categoryRepository, transactionRunner)
    }
    override val deleteCategory by lazy {
        DeleteCategory(categoryRepository, routineSlotRepository, transactionRunner)
    }
}
