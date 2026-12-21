@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.example.liftassistant.ui.workout

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.R
import com.example.liftassistant.ui.formatDuration
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.data.Workout
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

object PerformWorkoutDestination : NavigationDestination {
    override val route = "perform_workout"
    override val titleRes = R.string.perform_workout_title
    const val workoutIdArg = "workoutId"
    const val routineIdArg = "routineId"
    val routeWithArgs = "$route/{$workoutIdArg}"
    val routeWithRoutineArg = "$route?routineId={$routineIdArg}"
}


@Composable
fun PerformWorkoutScreen(
    navigateBack: () -> Unit,
    navigateToWorkoutSummary: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PerformWorkoutViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val uiState by viewModel.uiState.collectAsState()
    var elapsedSeconds by remember { mutableStateOf(0) }
    var showEndWorkoutDialog by remember { mutableStateOf(false) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showEditDetailsDialog by remember { mutableStateOf(false) }
    var replacing by remember { mutableStateOf<WorkoutExerciseItem?>(null) }
    var removing by remember { mutableStateOf<WorkoutExerciseItem?>(null) }
    val isEditing = uiState.isEditingFinishedWorkout

    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) {
            uiState.workout?.id?.let { navigateToWorkoutSummary(it) }
        }
    }

    LaunchedEffect(uiState.workout) {
        uiState.workout?.takeIf { it.isInProgress }?.let { workout ->
            while (true) {
                elapsedSeconds = ((Date().time - workout.date.time) / 1000).toInt()
                delay(1000L)
            }
        }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.workout?.name
                                ?: stringResource(PerformWorkoutDestination.titleRes),
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (uiState.workout != null) {
                            Text(
                                text = if (isEditing) {
                                    uiState.workout?.let(::formatFinishedWorkoutTime).orEmpty()
                                } else {
                                    formatElapsedTime(elapsedSeconds)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_button)
                        )
                    }
                },
                actions = {
                    if (isEditing) {
                        IconButton(onClick = { showEditDetailsDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.edit_workout)
                            )
                        }
                        TextButton(onClick = navigateBack) {
                            Text(stringResource(R.string.done))
                        }
                    } else TextButton(
                        onClick = { showEndWorkoutDialog = true },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(stringResource(R.string.end_workout))
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isEditing) RestTimerFab()
                AddExerciseFab(onClick = { showAddExerciseDialog = true })
            }
        }
    ) { innerPadding ->
        if (uiState.workout == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            PerformWorkoutContent(
                uiState = uiState,
                onAddSet = viewModel::addSet,
                onUpdateSet = viewModel::updateSet,
                onToggleComplete = viewModel::toggleComplete,
                onReplace = { replacing = it },
                onRemove = { item ->
                    if (item.sets.any { it.isCompleted }) removing = item
                    else viewModel.removeExercise(item.workoutExercise.id)
                },
                onSkipSlot = viewModel::skipSlot,
                onDeleteSet = viewModel::deleteSet,
                onReorder = viewModel::reorderExercises,
                onResolveSlot = viewModel::resolveSlot,
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (showEndWorkoutDialog) {
        EndWorkoutDialog(
            isSaving = uiState.isSaving,
            filledInNotCompleted = uiState.filledInNotCompletedCount,
            newPrs = uiState::newPrs,
            onConfirm = viewModel::endWorkout,
            onDismiss = { showEndWorkoutDialog = false }
        )
    }

    uiState.pendingCompletion?.let { pending ->
        TypoCheckDialog(
            warning = pending.warning,
            onConfirm = viewModel::confirmPendingCompletion,
            onDismiss = viewModel::dismissPendingCompletion
        )
    }

    if (showEditDetailsDialog) {
        uiState.workout?.let { workout ->
            EditWorkoutDetailsDialog(
                workout = workout,
                onSave = viewModel::updateDetails,
                onDismiss = { showEditDetailsDialog = false }
            )
        }
    }

    replacing?.let { item ->
        AddExerciseDialog(
            exerciseList = uiState.availableExercises.filter { it.exercise.id != item.exercise.id },
            title = stringResource(R.string.replace_exercise_title, item.exercise.name),
            onExerciseSelected = { exercise ->
                viewModel.replaceExercise(item.workoutExercise.id, exercise)
                replacing = null
            },
            onQuickAdd = null,
            onDismiss = { replacing = null }
        )
    }

    removing?.let { item ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.remove_exercise)) },
            text = {
                Text(
                    pluralStringResource(
                        R.plurals.remove_exercise_confirmation,
                        item.sets.count { it.isCompleted },
                        item.exercise.name,
                        item.sets.count { it.isCompleted }
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeExercise(item.workoutExercise.id)
                    removing = null
                }) { Text(stringResource(R.string.remove)) }
            },
            dismissButton = {
                TextButton(onClick = { removing = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showAddExerciseDialog) {
        AddExerciseDialog(
            exerciseList = uiState.availableExercises,
            onExerciseSelected = { exercise ->
                viewModel.addExercise(exercise)
                showAddExerciseDialog = false
            },
            onQuickAdd = { name ->
                viewModel.quickAddExercise(name)
                showAddExerciseDialog = false
            },
            onDismiss = { showAddExerciseDialog = false }
        )
    }
}

@Composable
internal fun PerformWorkoutContent(
    uiState: PerformWorkoutUiState,
    onAddSet: (Int) -> Unit,
    onUpdateSet: (WorkoutSet) -> Unit,
    onToggleComplete: (WorkoutSet) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    onReplace: (WorkoutExerciseItem) -> Unit,
    onRemove: (WorkoutExerciseItem) -> Unit,
    onSkipSlot: (UnresolvedSlotItem) -> Unit,
    onReorder: (Int, Int) -> Unit,
    onResolveSlot: (UnresolvedSlotItem, ExerciseWithCategories) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val lazyListState = rememberLazyListState()
    val reorderableLazyListState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        onMove = { from, to -> onReorder(from.index, to.index) }
    )

    Column(modifier = modifier) {
        LazyColumn(
            state = lazyListState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(
                dimensionResource(R.dimen.padding_small)
            ),
            modifier = Modifier.padding(
                horizontal = dimensionResource(R.dimen.padding_small)
            )
        ) {
            items(
                items = uiState.exerciseItems,
                key = { "exercise_${it.workoutExercise.id}" }
            ) { exerciseItem ->
                ReorderableItem(
                    state = reorderableLazyListState,
                    key = "exercise_${exerciseItem.workoutExercise.id}"
                ) { isDragging ->
                    WorkoutExerciseCard(
                        exerciseItem = exerciseItem,
                        onAddSet = { onAddSet(exerciseItem.workoutExercise.id) },
                        onUpdateSet = onUpdateSet,
                        onToggleComplete = onToggleComplete,
                        onDeleteSet = onDeleteSet,
                        onReplace = { onReplace(exerciseItem) },
                        onRemove = { onRemove(exerciseItem) },
                        dragHandle = {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = stringResource(R.string.drag_to_reorder),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.draggableHandle()
                            )
                        },
                        modifier = Modifier.padding(
                            dimensionResource(R.dimen.padding_small)
                        )
                    )
                }
            }
            items(
                items = uiState.unresolvedSlots,
                key = { "slot_${it.routineSlot.id}" }
            ) { unresolvedSlot ->
                UnresolvedSlotCard(
                    unresolvedSlot = unresolvedSlot,
                    onExerciseSelected = { exercise ->
                        onResolveSlot(unresolvedSlot, exercise)
                    },
                    onSkip = { onSkipSlot(unresolvedSlot) },
                    modifier = Modifier.padding(
                        dimensionResource(R.dimen.padding_small)
                    )
                )
            }
        }
    }
}

@Composable
private fun AddExerciseFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = stringResource(R.string.add_exercise)
        )
    }
}

private fun formatElapsedTime(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

/** "Dec 19, 2026 · 1h 5m" for a finished workout's subtitle. */
private fun formatFinishedWorkoutTime(workout: Workout): String {
    val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(workout.date)
    val end = workout.endTime ?: return date
    return "$date · ${formatDuration(end.time - workout.date.time)}"
}
