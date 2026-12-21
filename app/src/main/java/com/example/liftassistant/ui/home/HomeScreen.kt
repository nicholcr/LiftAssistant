@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import com.example.liftassistant.ui.theme.tabularNumbers
import java.text.DateFormat
import java.util.Calendar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
        StartWorkoutSheet(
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
    onStartWorkout: (() -> Unit)? = null,
    today: Date = Date()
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
            val weeks = remember(workoutList, today) { HistoryGrouping.byWeek(workoutList, today) }
            WorkoutHistory(
                weeks = weeks,
                today = today,
                onWorkoutClick = { onWorkoutClick(it.id) },
                contentPadding = contentPadding,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** One section per week: a header with the week and its count, then its workouts as one group. */
@Composable
private fun WorkoutHistory(
    weeks: List<WorkoutWeek>,
    today: Date,
    onWorkoutClick: (Workout) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection) + Spacing.screenMargin,
            end = contentPadding.calculateEndPadding(layoutDirection) + Spacing.screenMargin,
            top = contentPadding.calculateTopPadding(),
            // Room to scroll the last workout clear of the Start workout button.
            bottom = contentPadding.calculateBottomPadding() + 88.dp
        )
    ) {
        weeks.forEach { week ->
            item(key = "week_${week.weekStart.time}") {
                WeekHeader(week = week, today = today)
            }
            item(key = "group_${week.weekStart.time}") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Column {
                        week.workouts.forEachIndexed { index, workout ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 80.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                            WorkoutHistoryRow(workout = workout, onClick = { onWorkoutClick(workout) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekHeader(week: WorkoutWeek, today: Date, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Spacing.extraSmall, end = Spacing.extraSmall, top = Spacing.large, bottom = Spacing.small),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = when (week.weeksAgo) {
                0 -> stringResource(R.string.history_this_week)
                1 -> stringResource(R.string.history_last_week)
                else -> formatWeekRange(week.weekStart, today)
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = pluralStringResource(R.plurals.history_workout_count, week.workouts.size, week.workouts.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Day block, name, start time and length; tap for the summary. */
@Composable
private fun WorkoutHistoryRow(workout: Workout, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.medium, vertical = Spacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(48.dp)
        ) {
            Text(
                text = format(workout.date, "EEE").uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = format(workout.date, "d"),
                style = MaterialTheme.typography.headlineSmall
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = Spacing.medium)
        ) {
            Text(
                text = workout.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(workout.date),
                    workout.duration?.let(::formatDuration)
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Picks how to start: one of the routines, or an empty workout. A bottom sheet keeps the list
 * within thumb reach and has room for many routines.
 */
@Composable
private fun StartWorkoutSheet(
    routineList: List<WorkoutRoutine>,
    onStartFreeform: () -> Unit,
    onStartFromRoutine: (WorkoutRoutine) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        StartWorkoutSheetContent(
            routineList = routineList,
            onStartFreeform = onStartFreeform,
            onStartFromRoutine = onStartFromRoutine
        )
    }
}

@Composable
internal fun StartWorkoutSheetContent(
    routineList: List<WorkoutRoutine>,
    onStartFreeform: () -> Unit,
    onStartFromRoutine: (WorkoutRoutine) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.large)
    ) {
        Text(
            text = stringResource(R.string.start_workout),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = Spacing.large, vertical = Spacing.small)
        )
        if (routineList.isNotEmpty()) {
            Text(
                text = stringResource(R.string.select_routine),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.large, vertical = Spacing.small)
            )
            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                items(items = routineList, key = { it.id }) { routine ->
                    PickerListItem(
                        title = routine.name,
                        onClick = { onStartFromRoutine(routine) },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ListAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        modifier = Modifier.padding(horizontal = Spacing.small)
                    )
                }
            }
        }
        OutlinedButton(
            onClick = onStartFreeform,
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.large, vertical = Spacing.medium)
                .height(Spacing.minTouchTarget + Spacing.small)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Text(
                text = stringResource(R.string.start_freeform_workout),
                modifier = Modifier.padding(start = Spacing.small)
            )
        }
    }
}

private fun format(date: Date, pattern: String): String =
    SimpleDateFormat(pattern, Locale.getDefault()).format(date)

/** "Dec 7 – 13", "Nov 30 – Dec 6", with the year when it isn't this year's. */
private fun formatWeekRange(weekStart: Date, today: Date): String {
    val start = Calendar.getInstance().apply { time = weekStart }
    val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 6) }
    val thisYear = Calendar.getInstance().apply { time = today }.get(Calendar.YEAR)
    val sameMonth = start.get(Calendar.MONTH) == end.get(Calendar.MONTH)
    val endText = format(end.time, if (sameMonth) "d" else "MMM d")
    val year = if (end.get(Calendar.YEAR) != thisYear) ", ${end.get(Calendar.YEAR)}" else ""
    return "${format(start.time, "MMM d")} – $endText$year"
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