@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.example.liftassistant.ui.workout

import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.content.pm.PackageManager
import android.Manifest
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import com.example.liftassistant.domain.progress.LongWorkouts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.components.ConfirmDeleteDialog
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
    navigateToExerciseHistory: (Int) -> Unit = {},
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
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = uiState.deletedSet?.let { deleted ->
        stringResource(R.string.set_deleted, deleted.index + 1, deleted.exerciseName)
    }
    val undoLabel = stringResource(R.string.undo)

    // The open-workout reminder (R-WO-15) needs notification permission; ask once per live workout.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val context = LocalContext.current
    LaunchedEffect(uiState.workout?.id, isEditing) {
        if (uiState.workout == null || isEditing) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Each swipe-delete offers Undo; a newer delete replaces the older offer.
    LaunchedEffect(uiState.deletedSet) {
        val deleted = uiState.deletedSet ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = deletedMessage.orEmpty(),
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.undoDeleteSet()
        else viewModel.deletedSetShown(deleted)
    }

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
            LiveWorkoutTopBar(
                title = uiState.workout?.name ?: stringResource(PerformWorkoutDestination.titleRes),
                subtitle = uiState.workout?.let { workout ->
                    if (isEditing) formatFinishedWorkoutTime(workout) else formatElapsedTime(elapsedSeconds)
                },
                isEditing = isEditing,
                onBack = navigateBack,
                onEditDetails = { showEditDetailsDialog = true },
                onDone = navigateBack,
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = {
            LiveWorkoutBottomBar(
                isEditing = isEditing,
                onAddExercise = { showAddExerciseDialog = true },
                onFinish = { showEndWorkoutDialog = true },
                timer = { RestTimerButton() }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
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
                onViewHistory = { item -> navigateToExerciseHistory(item.exercise.id) },
                onDeleteSet = viewModel::deleteSet,
                onReorder = viewModel::reorderExercises,
                onResolveSlot = viewModel::resolveSlot,
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (showEndWorkoutDialog) {
        val staleEnd = remember(uiState.workout, uiState.lastSetCompletedAt) {
            uiState.workout?.let { workout ->
                LongWorkouts.staleEnd(workout.date, uiState.lastSetCompletedAt, java.util.Date())
            }
        }
        EndWorkoutDialog(
            isSaving = uiState.isSaving,
            staleEnd = staleEnd,
            completedSets = uiState.completedSetCount,
            elapsed = formatElapsedTime(elapsedSeconds),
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
        ConfirmDeleteDialog(
            title = stringResource(R.string.remove_exercise),
            message = pluralStringResource(
                R.plurals.remove_exercise_confirmation,
                item.sets.count { it.isCompleted },
                item.exercise.name,
                item.sets.count { it.isCompleted }
            ),
            confirmLabel = stringResource(R.string.remove),
            onConfirm = {
                viewModel.removeExercise(item.workoutExercise.id)
                removing = null
            },
            onDismiss = { removing = null }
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
    modifier: Modifier = Modifier,
    onViewHistory: (WorkoutExerciseItem) -> Unit = {}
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
                Spacing.small
            ),
            modifier = Modifier.padding(
                horizontal = Spacing.small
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
                        onViewHistory = { onViewHistory(exerciseItem) },
                        dragHandle = {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = stringResource(R.string.drag_to_reorder),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.draggableHandle()
                            )
                        },
                        modifier = Modifier.padding(
                            Spacing.small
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
                        Spacing.small
                    )
                )
            }
        }
    }
}

/**
 * The workout's name over a large elapsed-time clock (or, when editing a finished workout, its
 * date and length with Edit and Done).
 */
@Composable
internal fun LiveWorkoutTopBar(
    title: String,
    subtitle: String?,
    isEditing: Boolean,
    onBack: () -> Unit,
    onEditDetails: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    CenterAlignedTopAppBar(
        modifier = modifier,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = if (isEditing) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.headlineSmall,
                        color = if (isEditing) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back_button)
                )
            }
        },
        actions = {
            if (isEditing) {
                IconButton(onClick = onEditDetails) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.edit_workout)
                    )
                }
                TextButton(onClick = onDone) {
                    Text(stringResource(R.string.done))
                }
            }
        },
        scrollBehavior = scrollBehavior
    )
}

/**
 * Everything the thumb needs between sets: the rest timer, adding an exercise and finishing.
 * Editing a finished workout only offers adding an exercise.
 */
@Composable
internal fun LiveWorkoutBottomBar(
    isEditing: Boolean,
    onAddExercise: () -> Unit,
    onFinish: () -> Unit,
    timer: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    BottomAppBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentPadding = PaddingValues(horizontal = Spacing.medium)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.small)
        ) {
            if (!isEditing) timer()
            FilledTonalButton(
                onClick = onAddExercise,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                modifier = Modifier.height(Spacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Text(
                    text = stringResource(R.string.exercise_button),
                    modifier = Modifier.padding(start = Spacing.small)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (!isEditing) {
                Button(
                    onClick = onFinish,
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    modifier = Modifier.height(Spacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Text(
                        text = stringResource(R.string.finish),
                        modifier = Modifier.padding(start = Spacing.small)
                    )
                }
            }
        }
    }
}

internal fun formatElapsedTime(totalSeconds: Int): String {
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
