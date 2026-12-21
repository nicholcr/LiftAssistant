@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.workout_routine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontStyle
import com.example.liftassistant.data.SetScheme
import com.example.liftassistant.ui.components.SegmentGap
import com.example.liftassistant.ui.components.segmentShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing
import androidx.compose.material.icons.filled.FitnessCenter
import com.example.liftassistant.ui.components.EmptyState
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.WorkoutRoutine
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.ui.theme.LiftAssistantTheme

object WorkoutRoutineDestination : NavigationDestination {
    override val route = "workout_routine"
    override val titleRes = R.string.workout_routine_title
    const val routineIdArg = "routineId"
    val routeWithArgs = "$route/{$routineIdArg}"
}

@Composable
fun WorkoutRoutineScreen(
    navigateToEditWorkoutRoutine: (Int) -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    /** Starts a workout from this routine; null while another workout is in progress. */
    onStartRoutine: ((Int) -> Unit)? = null,
    viewModel: WorkoutRoutineViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LiftAssistantTopAppBar(
                title = uiState.routine?.name
                    ?: stringResource(WorkoutRoutineDestination.titleRes),
                canNavigateBack = true,
                scrollBehavior = scrollBehavior,
                navigateUp = onNavigateUp,
                actions = {
                    IconButton(
                        onClick = {
                            uiState.routine?.let {
                                navigateToEditWorkoutRoutine(it.id)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.edit_routine)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            val routine = uiState.routine
            if (onStartRoutine != null && routine != null && uiState.slotItems.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { onStartRoutine(routine.id) },
                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                    text = { Text(stringResource(R.string.start_workout)) }
                )
            }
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
            WorkoutRoutineContent(
                uiState = uiState,
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
internal fun WorkoutRoutineContent(
    uiState: WorkoutRoutineUiState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    if (uiState.slotItems.isEmpty()) {
        Box(
            modifier = modifier.padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            EmptyState(
                icon = Icons.Default.FitnessCenter,
                title = stringResource(R.string.empty_routine_slots_title),
                message = stringResource(R.string.empty_routine_slots)
            )
        }
    } else {
        val layoutDirection = LocalLayoutDirection.current
        val setCount = remember(uiState.slotItems) {
            uiState.slotItems.sumOf { SetScheme.parse(it.slot.setScheme).size }
        }
        LazyColumn(
            contentPadding = PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection) + Spacing.screenMargin,
                end = contentPadding.calculateEndPadding(layoutDirection) + Spacing.screenMargin,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() + 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(SegmentGap),
            modifier = modifier
        ) {
            item(key = "summary") {
                Text(
                    text = pluralStringResource(R.plurals.routine_exercise_count, uiState.slotItems.size, uiState.slotItems.size) +
                        " · " + pluralStringResource(R.plurals.routine_set_count, setCount, setCount),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = Spacing.extraSmall, top = Spacing.small, bottom = Spacing.medium)
                )
            }
            itemsIndexed(
                items = uiState.slotItems,
                key = { _, item -> item.slot.id }
            ) { index, slotItem ->
                RoutineSlotRow(
                    number = index + 1,
                    slotItem = slotItem,
                    shape = segmentShape(index, uiState.slotItems.size)
                )
            }
        }
    }
}

/** Number, exercise (or the flexible slot's name and tags), set scheme and note. */
@Composable
private fun RoutineSlotRow(
    number: Int,
    slotItem: RoutineSlotItem,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val isFlexible = slotItem.fixedExercise == null
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        if (isFlexible) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.primaryContainer,
                        CircleShape
                    )
            ) {
                if (isFlexible) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = stringResource(R.string.flexible_slot),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = "$number",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = Spacing.medium)
            ) {
                Text(
                    text = slotItem.fixedExercise?.name
                        ?: slotItem.slot.name
                        ?: stringResource(R.string.flexible_slot),
                    style = MaterialTheme.typography.titleMedium
                )
                if (isFlexible) {
                    Text(
                        text = if (slotItem.tags.isEmpty()) {
                            stringResource(R.string.flexible_slot_label)
                        } else {
                            stringResource(R.string.flexible_slot_tags, slotItem.tags.joinToString(", "))
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                slotItem.slot.note?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = slotItem.slot.setScheme,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = Spacing.small)
            )
        }
    }
}
