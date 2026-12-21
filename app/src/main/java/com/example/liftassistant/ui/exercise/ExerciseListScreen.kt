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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.R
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
    var expandedExerciseId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LiftAssistantTopAppBar(
                title = stringResource(ExerciseListDestination.titleRes),
                canNavigateBack = true,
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
            expandedExerciseId = expandedExerciseId,
            selectedCategoryId = selectedCategoryId,
            searchQuery = searchQuery,
            onSearchQueryChange = {
                searchQuery = it
                expandedExerciseId = null
            },
            onCategoryFilterClick = { categoryId ->
                selectedCategoryId = if (selectedCategoryId == categoryId) null else categoryId
                expandedExerciseId = null
            },
            onCardClick = { id ->
                expandedExerciseId = if (expandedExerciseId == id) null else id
            },
            onEditClick = navigateToEditExercise,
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
    expandedExerciseId: Int?,
    selectedCategoryId: Int?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterClick: (Int) -> Unit,
    onCardClick: (Int) -> Unit,
    onEditClick: (Int) -> Unit,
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
                start = dimensionResource(R.dimen.padding_medium),
                end = dimensionResource(R.dimen.padding_medium),
                top = contentPadding.calculateTopPadding(),
                bottom = dimensionResource(R.dimen.padding_small)
            )
        )
        if (allCategories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = dimensionResource(R.dimen.padding_medium)),
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small)),
                modifier = Modifier.padding(bottom = dimensionResource(R.dimen.padding_small))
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
            Text(
                text = stringResource(
                    when {
                        searchQuery.isNotBlank() -> R.string.empty_searched_exercise_list
                        selectedCategoryId != null -> R.string.empty_filtered_exercise_list
                        else -> R.string.empty_exercise_list
                    }
                ),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.padding_small))
            ) {
                items(items = filteredExercises, key = { it.exercise.id }) { exerciseWithCategories ->
                    ExerciseCard(
                        exerciseWithCategories = exerciseWithCategories,
                        stats = stats[exerciseWithCategories.exercise.id],
                        isExpanded = expandedExerciseId == exerciseWithCategories.exercise.id,
                        onCardClick = { onCardClick(exerciseWithCategories.exercise.id) },
                        onEditClick = { onEditClick(exerciseWithCategories.exercise.id) },
                        onDeleteClick = { onDeleteClick(exerciseWithCategories) },
                        modifier = Modifier.padding(dimensionResource(R.dimen.padding_small))
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseCard(
    exerciseWithCategories: ExerciseWithCategories,
    stats: ExerciseStats?,
    isExpanded: Boolean,
    onCardClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCardClick() }
                    .padding(dimensionResource(R.dimen.padding_medium)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exerciseWithCategories.exercise.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (exerciseWithCategories.categories.isNotEmpty()) {
                        Text(
                            text = exerciseWithCategories.categories.joinToString(", ") { it.name },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded)
                        Icons.Default.KeyboardArrowUp
                    else
                        Icons.Default.KeyboardArrowDown,
                    contentDescription = null
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column {
                    HorizontalDivider()
                    ExerciseDetails(
                        exerciseWithCategories = exerciseWithCategories,
                        stats = stats,
                        onEditClick = onEditClick,
                        onDeleteClick = onDeleteClick
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseDetails(
    exerciseWithCategories: ExerciseWithCategories,
    stats: ExerciseStats?,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val exercise = exerciseWithCategories.exercise
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(dimensionResource(R.dimen.padding_medium)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
    ) {
        ExerciseDetailRow(
            label = stringResource(R.string.pr_weight),
            value = formatWeight(stats?.prWeight, exercise.isBodyweight)
        )
        ExerciseDetailRow(
            label = stringResource(R.string.latest_weight),
            value = formatWeight(stats?.latestWeight, exercise.isBodyweight)
        )
        ExerciseDetailRow(
            label = stringResource(R.string.bodyweight_exercise),
            value = if (exercise.isBodyweight) stringResource(R.string.yes)
            else stringResource(R.string.no)
        )

        if (exerciseWithCategories.categories.isNotEmpty()) {
            Text(
                text = stringResource(R.string.categories),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
            ) {
                exerciseWithCategories.categories.forEach { category ->
                    SuggestionChip(
                        onClick = {},
                        label = { Text(category.name) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.edit_exercise)
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete_exercise)
                )
            }
        }
    }
}

@Composable
private fun ExerciseDetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/** A computed weight, or a dash when the exercise has no finished sets yet. */
@Composable
private fun formatWeight(weight: Float?, isBodyweight: Boolean): String = when {
    weight == null -> stringResource(R.string.no_weight_yet)
    isBodyweight -> formatBodyweightString(weight)
    else -> stringResource(R.string.weight_value, ExerciseCardRules.formatWeight(weight))
}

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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_exercise)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun ExerciseListEmptyPreview() {
    LiftAssistantTheme {
        ExerciseListBody(
            exerciseList = emptyList(),
            stats = emptyMap(),
            allCategories = emptyList(),
            expandedExerciseId = null,
            selectedCategoryId = null,
            searchQuery = "",
            onSearchQueryChange = {},
            onCategoryFilterClick = {},
            onCardClick = {},
            onEditClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ExerciseListCollapsedPreview() {
    LiftAssistantTheme {
        ExerciseListBody(
            exerciseList = listOf(
                ExerciseWithCategories(
                    exercise = Exercise(id = 1, name = "Bench Press"),
                    categories = listOf(Category(id = 1, name = "Push"), Category(id = 5, name = "Chest"))
                ),
                ExerciseWithCategories(
                    exercise = Exercise(id = 2, name = "Pull-up", isBodyweight = true),
                    categories = listOf(Category(id = 2, name = "Pull"), Category(id = 6, name = "Biceps"))
                )
            ),
            stats = previewStats,
            allCategories = listOf(
                Category(id = 1, name = "Push"),
                Category(id = 2, name = "Pull"),
                Category(id = 3, name = "Legs"),
                Category(id = 4, name = "Core"),
                Category(id = 5, name = "Chest"),
                Category(id = 6, name = "Biceps")
            ),
            expandedExerciseId = null,
            selectedCategoryId = null,
            searchQuery = "",
            onSearchQueryChange = {},
            onCategoryFilterClick = {},
            onCardClick = {},
            onEditClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ExerciseListExpandedPreview() {
    LiftAssistantTheme {
        ExerciseListBody(
            exerciseList = listOf(
                ExerciseWithCategories(
                    exercise = Exercise(id = 1, name = "Bench Press"),
                    categories = listOf(Category(id = 1, name = "Push"), Category(id = 5, name = "Chest"))
                ),
                ExerciseWithCategories(
                    exercise = Exercise(id = 2, name = "Pull-up", isBodyweight = true),
                    categories = listOf(Category(id = 2, name = "Pull"), Category(id = 6, name = "Biceps"))
                )
            ),
            stats = previewStats,
            allCategories = listOf(
                Category(id = 1, name = "Push"),
                Category(id = 2, name = "Pull"),
                Category(id = 3, name = "Legs"),
                Category(id = 4, name = "Core"),
                Category(id = 5, name = "Chest"),
                Category(id = 6, name = "Biceps")
            ),
            expandedExerciseId = 1,
            selectedCategoryId = null,
            searchQuery = "",
            onSearchQueryChange = {},
            onCategoryFilterClick = {},
            onCardClick = {},
            onEditClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ExerciseListFilteredPreview() {
    LiftAssistantTheme {
        ExerciseListBody(
            exerciseList = listOf(
                ExerciseWithCategories(
                    exercise = Exercise(id = 1, name = "Bench Press"),
                    categories = listOf(Category(id = 1, name = "Push"), Category(id = 5, name = "Chest"))
                ),
                ExerciseWithCategories(
                    exercise = Exercise(id = 2, name = "Pull-up", isBodyweight = true),
                    categories = listOf(Category(id = 2, name = "Pull"), Category(id = 6, name = "Biceps"))
                )
            ),
            stats = previewStats,
            allCategories = listOf(
                Category(id = 1, name = "Push"),
                Category(id = 2, name = "Pull"),
                Category(id = 3, name = "Legs"),
                Category(id = 4, name = "Core"),
                Category(id = 5, name = "Chest"),
                Category(id = 6, name = "Biceps")
            ),
            expandedExerciseId = null,
            selectedCategoryId = 1,
            searchQuery = "",
            onSearchQueryChange = {},
            onCategoryFilterClick = {},
            onCardClick = {},
            onEditClick = {},
            onDeleteClick = {}
        )
    }
}

private val previewStats = mapOf(
    1 to ExerciseStats(exerciseId = 1, prWeight = 185f, latestWeight = 175f),
    2 to ExerciseStats(exerciseId = 2, prWeight = 45f, latestWeight = 25f)
)
