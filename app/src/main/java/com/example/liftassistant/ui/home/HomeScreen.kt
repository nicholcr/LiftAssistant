@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.R
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.History
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.components.PickerListItem
import com.example.liftassistant.ui.components.EmptyState
import com.example.liftassistant.ui.formatDuration
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutRoutine
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object HomeDestination : NavigationDestination {
    override val route = "home"
    override val titleRes = R.string.tab_history
}

@Composable
fun HomeScreen(
    navigateToStartWorkout: () -> Unit,
    navigateToStartWorkoutFromRoutine: (Int) -> Unit,
    navigateToWorkoutSummary: (Int) -> Unit,
    navigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val homeUiState by viewModel.homeUiState.collectAsState()
    var showStartWorkoutDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LiftAssistantTopAppBar(
                title = stringResource(HomeDestination.titleRes),
                canNavigateBack = false,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = navigateToSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.settings)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (homeUiState.inProgressWorkout == null) {
                ExtendedFloatingActionButton(
                    onClick = { showStartWorkoutDialog = true },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = stringResource(R.string.start_workout)
                        )
                    },
                    text = { Text(stringResource(R.string.start_workout)) }
                )
            }
        }
    ) { innerPadding ->
        HomeBody(
            workoutList = homeUiState.workoutList,
            onWorkoutClick = navigateToWorkoutSummary,
            onStartWorkout = { showStartWorkoutDialog = true }.takeIf { homeUiState.inProgressWorkout == null },
            modifier = modifier.fillMaxSize(),
            contentPadding = innerPadding,
        )
    }

    if (showStartWorkoutDialog) {
        StartWorkoutDialog(
            routineList = homeUiState.workoutRoutineList,
            onStartFreeform = {
                showStartWorkoutDialog = false
                navigateToStartWorkout()
            },
            onStartFromRoutine = { routine ->
                showStartWorkoutDialog = false
                navigateToStartWorkoutFromRoutine(routine.id)
            },
            onDismiss = { showStartWorkoutDialog = false }
        )
    }
}

@Composable
internal fun HomeBody(
    workoutList: List<Workout>,
    onWorkoutClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onStartWorkout: (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        if (workoutList.isEmpty()) {
            EmptyState(
                icon = Icons.Default.History,
                title = stringResource(R.string.empty_workout_list_title),
                message = stringResource(R.string.empty_workout_list),
                actionLabel = onStartWorkout?.let { stringResource(R.string.start_workout) },
                onAction = onStartWorkout,
                modifier = Modifier.padding(contentPadding)
            )
        } else {
            WorkoutList(
                workoutList = workoutList,
                onWorkoutClick = { onWorkoutClick(it.id) },
                contentPadding = contentPadding,
                modifier = Modifier.padding(horizontal = Spacing.small)
            )
        }
    }
}

@Composable
private fun WorkoutList(
    workoutList: List<Workout>,
    onWorkoutClick: (Workout) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    LazyColumn (
        modifier = modifier,
        contentPadding = contentPadding
    ) {
        items(items = workoutList, key = { it.id }) { workout ->
            WorkoutListItem(
                workout = workout,
                modifier = Modifier
                    .padding(Spacing.small)
                    .clickable { onWorkoutClick(workout) }
            )
        }
    }
}

@Composable
private fun WorkoutListItem(
    workout: Workout,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.small)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = workout.name,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.weight(1f))
                workout.duration?.let { duration ->
                    Text(
                        text = formatDuration(duration),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            Text(
                text = formatDate(workout.date),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun StartWorkoutDialog(
    routineList: List<WorkoutRoutine>,
    onStartFreeform: () -> Unit,
    onStartFromRoutine: (WorkoutRoutine) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.start_workout)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                if (routineList.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.select_routine),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                        items(items = routineList, key = { it.id }) { routine ->
                            PickerListItem(
                                title = routine.name,
                                onClick = { onStartFromRoutine(routine) },
                                leadingContent = {
                                    Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null)
                                }
                            )
                        }
                    }
                    HorizontalDivider()
                }
                PickerListItem(
                    title = stringResource(R.string.start_freeform_workout),
                    onClick = onStartFreeform,
                    leadingContent = { Icon(Icons.Default.Add, contentDescription = null) },
                    emphasized = true
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun formatDate(date: Date): String {
    val formatter = SimpleDateFormat("EEE, MMM d yyyy", Locale.getDefault())
    return formatter.format(date)
}

@Preview(showBackground = true)
@Composable
private fun HomeBodyEmptyPreview() {
    LiftAssistantTheme {
        HomeBody(
            workoutList = emptyList(),
            onWorkoutClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeBodyPopulatedPreview() {
    LiftAssistantTheme {
        HomeBody(
            workoutList = listOf(
                Workout(
                    id = 1,
                    name = "Upper A",
                    date = Date(),
                    endTime = Date(Date().time + 3_600_000L)
                ),
                Workout(
                    id = 2,
                    name = "Legs A",
                    date = Date(Date().time - 86_400_000L),
                    endTime = Date(Date().time - 86_400_000L + 4_200_000L)
                )
            ),
            onWorkoutClick = {}
        )
    }
}