package com.example.liftassistant

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.android.tools.screenshot.PreviewTest
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.domain.exercise.DeleteCategory
import com.example.liftassistant.ui.components.SaveButton
import com.example.liftassistant.ui.exercise.ExerciseForm
import com.example.liftassistant.ui.exercise.ExerciseFormState
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import com.example.liftassistant.ui.workout_routine.RoutineForm
import com.example.liftassistant.ui.workout_routine.RoutineFormState
import com.example.liftassistant.ui.workout_routine.RoutineSlotFormState
import com.example.liftassistant.ui.workout_routine.SlotType

/* The exercise form and the routine editor, light and dark (see ScreenScreenshots.kt). */

private val tags = listOf("Chest", "Back", "Legs", "Shoulders", "Biceps", "Triceps", "Push", "Pull")
    .mapIndexed { i, name -> Category(i + 1, name, isBuiltIn = true) }

@PreviewTest
@PhonePreviews
@Composable
fun ExerciseFormScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.edit_exercise), canNavigateBack = true, actions = { SaveButton(enabled = true, onClick = {}) }) }
        ) { padding ->
            ExerciseForm(
                formState = ExerciseFormState(
                    name = "Bench Press",
                    selectedCategories = listOf(tags[0], tags[6]),
                    canOverrideStats = true,
                    prText = "195",
                    latestText = "185",
                    isValid = true
                ),
                availableCategories = tags,
                onFormStateChange = {},
                onAddCategory = {},
                onDeleteCategory = { _, _ -> DeleteCategory.Result.Deleted },
                onRenameCategory = { _, _ -> },
                onGetExerciseCount = { 0 },
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@PreviewTest
@PhonePreviews
@Composable
fun RoutineFormScreenshot() = RoutineFormSample(expandedOrder = 0)

/** A routine exercise whose three sets all share an 8–12 range. */
@PreviewTest
@PhonePreviews
@Composable
fun RoutineFormRepRangeScreenshot() = RoutineFormSample(expandedOrder = 1)

@Composable
private fun RoutineFormSample(expandedOrder: Int) {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.edit_routine), canNavigateBack = true, actions = { SaveButton(enabled = true, onClick = {}) }) },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {},
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.add_exercise)) }
                )
            }
        ) { padding ->
            RoutineForm(
                formState = RoutineFormState(
                    name = "Upper A",
                    slots = listOf(
                        RoutineSlotFormState(order = 0, setScheme = "2x5, 1x5+", fixedExercise = Exercise(1, "Bench Press"), isValid = true),
                        RoutineSlotFormState(order = 1, setScheme = "3x8-12", fixedExercise = Exercise(2, "Lat Pulldown"), note = "Pause at the bottom", isValid = true),
                        RoutineSlotFormState(order = 2, setScheme = "3x8-12", fixedExercise = Exercise(3, "Overhead Press"), isValid = true),
                        RoutineSlotFormState(order = 3, setScheme = "2x12-15", slotType = SlotType.Flexible, name = "Arms", tags = listOf(tags[4], tags[5]), isValid = true),
                    ),
                    isValid = true
                ),
                availableExercises = emptyList(),
                availableTags = tags,
                onNameChange = {},
                onSlotUpdate = { _, _ -> },
                onSlotRemove = {},
                onSlotReorder = { _, _ -> },
                contentPadding = padding,
                modifier = Modifier.fillMaxSize(),
                initiallyExpandedOrder = expandedOrder
            )
        }
    }
}
