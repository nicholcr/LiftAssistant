package com.example.liftassistant

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.android.tools.screenshot.PreviewTest
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.ui.components.ConfirmDeleteDialog
import com.example.liftassistant.ui.home.HomeBody
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.workout.AddExerciseDialog
import com.example.liftassistant.ui.workout.UnresolvedSlotItem
import com.example.liftassistant.ui.workout.UnresolvedSlotCard

/* Shared components and dialogs, light and dark (see ScreenScreenshots.kt for how to record). */

private val pickerExercises = listOf(
    ExerciseWithCategories(Exercise(1, "Bench Press"), listOf(Category(1, "Chest"), Category(4, "Push"))),
    ExerciseWithCategories(Exercise(2, "Incline Dumbbell Press"), listOf(Category(1, "Chest"), Category(4, "Push"))),
    ExerciseWithCategories(Exercise(3, "Cable Fly"), listOf(Category(1, "Chest"))),
    ExerciseWithCategories(Exercise(4, "Dips", isBodyweight = true), listOf(Category(1, "Chest"), Category(5, "Triceps"))),
)

@Composable
private fun Backdrop(content: @Composable () -> Unit) = LiftAssistantTheme {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
}

@PreviewTest
@PhonePreviews
@Composable
fun HistoryEmptyScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.tab_history), canNavigateBack = false) }
        ) { padding ->
            HomeBody(workoutList = emptyList(), onWorkoutClick = {}, onStartWorkout = {}, contentPadding = padding)
        }
    }
}

@PreviewTest
@PhonePreviews
@Composable
fun AddExerciseDialogScreenshot() = Backdrop {
    AddExerciseDialog(exerciseList = pickerExercises, onExerciseSelected = {}, onQuickAdd = {}, onDismiss = {})
}

@PreviewTest
@PhonePreviews
@Composable
fun DeleteDialogScreenshot() = Backdrop {
    ConfirmDeleteDialog(
        title = stringResource(R.string.delete_workout),
        message = stringResource(R.string.delete_workout_confirmation, "Upper A"),
        onConfirm = {},
        onDismiss = {}
    )
}

@PreviewTest
@PhonePreviews
@Composable
fun FlexibleSlotCardScreenshot() = Backdrop {
    Box(Modifier.padding(Spacing.small)) {
        UnresolvedSlotCard(
            unresolvedSlot = UnresolvedSlotItem(
                routineSlot = RoutineSlot(
                    id = 1, routineId = 1, order = 2, setScheme = "3x10-15",
                    name = "Chest accessory", note = "Something with a stretch"
                ),
                tags = listOf("Chest"),
                availableExercises = pickerExercises
            ),
            onExerciseSelected = {}
        )
    }
}
