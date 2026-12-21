package com.example.liftassistant.ui.progress

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.R
import com.example.liftassistant.domain.progress.LongWorkout
import com.example.liftassistant.domain.progress.LongWorkouts
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.components.EmptyState
import com.example.liftassistant.ui.exercise.formatShortDate
import com.example.liftassistant.ui.formatDuration
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.theme.tabularNumbers
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

object LongWorkoutsDestination : NavigationDestination {
    override val route = "long_workouts"
    override val titleRes = R.string.long_workouts_title
}

/** Workouts left running for hours or days, with a fix for each end time (R-PG-17). */
@Composable
fun LongWorkoutsScreen(
    navigateToWorkout: (Int) -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LongWorkoutsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalContext.current.resources

    val fix: (List<LongWorkout>) -> Unit = { workouts ->
        viewModel.fix(workouts)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = resources.getQuantityString(R.plurals.long_workouts_fixed, workouts.size, workouts.size),
                actionLabel = resources.getString(R.string.undo),
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoLastFix()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            LiftAssistantTopAppBar(
                title = stringResource(LongWorkoutsDestination.titleRes),
                canNavigateBack = true,
                navigateUp = onNavigateUp
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LongWorkoutsContent(
                workouts = uiState.workouts,
                onFix = { fix(listOf(it)) },
                onFixAll = { fix(uiState.workouts) },
                onOpen = { navigateToWorkout(it.timing.workoutId) },
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
internal fun LongWorkoutsContent(
    workouts: List<LongWorkout>,
    onFix: (LongWorkout) -> Unit,
    onFixAll: () -> Unit,
    onOpen: (LongWorkout) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    now: Long = System.currentTimeMillis()
) {
    if (workouts.isEmpty()) {
        Box(modifier = modifier.padding(contentPadding)) {
            EmptyState(
                icon = Icons.Default.CheckCircle,
                title = stringResource(R.string.long_workouts_empty_title),
                message = stringResource(R.string.long_workouts_empty_message, LongWorkouts.THRESHOLD_MILLIS / 3_600_000L)
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(
            start = Spacing.screenMargin,
            end = Spacing.screenMargin,
            top = contentPadding.calculateTopPadding() + Spacing.small,
            bottom = contentPadding.calculateBottomPadding() + Spacing.large
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.listGap),
        modifier = modifier
    ) {
        item(key = "intro") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Text(
                    text = stringResource(R.string.long_workouts_intro, LongWorkouts.THRESHOLD_MILLIS / 3_600_000L),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (workouts.size > 1) {
                    Button(onClick = onFixAll) {
                        Text(stringResource(R.string.long_workouts_fix_all, workouts.size))
                    }
                }
            }
        }
        items(items = workouts, key = { it.timing.workoutId }) { workout ->
            LongWorkoutCard(workout = workout, now = now, onFix = { onFix(workout) }, onOpen = { onOpen(workout) })
        }
    }
}

/** "Upper A · Sat, Dec 13 / 2d 3h → 1h 12m / 5 min after your last set at 6:37 PM". */
@Composable
private fun LongWorkoutCard(
    workout: LongWorkout,
    now: Long,
    onFix: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timing = workout.timing
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
            modifier = Modifier.padding(Spacing.medium)
        ) {
            Text(text = timing.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = formatShortDate(timing.date, now),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                modifier = Modifier.padding(top = Spacing.small)
            ) {
                Text(
                    text = formatLongDuration(workout.recordedMillis),
                    style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = TextDecoration.LineThrough
                )
                Text(text = "→", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = formatDuration(workout.suggestedMillis),
                    style = MaterialTheme.typography.titleLarge.tabularNumbers(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = if (workout.isEstimate) {
                    stringResource(R.string.long_workouts_estimate)
                } else {
                    stringResource(
                        R.string.long_workouts_after_last_set,
                        LongWorkouts.AFTER_LAST_SET_MILLIS / 60_000L,
                        DateFormat.getTimeInstance(DateFormat.SHORT).format(timing.lastSetAt ?: Date(0))
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                modifier = Modifier.padding(top = Spacing.small)
            ) {
                FilledTonalButton(onClick = onFix) { Text(stringResource(R.string.long_workouts_fix)) }
                TextButton(onClick = onOpen) { Text(stringResource(R.string.long_workouts_open)) }
            }
        }
    }
}

/** "2d 3h" past a day, otherwise "7h 40m". */
internal fun formatLongDuration(millis: Long): String {
    val totalHours = millis / 3_600_000L
    return if (totalHours >= 24) "${totalHours / 24}d ${totalHours % 24}h" else formatDuration(millis)
}

/** Progress tab banner: "2 workouts ran over 4 hours" with a Review button. */
@Composable
internal fun LongWorkoutsBanner(count: Int, onReview: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = Spacing.medium, end = Spacing.small, top = Spacing.small, bottom = Spacing.small)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pluralStringResource(
                        R.plurals.long_workouts_banner, count, count, LongWorkouts.THRESHOLD_MILLIS / 3_600_000L
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = stringResource(R.string.long_workouts_banner_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            TextButton(onClick = onReview, modifier = Modifier.padding(start = 4.dp)) {
                Text(stringResource(R.string.long_workouts_review))
            }
        }
    }
}
