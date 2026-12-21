@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.workout

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.filled.EmojiEvents
import com.example.liftassistant.domain.progress.PrEvent
import com.example.liftassistant.ui.exercise.formatWeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.draw.alpha
import com.example.liftassistant.ui.components.StatTile
import com.example.liftassistant.ui.theme.extendedColors
import com.example.liftassistant.ui.theme.tabularNumbers
import java.text.DateFormat
import java.text.NumberFormat
import kotlin.math.roundToInt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.components.ConfirmDeleteDialog
import com.example.liftassistant.domain.workout.ExerciseCardRules
import com.example.liftassistant.ui.formatDuration
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WorkoutSummaryDestination : NavigationDestination {
    override val route = "workout_summary"
    override val titleRes = R.string.workout_summary_title
    const val workoutIdArg = "workoutId"
    val routeWithArgs = "$route/{$workoutIdArg}"

    /**
     * The same screen opened from an exercise's history, registered under the Exercises tab so
     * that tab stays selected and Back returns to the exercise.
     */
    const val exerciseTabRoute = "exercise_workout_summary"
    val exerciseTabRouteWithArgs = "$exerciseTabRoute/{$workoutIdArg}"

    /** The same screen opened from an exercise page reached through the Progress tab. */
    const val progressTabRoute = "progress_workout_summary"
    val progressTabRouteWithArgs = "$progressTabRoute/{$workoutIdArg}"
}

@Composable
fun WorkoutSummaryScreen(
    navigateBack: () -> Unit,
    onNavigateUp: () -> Unit,
    navigateToEditWorkout: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutSummaryViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val uiState by viewModel.uiState.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LiftAssistantTopAppBar(
                title = uiState.workout?.name
                    ?: stringResource(WorkoutSummaryDestination.titleRes),
                canNavigateBack = true,
                scrollBehavior = scrollBehavior,
                navigateUp = onNavigateUp,
                actions = {
                    uiState.workout?.let { workout ->
                        IconButton(onClick = { navigateToEditWorkout(workout.id) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.edit_workout)
                            )
                        }
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete_workout)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            WorkoutSummaryContent(
                uiState = uiState,
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (showDeleteDialog) {
        DeleteWorkoutDialog(
            workoutName = uiState.workout?.name ?: "",
            onConfirm = {
                viewModel.deleteWorkout { navigateBack() }
                showDeleteDialog = false
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
internal fun WorkoutSummaryContent(
    uiState: WorkoutSummaryUiState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.listGap),
        modifier = modifier.padding(horizontal = Spacing.screenMargin)
    ) {
        item {
            WorkoutSummaryHeader(uiState = uiState)
        }
        if (uiState.newPrs.isNotEmpty()) {
            item(key = "new_prs") {
                SummaryPrPanel(prs = uiState.newPrs)
            }
        }
        items(
            items = uiState.exerciseItems,
            key = { it.workoutExercise.id }
        ) { exerciseItem ->
            WorkoutSummaryExerciseCard(exerciseItem = exerciseItem)
        }
        if (uiState.exerciseItems.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.no_exercises_logged),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.medium)
                )
            }
        }
        item { Spacer(Modifier.height(Spacing.medium)) }
    }
}

/** When it was, then the three numbers that sum it up: how long, how many sets, how much lifted. */
@Composable
private fun WorkoutSummaryHeader(
    uiState: WorkoutSummaryUiState,
    modifier: Modifier = Modifier
) {
    val workout = uiState.workout
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Spacing.small, bottom = Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium)
    ) {
        workout?.date?.let { date ->
            Text(
                text = formatDate(date),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            StatTile(
                value = workout?.duration?.let(::formatDuration) ?: stringResource(R.string.not_logged),
                label = stringResource(R.string.workout_duration),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = uiState.completedSetCount.toString(),
                label = stringResource(R.string.summary_sets),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = NumberFormat.getIntegerInstance().format(uiState.volume.roundToInt()),
                label = stringResource(R.string.summary_volume),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** The PRs this workout set, in the record color: "Bench Press   165 lb × 5 / was 155 lb" (R-PG-16). */
@Composable
private fun SummaryPrPanel(prs: List<PrEvent>, modifier: Modifier = Modifier) {
    val record = MaterialTheme.extendedColors.record
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, record, MaterialTheme.shapes.large)
            .padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.EmojiEvents, contentDescription = null, tint = record)
            Text(
                text = stringResource(R.string.new_prs_title),
                style = MaterialTheme.typography.titleMedium,
                color = record,
                modifier = Modifier.padding(start = Spacing.small)
            )
        }
        prs.forEach { pr ->
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = pr.exerciseName,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(
                            R.string.progress_pr_set,
                            formatWeight(pr.weight, pr.isBodyweight),
                            pr.reps
                        ),
                        style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                        color = record
                    )
                    Text(
                        text = stringResource(R.string.previous_pr_any, formatWeight(pr.previousBest, pr.isBodyweight)),
                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkoutSummaryExerciseCard(
    exerciseItem: WorkoutSummaryExerciseItem,
    modifier: Modifier = Modifier
) {
    val completed = exerciseItem.sets.filter { it.isCompleted }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Column(modifier = Modifier.padding(Spacing.medium)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = exerciseItem.exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                completed.maxOfOrNull { it.weight }?.takeIf { it != 0f }?.let { top ->
                    Text(
                        text = stringResource(R.string.summary_top_set, ExerciseCardRules.formatWeight(top)),
                        style = MaterialTheme.typography.labelLarge.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (exerciseItem.sets.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_sets_logged),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Spacing.small)
                )
            } else {
                Column(
                    modifier = Modifier.padding(top = Spacing.small),
                    verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)
                ) {
                    exerciseItem.sets.forEachIndexed { index, set ->
                        SummarySetRow(
                            setNumber = index + 1,
                            workoutSet = set,
                            isBodyweight = exerciseItem.exercise.isBodyweight
                        )
                    }
                }
            }
        }
    }
}

/** "1   185 lb × 12"; sets that weren't completed are faded, since they don't count. */
@Composable
private fun SummarySetRow(
    setNumber: Int,
    workoutSet: WorkoutSet,
    isBodyweight: Boolean,
    modifier: Modifier = Modifier
) {
    val alpha = if (workoutSet.isCompleted) 1f else 0.45f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(alpha),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (workoutSet.isAmrap) "$setNumber+" else "$setNumber",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp)
        )
        val weight = when {
            isBodyweight && workoutSet.weight == 0f -> stringResource(R.string.bodyweight_short)
            workoutSet.weight == 0f -> stringResource(R.string.not_logged)
            else -> stringResource(R.string.weight_value, ExerciseCardRules.formatWeight(workoutSet.weight))
        }
        val reps = if (workoutSet.reps > 0) workoutSet.reps.toString() else stringResource(R.string.not_logged)
        Text(
            text = "$weight × $reps",
            style = MaterialTheme.typography.bodyLarge.tabularNumbers(),
            modifier = Modifier.weight(1f)
        )
        if (workoutSet.isCompleted) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.set_completed),
                tint = MaterialTheme.extendedColors.success,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DeleteWorkoutDialog(
    workoutName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    ConfirmDeleteDialog(
        title = stringResource(R.string.delete_workout),
        message = stringResource(R.string.delete_workout_confirmation, workoutName),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

/** "Sunday, Dec 21, 2026 · 6:05 PM". */
private fun formatDate(date: Date): String =
    SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(date) + " · " +
        DateFormat.getTimeInstance(DateFormat.SHORT).format(date)

@Preview(showBackground = true)
@Composable
private fun WorkoutSummaryScreenPreview() {
    LiftAssistantTheme {
        WorkoutSummaryContent(
            uiState = WorkoutSummaryUiState(
                workout = Workout(
                    id = 1,
                    name = "Upper A — Mon Apr 7",
                    date = Date(),
                    endTime = Date(Date().time + 3_600_000L)
                ),
                exerciseItems = listOf(
                    WorkoutSummaryExerciseItem(
                        workoutExercise = WorkoutExercise(
                            id = 1,
                            workoutId = 1,
                            exerciseId = 1,
                            order = 0
                        ),
                        exercise = Exercise(
                            id = 1,
                            name = "Bench Press"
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
                                reps = 8,
                                weight = 175f,
                                isAmrap = true
                            )
                        )
                    ),
                    WorkoutSummaryExerciseItem(
                        workoutExercise = WorkoutExercise(
                            id = 2,
                            workoutId = 1,
                            exerciseId = 2,
                            order = 1
                        ),
                        exercise = Exercise(
                            id = 2,
                            name = "Barbell Row"
                        ),
                        sets = listOf(
                            WorkoutSet(
                                id = 4,
                                workoutExerciseId = 2,
                                order = 0,
                                reps = 5,
                                weight = 145f
                            )
                        )
                    )
                ),
                isLoading = false
            ),
            contentPadding = PaddingValues(0.dp)
        )
    }
}