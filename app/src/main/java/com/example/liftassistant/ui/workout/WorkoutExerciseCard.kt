@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.example.liftassistant.ui.workout

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.key
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.example.liftassistant.ui.theme.tabularNumbers
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.domain.workout.Direction
import com.example.liftassistant.domain.workout.ExerciseCardRules
import com.example.liftassistant.domain.workout.Recommendation
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import com.example.liftassistant.ui.theme.extendedColors

/** Each set row is at least this tall, so its fields and ✓ are comfortable mid-workout. */
private val SetRowHeight = 52.dp
private val SetColumnWidth = 32.dp
private val LastTimeColumnWidth = 64.dp
private val CompleteColumnWidth = 48.dp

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
    onRemove: () -> Unit = {},
    onViewHistory: () -> Unit = {}
) {
    val containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column {
            ExerciseCardHeader(
                exerciseItem = exerciseItem,
                dragHandle = dragHandle,
                onReplace = onReplace,
                onRemove = onRemove,
                onViewHistory = onViewHistory
            )
            ExerciseCardSetRows(
                exerciseItem = exerciseItem,
                rowColor = containerColor,
                onUpdateSet = onUpdateSet,
                onToggleComplete = onToggleComplete,
                onDeleteSet = onDeleteSet
            )
            ExerciseCardFooter(onAddSet = onAddSet)
        }
    }
}

/**
 * Name with the menu and drag handle; set scheme and PR below it; the recommendation on its own
 * line (§6.1), since it is the one thing to read before the first set.
 */
@Composable
private fun ExerciseCardHeader(
    exerciseItem: WorkoutExerciseItem,
    dragHandle: @Composable () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    onViewHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Spacing.medium, end = Spacing.extraSmall, top = Spacing.extraSmall)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = exerciseItem.exercise.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.exercise_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.view_history)) },
                        leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                        onClick = { showMenu = false; onViewHistory() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.replace_exercise)) },
                        leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
                        onClick = { showMenu = false; onReplace() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.remove_exercise)) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                        onClick = { showMenu = false; onRemove() }
                    )
                }
            }
            Box(
                modifier = Modifier.size(Spacing.minTouchTarget),
                contentAlignment = Alignment.Center
            ) { dragHandle() }
        }
        val scheme = exerciseItem.setScheme
        val stats = exerciseItem.stats
        if (scheme != null || stats != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = Spacing.medium)
            ) {
                scheme?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (scheme != null && stats != null) {
                    Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                stats?.let {
                    Text(
                        text = stringResource(R.string.card_pr, ExerciseCardRules.formatWeight(it.prWeight)),
                        style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        exerciseItem.recommendation?.let {
            RecommendationLabel(
                recommendation = it,
                modifier = Modifier.padding(top = Spacing.small, end = Spacing.medium)
            )
        }
    }
}

/** P-CARD-3: icon, word and color together, with the sets it is based on. */
@Composable
private fun RecommendationLabel(recommendation: Recommendation, modifier: Modifier = Modifier) {
    val isAssisted = recommendation.referenceWeight < 0f
    val (icon, textRes, color) = when (recommendation.direction) {
        Direction.INCREASE -> Triple(
            Icons.AutoMirrored.Filled.TrendingUp,
            if (isAssisted) R.string.recommend_less_assistance else R.string.recommend_increase,
            MaterialTheme.extendedColors.success
        )
        Direction.STAY -> Triple(
            Icons.AutoMirrored.Filled.TrendingFlat,
            R.string.recommend_stay,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        Direction.DECREASE -> Triple(
            Icons.AutoMirrored.Filled.TrendingDown,
            if (isAssisted) R.string.recommend_more_assistance else R.string.recommend_decrease,
            MaterialTheme.colorScheme.error
        )
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.labelLarge,
            color = color
        )
        Text(
            text = stringResource(
                R.string.recommend_basis,
                ExerciseCardRules.formatWeight(recommendation.referenceWeight),
                recommendation.reps.joinToString(", ")
            ),
            style = MaterialTheme.typography.bodySmall.tabularNumbers(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExerciseCardSetRows(
    exerciseItem: WorkoutExerciseItem,
    rowColor: Color,
    onUpdateSet: (WorkoutSet) -> Unit,
    onToggleComplete: (WorkoutSet) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(top = Spacing.small)) {
        if (exerciseItem.sets.isEmpty()) {
            Text(
                text = stringResource(R.string.no_sets_logged),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = Spacing.medium,
                    vertical = Spacing.small
                )
            )
        } else {
            val headerStyle = MaterialTheme.typography.labelSmall
            val headerColor = MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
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
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.reps_header),
                    style = headerStyle,
                    color = headerColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(0.8f)
                )
                Text(
                    text = stringResource(R.string.mark_complete_header),
                    style = headerStyle,
                    color = headerColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(CompleteColumnWidth)
                )
            }
            exerciseItem.sets.forEachIndexed { index, set ->
                // Keyed by id so a row's swipe and text state never pass to the row that moves up.
                key(set.id) {
                    SwipeToDeleteRow(
                        rowColor = rowColor,
                        onDelete = { onDeleteSet(set) }
                    ) {
                        SetRow(
                            setNumber = index + 1,
                            workoutSet = set,
                            lastTime = exerciseItem.lastTime.getOrNull(index),
                            isBodyweight = exerciseItem.exercise.isBodyweight,
                            isNewPr = exerciseItem.isNewPr(set),
                            onUpdateSet = onUpdateSet,
                            onToggleComplete = onToggleComplete
                        )
                    }
                }
            }
        }
    }
}

/** Swiping a set row to the start deletes it; the screen offers Undo. */
@Composable
private fun SwipeToDeleteRow(
    rowColor: Color,
    onDelete: () -> Unit,
    content: @Composable () -> Unit
) {
    val state = rememberSwipeToDismissBoxState()
    val haptics = LocalHapticFeedback.current
    val deleteLabel = stringResource(R.string.delete_set)
    SwipeToDismissBox(
        state = state,
        // Swiping isn't available to screen readers, so offer the same as an action.
        modifier = Modifier.semantics {
            customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
        },
        enableDismissFromStartToEnd = false,
        onDismiss = {
            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            onDelete()
        },
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = Spacing.large),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        Box(modifier = Modifier.background(rowColor)) { content() }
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
    val completed = workoutSet.isCompleted
    val tint by animateColorAsState(
        targetValue = if (completed) MaterialTheme.extendedColors.successContainer else Color.Transparent,
        label = "setRowTint"
    )
    val contentColor = if (completed) MaterialTheme.extendedColors.onSuccessContainer else MaterialTheme.colorScheme.onSurface
    val haptics = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SetRowHeight)
            .background(tint)
            .padding(horizontal = Spacing.medium, vertical = Spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small)
    ) {
        Column(modifier = Modifier.width(SetColumnWidth)) {
            Text(
                text = if (workoutSet.isAmrap) "$setNumber+" else "$setNumber",
                style = MaterialTheme.typography.titleLarge,
                color = contentColor
            )
            // The badge pops in the moment a set beats the PR (P-CARD-6).
            AnimatedVisibility(
                visible = isNewPr,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)) + fadeIn(),
                exit = fadeOut()
            ) {
                Text(
                    text = stringResource(R.string.pr_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.extendedColors.onRecord,
                    modifier = Modifier
                        .background(MaterialTheme.extendedColors.record, MaterialTheme.shapes.extraSmall)
                        .padding(horizontal = 4.dp)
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
            style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
            color = if (completed) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(LastTimeColumnWidth)
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isBodyweight) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 24.dp, height = SetFieldHeight)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClickLabel = stringResource(R.string.toggle_assistance)) {
                            val flipped = if (weightText.startsWith("-")) weightText.drop(1)
                            else if (weightText.isBlank()) "-" else "-$weightText"
                            weightText = flipped
                            save(weight = flipped)
                        }
                ) {
                    Text(text = "±", style = MaterialTheme.typography.titleLarge, color = contentColor)
                }
            }
            SetField(
                value = weightText,
                onValueChange = { weightText = it; save(weight = it) },
                keyboardType = KeyboardType.Decimal,
                completed = completed,
                contentColor = contentColor,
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
            completed = completed,
            contentColor = contentColor,
            modifier = Modifier
                .weight(0.8f)
                .onFocusChanged { repsFocused = it.isFocused }
        )
        Box(modifier = Modifier.width(CompleteColumnWidth), contentAlignment = Alignment.Center) {
            FilledIconToggleButton(
                checked = completed,
                onCheckedChange = { checked ->
                    haptics.performHapticFeedback(
                        if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                    )
                    onToggleComplete(current)
                },
                enabled = canComplete,
                colors = IconButtonDefaults.filledIconToggleButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.extendedColors.success,
                    checkedContentColor = MaterialTheme.extendedColors.onSuccess
                ),
                modifier = Modifier.size(Spacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(
                        if (completed) R.string.mark_not_complete else R.string.mark_complete
                    )
                )
            }
        }
    }
}

private val SetFieldHeight = 44.dp

/** A number field: big tabular digits, centred, on a filled pill; flat once the set is complete. */
@Composable
private fun SetField(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    completed: Boolean,
    contentColor: Color,
    modifier: Modifier = Modifier,
    placeholder: String? = null
) {
    val textStyle = MaterialTheme.typography.titleLarge.copy(
        color = contentColor,
        textAlign = TextAlign.Center
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier.height(SetFieldHeight),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        color = if (completed) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small
                    )
                    .padding(horizontal = Spacing.small),
                contentAlignment = Alignment.Center
            ) {
                if (value.isEmpty() && placeholder != null) {
                    Text(
                        text = placeholder,
                        style = textStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            .padding(horizontal = Spacing.small, vertical = Spacing.extraSmall)
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null
        )
        Text(
            text = stringResource(R.string.add_set),
            modifier = Modifier.padding(start = Spacing.small)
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
