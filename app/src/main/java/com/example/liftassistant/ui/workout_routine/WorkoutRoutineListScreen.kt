@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.workout_routine

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import com.example.liftassistant.ui.components.SegmentGap
import com.example.liftassistant.ui.components.segmentShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.liftassistant.ui.components.ConfirmDeleteDialog
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.SearchOff
import com.example.liftassistant.ui.components.EmptyState
import com.example.liftassistant.data.RoutineSearchTerm
import com.example.liftassistant.data.WorkoutRoutine
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.ui.search.ListSearch
import com.example.liftassistant.ui.search.SearchField
import com.example.liftassistant.ui.theme.LiftAssistantTheme

object WorkoutRoutineListDestination : NavigationDestination {
    override val route = "workout_routine_list"
    override val titleRes = R.string.workout_routine_list_title
}

@Composable
fun WorkoutRoutineListScreen(
    navigateToAddWorkoutRoutine: () -> Unit,
    navigateToWorkoutRoutine: (Int) -> Unit,
    navigateToEditWorkoutRoutine: (Int) -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    /** Starts a workout from a routine; null while another workout is in progress. */
    onStartRoutine: ((Int) -> Unit)? = null,
    viewModel: WorkoutRoutineListViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val uiState by viewModel.uiState.collectAsState()
    var routineToDelete by remember { mutableStateOf<WorkoutRoutine?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LiftAssistantTopAppBar(
                title = stringResource(WorkoutRoutineListDestination.titleRes),
                canNavigateBack = false,
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = navigateToAddWorkoutRoutine,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null
                    )
                } ,
                text = { Text(stringResource(R.string.add_routine)) }
            )
        }
    ) { innerPadding ->
        WorkoutRoutineListBody(
            routineList = uiState.workoutRoutineList,
            searchTerms = uiState.searchTerms,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            onRoutineClick = navigateToWorkoutRoutine,
            onEditClick = navigateToEditWorkoutRoutine,
            onDeleteClick = { routineToDelete = it },
            onStartClick = onStartRoutine,
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding
        )
    }

    routineToDelete?.let { routine ->
        DeleteRoutineDialog(
            routineName = routine.name,
            onConfirm = {
                viewModel.deleteWorkoutRoutine(routine)
                routineToDelete = null
            },
            onDismiss = { routineToDelete = null }
        )
    }
}

@Composable
internal fun WorkoutRoutineListBody(
    routineList: List<WorkoutRoutine>,
    searchTerms: List<RoutineSearchTerm>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onRoutineClick: (Int) -> Unit,
    onEditClick: (Int) -> Unit,
    onDeleteClick: (WorkoutRoutine) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onStartClick: ((Int) -> Unit)? = null
) {
    val contents = remember(searchTerms) { searchTerms.groupBy({ it.routineId }, { it.term }) }
    val results = remember(routineList, searchTerms, searchQuery) {
        ListSearch.filterRoutines(routineList, searchTerms, searchQuery)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        SearchField(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = stringResource(R.string.search_routines),
            modifier = Modifier.padding(
                start = Spacing.medium,
                end = Spacing.medium,
                top = contentPadding.calculateTopPadding(),
                bottom = Spacing.small
            )
        )
        if (results.isEmpty()) {
            if (routineList.isEmpty()) {
                EmptyState(
                    icon = Icons.AutoMirrored.Filled.ListAlt,
                    title = stringResource(R.string.empty_routine_list_title),
                    message = stringResource(R.string.empty_routine_list)
                )
            } else {
                EmptyState(
                    icon = Icons.Default.SearchOff,
                    title = stringResource(R.string.empty_searched_routine_list)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = Spacing.screenMargin,
                    end = Spacing.screenMargin,
                    top = Spacing.small,
                    // Room to scroll the last row clear of the Add routine button.
                    bottom = contentPadding.calculateBottomPadding() + 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(SegmentGap)
            ) {
                itemsIndexed(
                    items = results,
                    key = { _, result -> result.routine.id }
                ) { index, result ->
                    val routine = result.routine
                    WorkoutRoutineRow(
                        routine = routine,
                        exercises = contents[routine.id].orEmpty(),
                        matchedTerms = result.matchedTerms,
                        onRoutineClick = { onRoutineClick(routine.id) },
                        onEditClick = { onEditClick(routine.id) },
                        onDeleteClick = { onDeleteClick(routine) },
                        onStartClick = onStartClick?.let { start -> { start(routine.id) } },
                        shape = segmentShape(index, results.size)
                    )
                }
            }
        }
    }
}

/**
 * The routine's name and what's in it, a Start button, and Edit/Delete in a menu. While
 * searching, the matched exercises replace the preview.
 */
@Composable
private fun WorkoutRoutineRow(
    routine: WorkoutRoutine,
    exercises: List<String>,
    matchedTerms: List<String>,
    onRoutineClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onStartClick: (() -> Unit)?,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onRoutineClick)
                .padding(start = Spacing.medium, top = Spacing.medium, bottom = Spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val preview = when {
                    matchedTerms.isNotEmpty() ->
                        stringResource(R.string.routine_search_includes, matchedTerms.joinToString(", "))
                    exercises.isEmpty() -> stringResource(R.string.routine_no_exercises)
                    else -> pluralStringResource(R.plurals.routine_exercise_count, exercises.size, exercises.size) +
                        " · " + exercises.joinToString(", ")
                }
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onStartClick != null) {
                FilledTonalIconButton(
                    onClick = onStartClick,
                    modifier = Modifier.padding(start = Spacing.small)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.start_routine, routine.name)
                    )
                }
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.edit_routine)) },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = { showMenu = false; onEditClick() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete_routine)) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        onClick = { showMenu = false; onDeleteClick() }
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteRoutineDialog(
    routineName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    ConfirmDeleteDialog(
        title = stringResource(R.string.delete_routine),
        message = stringResource(R.string.delete_routine_confirmation, routineName),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}
