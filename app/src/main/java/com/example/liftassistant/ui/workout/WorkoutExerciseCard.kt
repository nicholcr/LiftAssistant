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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.liftassistant.R
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.domain.workout.Direction
import com.example.liftassistant.domain.workout.ExerciseCardRules
import com.example.liftassistant.domain.workout.Recommendation
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import com.example.liftassistant.ui.theme.extendedColors

@Composable
internal fun WorkoutExerciseCard(
    exerciseItem: WorkoutExerciseItem,
    onAddSet: () -> Unit,
    onUpdateSet: (WorkoutSet) -> Unit,
    onToggleComplete: (WorkoutSet) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    dragHandle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onReplace: () -> Unit = {},
    onRemove: () -> Unit = {}
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            ExerciseCardHeader(
                exerciseItem = exerciseItem,
                dragHandle = dragHandle,
                onReplace = onReplace,
                onRemove = onRemove
            )
            HorizontalDivider()
            ExerciseCardSetRows(
                exerciseItem = exerciseItem,
                onUpdateSet = onUpdateSet,
                onToggleComplete = onToggleComplete,
                onDeleteSet = onDeleteSet
            )
            HorizontalDivider()
            ExerciseCardFooter(onAddSet = onAddSet)
        }
    }
}

/** Name and PR on top; set scheme and the recommendation below (§6.1). */
@Composable
private fun ExerciseCardHeader(
    exerciseItem: WorkoutExerciseItem,
    dragHandle: @Composable () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(dimensionResource(R.dimen.padding_medium)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = exerciseItem.exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                exerciseItem.stats?.let { stats ->
                    Text(
                        text = stringResource(R.string.card_pr, ExerciseCardRules.formatWeight(stats.prWeight)),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_medium)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                exerciseItem.setScheme?.let { scheme ->
                    Text(
                        text = scheme,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                exerciseItem.recommendation?.let { RecommendationLabel(it) }
            }
        }
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.exercise_options)
                )
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.replace_exercise)) },
                    onClick = { showMenu = false; onReplace() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.remove_exercise)) },
                    onClick = { showMenu = false; onRemove() }
                )
            }
        }
        dragHandle()
    }
}

/** P-CARD-3: icon, word and color together, with the sets it is based on. */
@Composable
private fun RecommendationLabel(recommendation: Recommendation, modifier: Modifier = Modifier) {
    val isAssisted = recommendation.referenceWeight < 0f
    val (symbol, textRes, color) = when (recommendation.direction) {
        Direction.INCREASE -> Triple(
            "▲",
            if (isAssisted) R.string.recommend_less_assistance else R.string.recommend_increase,
            MaterialTheme.extendedColors.success
        )
        Direction.STAY -> Triple("●", R.string.recommend_stay, MaterialTheme.colorScheme.onSurfaceVariant)
        Direction.DECREASE -> Triple(
            "▼",
            if (isAssisted) R.string.recommend_more_assistance else R.string.recommend_decrease,
            MaterialTheme.colorScheme.error
        )
    }
    Text(
        text = "$symbol ${stringResource(textRes)}  " + stringResource(
            R.string.recommend_basis,
            ExerciseCardRules.formatWeight(recommendation.referenceWeight),
            recommendation.reps.joinToString(", ")
        ),
        style = MaterialTheme.typography.bodySmall,
        color = color,
        modifier = modifier
    )
}

private val SetColumnWidth = 28.dp
private val LastTimeColumnWidth = 68.dp
private val CompleteColumnWidth = 52.dp
private val DeleteColumnWidth = 32.dp

@Composable
private fun ExerciseCardSetRows(
    exerciseItem: WorkoutExerciseItem,
    onUpdateSet: (WorkoutSet) -> Unit,
    onToggleComplete: (WorkoutSet) -> Unit,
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
            val headerStyle = MaterialTheme.typography.labelSmall
            val headerColor = MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dimensionResource(R.dimen.padding_medium)),
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small)),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(stringResource(R.string.set_header), style = headerStyle, color = headerColor, modifier = Modifier.width(SetColumnWidth))
                Text(stringResource(R.string.last_time_header), style = headerStyle, color = headerColor, modifier = Modifier.width(LastTimeColumnWidth))
                Text(
                    text = stringResource(
                        if (exerciseItem.exercise.isBodyweight) R.string.bodyweight_weight_header else R.string.weight_header
                    ),
                    style = headerStyle,
                    color = headerColor,
                    modifier = Modifier.weight(1f)
                )
                Text(stringResource(R.string.reps_header), style = headerStyle, color = headerColor, modifier = Modifier.weight(0.8f))
                Text(
                    text = stringResource(R.string.mark_complete_header),
                    style = headerStyle,
                    color = headerColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(CompleteColumnWidth)
                )
                Spacer(modifier = Modifier.width(DeleteColumnWidth))
            }
            exerciseItem.sets.forEachIndexed { index, set ->
                SetRow(
                    setNumber = index + 1,
                    workoutSet = set,
                    lastTime = exerciseItem.lastTime.getOrNull(index),
                    isBodyweight = exerciseItem.exercise.isBodyweight,
                    isNewPr = exerciseItem.isNewPr(set),
                    onUpdateSet = onUpdateSet,
                    onToggleComplete = onToggleComplete,
                    onDeleteSet = onDeleteSet
                )
            }
        }
    }
}

/** Text for a weight field: blank for 0 (shown as "BW" on bodyweight exercises). */
private fun weightFieldText(weight: Float): String =
    if (weight == 0f) "" else ExerciseCardRules.formatWeight(weight)

/** The typed weight, or null while the text isn't a number yet (such as a lone "-"). */
private fun parseWeight(text: String): Float? = if (text.isBlank()) 0f else text.toFloatOrNull()

private fun parseReps(text: String): Int? = if (text.isBlank()) 0 else text.toIntOrNull()?.takeIf { it >= 0 }

@Composable
private fun SetRow(
    setNumber: Int,
    workoutSet: WorkoutSet,
    lastTime: WorkoutSet?,
    isBodyweight: Boolean,
    isNewPr: Boolean,
    onUpdateSet: (WorkoutSet) -> Unit,
    onToggleComplete: (WorkoutSet) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    modifier: Modifier = Modifier
) {
    var weightText by rememberSaveable(workoutSet.id) { mutableStateOf(weightFieldText(workoutSet.weight)) }
    var repsText by rememberSaveable(workoutSet.id) {
        mutableStateOf(if (workoutSet.reps > 0) workoutSet.reps.toString() else "")
    }
    var weightFocused by remember { mutableStateOf(false) }
    var repsFocused by remember { mutableStateOf(false) }
    // Follow changes made elsewhere (pre-filled weights), but never while the field is being typed
    // in: its own saves come back a moment later and would undo newer keystrokes.
    LaunchedEffect(workoutSet.weight, weightFocused) {
        if (!weightFocused && parseWeight(weightText) != workoutSet.weight) weightText = weightFieldText(workoutSet.weight)
    }
    LaunchedEffect(workoutSet.reps, repsFocused) {
        if (!repsFocused && parseReps(repsText) != workoutSet.reps) repsText = if (workoutSet.reps > 0) workoutSet.reps.toString() else ""
    }

    /** The set with what is typed now, or null while a field doesn't parse. */
    fun typed(weight: String = weightText, reps: String = repsText): WorkoutSet? {
        val w = parseWeight(weight) ?: return null
        val r = parseReps(reps) ?: return null
        return workoutSet.copy(weight = w, reps = r)
    }
    fun save(weight: String = weightText, reps: String = repsText) {
        val updated = typed(weight, reps) ?: return
        if (updated.weight != workoutSet.weight || updated.reps != workoutSet.reps) onUpdateSet(updated)
    }

    val current = typed() ?: workoutSet
    val canComplete = workoutSet.isCompleted || current.isFilledIn(isBodyweight)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = dimensionResource(R.dimen.padding_medium),
                vertical = 2.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
    ) {
        Column(modifier = Modifier.width(SetColumnWidth)) {
            Text(
                text = if (workoutSet.isAmrap) "$setNumber+" else "$setNumber",
                style = MaterialTheme.typography.bodyMedium
            )
            if (isNewPr) {
                Text(
                    text = stringResource(R.string.pr_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Text(
            text = lastTime?.let {
                stringResource(
                    R.string.last_time_value,
                    if (isBodyweight && it.weight == 0f) stringResource(R.string.bodyweight_short)
                    else ExerciseCardRules.formatWeight(it.weight),
                    it.reps
                )
            }.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(LastTimeColumnWidth)
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isBodyweight) {
                Text(
                    text = "±",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .clickable(onClickLabel = stringResource(R.string.toggle_assistance)) {
                            val flipped = if (weightText.startsWith("-")) weightText.drop(1)
                            else if (weightText.isBlank()) "-" else "-$weightText"
                            weightText = flipped
                            save(weight = flipped)
                        }
                        .padding(end = 4.dp)
                )
            }
            SetField(
                value = weightText,
                onValueChange = { weightText = it; save(weight = it) },
                keyboardType = KeyboardType.Decimal,
                placeholder = if (isBodyweight) stringResource(R.string.bodyweight_short) else null,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { weightFocused = it.isFocused }
            )
        }
        SetField(
            value = repsText,
            onValueChange = { repsText = it; save(reps = it) },
            keyboardType = KeyboardType.Number,
            modifier = Modifier
                .weight(0.8f)
                .onFocusChanged { repsFocused = it.isFocused }
        )
        Box(modifier = Modifier.width(CompleteColumnWidth), contentAlignment = Alignment.Center) {
            FilledIconToggleButton(
                checked = workoutSet.isCompleted,
                onCheckedChange = { onToggleComplete(current) },
                enabled = canComplete,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(
                        if (workoutSet.isCompleted) R.string.mark_not_complete else R.string.mark_complete
                    )
                )
            }
        }
        IconButton(
            onClick = { onDeleteSet(workoutSet) },
            modifier = Modifier.size(DeleteColumnWidth)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.delete_set),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SetField(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    placeholder: String? = null
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier.height(35.dp),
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
                if (value.isEmpty() && placeholder != null) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                innerTextField()
            }
        }
    )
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
                exercise = Exercise(id = 1, name = "Bench Press"),
                stats = ExerciseStats(exerciseId = 1, prWeight = 185f, latestWeight = 175f),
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
            onToggleComplete = {},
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
                exercise = Exercise(id = 1, name = "Squat"),
                stats = ExerciseStats(exerciseId = 1, prWeight = 225f, latestWeight = 215f),
                sets = emptyList(),
                setScheme = "2x5, 1x5+"
            ),
            onAddSet = {},
            onUpdateSet = {},
            onToggleComplete = {},
            onDeleteSet = {},
            dragHandle = {}
        )
    }
}
