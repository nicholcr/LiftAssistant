@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.example.liftassistant.ui.workout

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.liftassistant.R
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.ui.theme.LiftAssistantTheme

@Composable
internal fun WorkoutExerciseCard(
    exerciseItem: WorkoutExerciseItem,
    onAddSet: () -> Unit,
    onUpdateSet: (WorkoutSet) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    dragHandle: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            ExerciseCardHeader(
                exerciseItem = exerciseItem,
                dragHandle = dragHandle
            )
            HorizontalDivider()
            ExerciseCardSetRows(
                exerciseItem = exerciseItem,
                onUpdateSet = onUpdateSet,
                onDeleteSet = onDeleteSet
            )
            HorizontalDivider()
            ExerciseCardFooter(onAddSet = onAddSet)
        }
    }
}

@Composable
private fun ExerciseCardHeader(
    exerciseItem: WorkoutExerciseItem,
    dragHandle: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(dimensionResource(R.dimen.padding_medium)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exerciseItem.exercise.name,
                style = MaterialTheme.typography.titleMedium
            )
            exerciseItem.setScheme?.let { scheme ->
                Text(
                    text = scheme,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(
                    dimensionResource(R.dimen.padding_medium)
                )
            ) {
                if (exerciseItem.exercise.prWeight > 0f) {
                    Text(
                        text = stringResource(
                            R.string.pr_weight_value,
                            exerciseItem.exercise.prWeight
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (exerciseItem.exercise.latestWeight > 0f) {
                    Text(
                        text = stringResource(
                            R.string.latest_weight_value,
                            exerciseItem.exercise.latestWeight
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        dragHandle()
    }
}

@Composable
private fun ExerciseCardSetRows(
    exerciseItem: WorkoutExerciseItem,
    onUpdateSet: (WorkoutSet) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(
            vertical = dimensionResource(R.dimen.padding_small)
        )
    ) {
        if (exerciseItem.sets.isEmpty()) {
            Text(
                text = stringResource(R.string.no_sets_logged),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = dimensionResource(R.dimen.padding_medium),
                    vertical = dimensionResource(R.dimen.padding_small)
                )
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dimensionResource(R.dimen.padding_medium)),
                horizontalArrangement = Arrangement.spacedBy(
                    dimensionResource(R.dimen.padding_small)
                )
            ) {
                Text(
                    text = stringResource(R.string.set_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(32.dp)
                )
                Text(
                    text = stringResource(R.string.weight_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.reps_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(48.dp))
            }
            exerciseItem.sets.forEachIndexed { index, set ->
                SetRow(
                    setNumber = index + 1,
                    workoutSet = set,
                    onUpdateSet = onUpdateSet,
                    onDeleteSet = onDeleteSet
                )
            }
        }
    }
}

@Composable
private fun SetRow(
    setNumber: Int,
    workoutSet: WorkoutSet,
    onUpdateSet: (WorkoutSet) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLogged = workoutSet.weight > 0f && workoutSet.reps > 0
    var weightText by rememberSaveable(workoutSet.id) {
        mutableStateOf(
            if (workoutSet.weight > 0f) workoutSet.weight.toString() else ""
        )
    }
    var repsText by rememberSaveable(workoutSet.id) {
        mutableStateOf(
            if (workoutSet.reps > 0) workoutSet.reps.toString() else ""
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = dimensionResource(R.dimen.padding_medium),
                vertical = 4.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
    ) {
        Text(
            text = if (workoutSet.isAmrap) "$setNumber+" else "$setNumber",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(32.dp)
        )
        BasicTextField(
            value = weightText,
            onValueChange = { weightText = it },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier
                .weight(1f)
                .height(35.dp)
                .onFocusChanged { focusState ->
                    if (!focusState.isFocused) {
                        val newWeight = weightText.toFloatOrNull() ?: 0f
                        if (newWeight != workoutSet.weight) {
                            onUpdateSet(workoutSet.copy(weight = newWeight))
                        }
                    }
                },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = MaterialTheme.shapes.extraSmall
                        )
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    innerTextField()
                }
            }
        )
        BasicTextField(
            value = repsText,
            onValueChange = { repsText = it },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier
                .weight(1f)
                .height(35.dp)
                .onFocusChanged { focusState ->
                    if (!focusState.isFocused) {
                        val newReps = repsText.toIntOrNull() ?: 0
                        if (newReps != workoutSet.reps) {
                            onUpdateSet(workoutSet.copy(reps = newReps))
                        }
                    }
                },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = MaterialTheme.shapes.extraSmall
                        )
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    innerTextField()
                }
            }
        )
        if (isLogged) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.set_logged),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(24.dp)
                    .clickable { onDeleteSet(workoutSet) }
            )
        } else {
            IconButton(onClick = { onDeleteSet(workoutSet) }) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.delete_set),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExerciseCardFooter(
    onAddSet: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextButton(
        onClick = onAddSet,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = dimensionResource(R.dimen.padding_small))
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null
        )
        Text(
            text = stringResource(R.string.add_set),
            modifier = Modifier.padding(start = dimensionResource(R.dimen.padding_small))
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WorkoutExerciseCardPreview() {
    LiftAssistantTheme {
        WorkoutExerciseCard(
            exerciseItem = WorkoutExerciseItem(
                workoutExercise = WorkoutExercise(
                    id = 1,
                    workoutId = 1,
                    exerciseId = 1,
                    order = 0
                ),
                exercise = Exercise(
                    id = 1,
                    name = "Bench Press",
                    prWeight = 185f,
                    latestWeight = 175f
                ),
                sets = listOf(
                    WorkoutSet(
                        id = 1,
                        workoutExerciseId = 1,
                        order = 0,
                        reps = 5,
                        weight = 175f
                    ),
                    WorkoutSet(
                        id = 2,
                        workoutExerciseId = 1,
                        order = 1,
                        reps = 5,
                        weight = 175f
                    ),
                    WorkoutSet(
                        id = 3,
                        workoutExerciseId = 1,
                        order = 2,
                        reps = 0,
                        weight = 0f,
                        isAmrap = true
                    )
                ),
                setScheme = "2x5, 1x5+"
            ),
            onAddSet = {},
            onUpdateSet = {},
            onDeleteSet = {},
            dragHandle = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WorkoutExerciseCardEmptyPreview() {
    LiftAssistantTheme {
        WorkoutExerciseCard(
            exerciseItem = WorkoutExerciseItem(
                workoutExercise = WorkoutExercise(
                    id = 1,
                    workoutId = 1,
                    exerciseId = 1,
                    order = 0
                ),
                exercise = Exercise(
                    id = 1,
                    name = "Squat",
                    prWeight = 225f,
                    latestWeight = 215f
                ),
                sets = emptyList(),
                setScheme = "2x5, 1x5+"
            ),
            onAddSet = {},
            onUpdateSet = {},
            onDeleteSet = {},
            dragHandle = {}
        )
    }
}
