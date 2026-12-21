package com.example.liftassistant.ui

import android.app.Application
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.liftassistant.LiftAssistantApplication
import com.example.liftassistant.ui.exercise.ExerciseFormViewModel
import com.example.liftassistant.ui.exercise.ExerciseProgressViewModel
import com.example.liftassistant.ui.progress.ProgressViewModel
import com.example.liftassistant.ui.exercise.ExerciseListViewModel
import com.example.liftassistant.ui.home.HomeViewModel
import com.example.liftassistant.ui.settings.SettingsViewModel
import com.example.liftassistant.ui.workout.PerformWorkoutViewModel
import com.example.liftassistant.ui.workout.WorkoutSummaryViewModel
import com.example.liftassistant.ui.workout_routine.WorkoutRoutineListViewModel
import com.example.liftassistant.ui.workout_routine.WorkoutRoutineViewModel
import com.example.liftassistant.ui.workout_routine.RoutineFormViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {

        // Settings
        initializer {
            SettingsViewModel(liftAssistantApplication().container.settings)
        }

        // Home
        initializer {
            HomeViewModel(
                liftAssistantApplication().container.workoutRepository,
                liftAssistantApplication().container.workoutRoutineRepository
            )
        }

        // Exercise
        initializer {
            ExerciseListViewModel(
                liftAssistantApplication().container.exerciseRepository,
                liftAssistantApplication().container.categoryRepository,
                liftAssistantApplication().container.deleteExercise
            )
        }
        initializer {
            ExerciseFormViewModel(
                liftAssistantApplication().container.exerciseRepository,
                liftAssistantApplication().container.categoryRepository,
                liftAssistantApplication().container.saveExercise,
                liftAssistantApplication().container.overrideStats,
                liftAssistantApplication().container.renameCategory,
                liftAssistantApplication().container.deleteCategory,
                this.createSavedStateHandle()
            )
        }

        initializer {
            ExerciseProgressViewModel(
                liftAssistantApplication().container.exerciseRepository,
                liftAssistantApplication().container.progressRepository,
                this.createSavedStateHandle()
            )
        }

        // Progress
        initializer {
            ProgressViewModel(liftAssistantApplication().container.progressRepository)
        }
        initializer {
            com.example.liftassistant.ui.progress.LongWorkoutsViewModel(
                liftAssistantApplication().container.progressRepository,
                liftAssistantApplication().container.workoutRepository
            )
        }

        // Workout Routine
        initializer {
            WorkoutRoutineListViewModel(
                liftAssistantApplication().container.workoutRoutineRepository
            )
        }
        initializer {
            WorkoutRoutineViewModel(
                liftAssistantApplication().container.workoutRoutineRepository,
                liftAssistantApplication().container.routineSlotRepository,
                liftAssistantApplication().container.exerciseRepository,
                this.createSavedStateHandle()
            )
        }
        initializer {
            RoutineFormViewModel(
                liftAssistantApplication().container.workoutRoutineRepository,
                liftAssistantApplication().container.routineSlotRepository,
                liftAssistantApplication().container.exerciseRepository,
                liftAssistantApplication().container.categoryRepository,
                liftAssistantApplication().container.saveRoutine,
                this.createSavedStateHandle()
            )
        }

        // Workout
        initializer {
            PerformWorkoutViewModel(
                liftAssistantApplication().container.workoutRepository,
                liftAssistantApplication().container.workoutExerciseRepository,
                liftAssistantApplication().container.workoutSetRepository,
                liftAssistantApplication().container.exerciseRepository,
                liftAssistantApplication().container.startWorkout,
                liftAssistantApplication().container.resolveFlexibleSlot,
                liftAssistantApplication().container.quickAddExercise,
                liftAssistantApplication().container.deleteSet,
                liftAssistantApplication().container.replaceWorkoutExercise,
                liftAssistantApplication().container.reorderWorkoutExercises,
                liftAssistantApplication().container.endWorkout,
                liftAssistantApplication().container.updateWorkoutDetails,
                this.createSavedStateHandle(),
                onLiveSetCompleted = {
                    val container = liftAssistantApplication().container
                    if (container.settings.settings.value.autoStartRestTimer) container.restTimer.start()
                }
            )
        }
        initializer {
            WorkoutSummaryViewModel(
                liftAssistantApplication().container.workoutRepository,
                liftAssistantApplication().container.workoutExerciseRepository,
                liftAssistantApplication().container.progressRepository,
                this.createSavedStateHandle()
            )
        }
    }
}

/**
 * Extension function to queries for [Application] object and returns an instance of
 * [LiftAssistantApplication].
 */
fun CreationExtras.liftAssistantApplication(): LiftAssistantApplication =
    (this[AndroidViewModelFactory.APPLICATION_KEY] as LiftAssistantApplication)