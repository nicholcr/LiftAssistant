@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.liftassistant.ui.exercise

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import com.example.liftassistant.ui.components.SegmentGap
import com.example.liftassistant.ui.components.segmentShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.components.ConfirmDeleteDialog
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SearchOff
import com.example.liftassistant.ui.components.EmptyState
import com.example.liftassistant.domain.workout.ExerciseCardRules
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.ui.search.ListSearch
import com.example.liftassistant.ui.search.SearchField
import com.example.liftassistant.ui.theme.LiftAssistantTheme

object ExerciseListDestination : NavigationDestination {
    override val route = "exercise_list"
    override val titleRes = R.string.exercise_list_title
}

@Composable
fun ExerciseListScreen(
    navigateToAddExercise: () -> Unit,
    navigateToEditExercise: (Int) -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExerciseListViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val uiState by viewModel.uiState.collectAsState()
    val pendingDeletion by viewModel.pendingDeletion.collectAsState()
    var selectedCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LiftAssistantTopAppBar(
                title = stringResource(ExerciseListDestination.titleRes),
                canNavigateBack = false,
                scrollBehavior = scrollBehavior,
                navigateUp = onNavigateUp
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = navigateToAddExercise,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_exercise)
                    )
                },
                text = { Text(stringResource(R.string.add_exercise)) }
            )
        }
    ) { innerPadding ->
        ExerciseListBody(
            exerciseList = uiState.exerciseList,
            stats = uiState.stats,
            allCategories = uiState.allCategories,
            selectedCategoryId = selectedCategoryId,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            onCategoryFilterClick = { categoryId ->
                selectedCategoryId = if (selectedCategoryId == categoryId) null else categoryId
            },
            onExerciseClick = navigateToEditExercise,
            onDeleteClick = { viewModel.requestDelete(it.exercise) },
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding
        )
    }

    pendingDeletion?.let { pending ->
        DeleteConfirmationDialog(
            pending = pending,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete
        )
    }
}

@Composable
internal fun ExerciseListBody(
    exerciseList: List<ExerciseWithCategories>,
    allCategories: List<Category>,
    stats: Map<Int, ExerciseStats>,
    selectedCategoryId: Int?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterClick: (Int) -> Unit,
    onExerciseClick: (Int) -> Unit,
    onDeleteClick: (ExerciseWithCategories) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val filteredExercises = remember(exerciseList, selectedCategoryId, searchQuery) {
        ListSearch.filterExercises(exerciseList, searchQuery, selectedCategoryId)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        SearchField(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = stringResource(R.string.search_exercises),
            modifier = Modifier.padding(
                start = Spacing.medium,
                end = Spacing.medium,
                top = contentPadding.calculateTopPadding(),
                bottom = Spacing.small
            )
        )
        if (allCategories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = Spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                modifier = Modifier.padding(bottom = Spacing.small)
            ) {
                items(items = allCategories, key = { it.id }) { category ->
                    FilterChip(
                        selected = selectedCategoryId == category.id,
                        onClick = { onCategoryFilterClick(category.id) },
                        label = { Text(category.name) }
                    )
                }
            }
        }

        if (filteredExercises.isEmpty()) {
            when {
                searchQuery.isNotBlank() -> EmptyState(
                    icon = Icons.Default.SearchOff,
                    title = stringResource(R.string.empty_searched_exercise_list)
                )
                selectedCategoryId != null -> EmptyState(
                    icon = Icons.Default.SearchOff,
                    title = stringResource(R.string.empty_filtered_exercise_list)
                )
                else -> EmptyState(
                    icon = Icons.Default.FitnessCenter,
                    title = stringResource(R.string.empty_exercise_list_title),
                    message = stringResource(R.string.empty_exercise_list)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = Spacing.screenMargin,
                    end = Spacing.screenMargin,
                    top = Spacing.small,
                    // Room to scroll the last row clear of the Add exercise button.
                    bottom = contentPadding.calculateBottomPadding() + 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(SegmentGap)
            ) {
                itemsIndexed(items = filteredExercises, key = { _, item -> item.exercise.id }) { index, exerciseWithCategories ->
                    ExerciseRow(
                        exerciseWithCategories = exerciseWithCategories,
                        stats = stats[exerciseWithCategories.exercise.id],
                        onClick = { onExerciseClick(exerciseWithCategories.exercise.id) },
                        onEditClick = { onExerciseClick(exerciseWithCategories.exercise.id) },
                        onDeleteClick = { onDeleteClick(exerciseWithCategories) },
                        shape = segmentShape(index, filteredExercises.size)
                    )
                }
            }
        }
    }
}

/**
 * Name and tags, with the PR on the right so it reads at a glance (no expanding). Tap to open
 * the exercise; Edit and Delete are in the menu.
 */
@Composable
private fun ExerciseRow(
    exerciseWithCategories: ExerciseWithCategories,
    stats: ExerciseStats?,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val exercise = exerciseWithCategories.exercise
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(start = Spacing.medium, top = Spacing.medium, bottom = Spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val details = listOfNotNull(
                    exerciseWithCategories.categories.takeIf { it.isNotEmpty() }?.joinToString(", ") { it.name },
                    stats?.latestWeight?.let { stringResource(R.string.exercise_latest, formatWeight(it, exercise.isBodyweight)) }
                )
                if (details.isNotEmpty()) {
                    Text(
                        text = details.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            stats?.prWeight?.let { pr ->
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = Spacing.small)) {
                    Text(
                        text = if (exercise.isBodyweight && pr == 0f) stringResource(R.string.bodyweight_short)
                        else ExerciseCardRules.formatWeight(pr),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.exercise_pr_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            RowOverflowMenu(onEditClick = onEditClick, onDeleteClick = onDeleteClick)
        }
    }
}

@Composable
private fun RowOverflowMenu(onEditClick: () -> Unit, onDeleteClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.edit_exercise)) },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                onClick = { expanded = false; onEditClick() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete_exercise)) },
                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                onClick = { expanded = false; onDeleteClick() }
            )
        }
    }
}

/** A weight for display: "185 lb", or "BW", "BW + 25 lb", "BW − 40 lb" on bodyweight exercises. */
@Composable
private fun formatWeight(weight: Float, isBodyweight: Boolean): String =
    if (isBodyweight) formatBodyweightString(weight)
    else stringResource(R.string.weight_value, ExerciseCardRules.formatWeight(weight))

@Composable
private fun formatBodyweightString(weight: Float): String {
    return when {
        weight > 0f -> stringResource(R.string.bodyweight_added, ExerciseCardRules.formatWeight(weight))
        weight < 0f -> stringResource(R.string.bodyweight_assisted, ExerciseCardRules.formatWeight(-weight))
        else -> stringResource(R.string.bodyweight_only)
    }
}

@Composable
private fun DeleteConfirmationDialog(
    pending: PendingExerciseDeletion,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val usage = pending.usage
    val resources = LocalContext.current.resources
    val message = if (usage.isInUse) {
        val parts = buildList {
            if (usage.workoutCount > 0) {
                add(resources.getQuantityString(R.plurals.workout_count, usage.workoutCount, usage.workoutCount))
            }
            if (usage.routineCount > 0) {
                add(resources.getQuantityString(R.plurals.routine_count, usage.routineCount, usage.routineCount))
            }
        }
        stringResource(
            R.string.delete_used_exercise_confirmation,
            pending.exercise.name,
            parts.joinToString(stringResource(R.string.list_and))
        )
    } else {
        stringResource(R.string.delete_exercise_confirmation, pending.exercise.name)
    }
    ConfirmDeleteDialog(
        title = stringResource(R.string.delete_exercise),
        message = message,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}
