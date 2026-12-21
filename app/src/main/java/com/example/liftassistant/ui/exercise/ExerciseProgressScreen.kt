@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.exercise

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.R
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.domain.progress.ChartRange
import com.example.liftassistant.domain.progress.ExerciseChart
import com.example.liftassistant.domain.progress.ExerciseProgress
import com.example.liftassistant.domain.progress.ExerciseSession
import com.example.liftassistant.domain.progress.RepRecord
import com.example.liftassistant.domain.progress.SessionSet
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.components.EmptyState
import com.example.liftassistant.ui.components.SegmentGap
import com.example.liftassistant.ui.components.StatTile
import com.example.liftassistant.ui.components.segmentShape
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.theme.tabularNumbers
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ExerciseProgressDestination : NavigationDestination {
    override val route = "exercise_progress"
    override val titleRes = R.string.exercise_progress_title
    const val exerciseIdArg = "exerciseId"
    val routeWithArgs = "$route/{$exerciseIdArg}"

    /**
     * The same screen opened from the Progress tab's recent PRs, registered under that tab so it
     * stays selected and Back returns to the dashboard.
     */
    const val progressTabRoute = "progress_exercise_progress"
    val progressTabRouteWithArgs = "$progressTabRoute/{$exerciseIdArg}"
}

/** Rows of the best-reps table shown before "Show all". */
private const val COLLAPSED_RECORD_COUNT = 8

/**
 * The exercise's own page (R-HI-5): PR, latest weight, how often and how recently it was done,
 * the best reps at each weight, and every finished workout it was done in.
 */
@Composable
fun ExerciseProgressScreen(
    navigateToEditExercise: (Int) -> Unit,
    navigateToWorkout: (Int) -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExerciseProgressViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val uiState by viewModel.uiState.collectAsState()
    val exercise = uiState.exercise?.exercise

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LiftAssistantTopAppBar(
                title = exercise?.name ?: stringResource(ExerciseProgressDestination.titleRes),
                canNavigateBack = true,
                scrollBehavior = scrollBehavior,
                navigateUp = onNavigateUp,
                actions = {
                    // An archived exercise can't be edited: it is gone from lists and pickers.
                    if (exercise != null && !exercise.isArchived) {
                        IconButton(onClick = { navigateToEditExercise(exercise.id) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.edit_exercise)
                            )
                        }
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
            ExerciseProgressContent(
                uiState = uiState,
                onSessionClick = navigateToWorkout,
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
internal fun ExerciseProgressContent(
    uiState: ExerciseProgressUiState,
    onSessionClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    now: Long = System.currentTimeMillis()
) {
    val isBodyweight = uiState.exercise?.exercise?.isBodyweight == true
    var showAllRecords by rememberSaveable { mutableStateOf(false) }
    var metric by rememberSaveable(isBodyweight) { mutableStateOf(ExerciseChart.defaultMetric(isBodyweight)) }
    var range by rememberSaveable { mutableStateOf(ChartRange.SIX_MONTHS) }
    val records = if (showAllRecords) uiState.repRecords else uiState.repRecords.take(COLLAPSED_RECORD_COUNT)

    LazyColumn(
        contentPadding = PaddingValues(
            start = Spacing.screenMargin,
            end = Spacing.screenMargin,
            top = contentPadding.calculateTopPadding() + Spacing.small,
            bottom = contentPadding.calculateBottomPadding() + Spacing.large
        ),
        verticalArrangement = Arrangement.spacedBy(SegmentGap),
        modifier = modifier
    ) {
        item(key = "header") {
            ProgressHeader(uiState = uiState, isBodyweight = isBodyweight, now = now)
        }

        if (uiState.sessions.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Default.History,
                    title = stringResource(R.string.no_exercise_history_title),
                    message = stringResource(R.string.no_exercise_history)
                )
            }
            return@LazyColumn
        }

        item(key = "chart") {
            ExerciseProgressChartCard(
                sessions = uiState.sessions,
                isBodyweight = isBodyweight,
                metric = metric,
                onMetricChange = { metric = it },
                range = range,
                onRangeChange = { range = it },
                now = now,
                modifier = Modifier.padding(bottom = Spacing.small)
            )
        }

        item(key = "records_title") {
            SectionTitle(
                title = stringResource(R.string.best_reps_title),
                subtitle = if (uiState.repRecords.any { it.isBeaten }) {
                    stringResource(R.string.best_reps_beaten_hint)
                } else null
            )
        }
        itemsIndexed(items = records, key = { _, record -> "record_${record.weight}" }) { index, record ->
            RepRecordRow(
                record = record,
                isBodyweight = isBodyweight,
                now = now,
                shape = segmentShape(index, records.size),
                onClick = { onSessionClick(record.workoutId) }
            )
        }
        if (uiState.repRecords.size > COLLAPSED_RECORD_COUNT) {
            item(key = "records_toggle") {
                TextButton(onClick = { showAllRecords = !showAllRecords }) {
                    Text(
                        if (showAllRecords) stringResource(R.string.show_fewer)
                        else stringResource(R.string.show_all_count, uiState.repRecords.size)
                    )
                }
            }
        }

        item(key = "sessions_title") {
            SectionTitle(title = stringResource(R.string.exercise_sessions_title))
        }
        itemsIndexed(items = uiState.sessions, key = { _, session -> "session_${session.workoutId}" }) { index, session ->
            SessionRow(
                session = session,
                isBodyweight = isBodyweight,
                now = now,
                shape = segmentShape(index, uiState.sessions.size),
                onClick = { onSessionClick(session.workoutId) }
            )
        }
    }
}

/** Tags, then PR, latest weight, last done and times done as a 2 × 2 grid of tiles. */
@Composable
private fun ProgressHeader(
    uiState: ExerciseProgressUiState,
    isBodyweight: Boolean,
    now: Long,
    modifier: Modifier = Modifier
) {
    val none = stringResource(R.string.not_logged)
    val categories = uiState.exercise?.categories.orEmpty()
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.small)
    ) {
        if (categories.isNotEmpty()) {
            Text(
                text = categories.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            StatTile(
                value = uiState.stats?.prWeight?.let { formatWeight(it, isBodyweight) } ?: none,
                label = stringResource(R.string.progress_pr),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = uiState.stats?.latestWeight?.let { formatWeight(it, isBodyweight) } ?: none,
                label = stringResource(R.string.progress_latest),
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            StatTile(
                value = uiState.sessions.firstOrNull()?.date
                    ?.let { DateUtils.getRelativeTimeSpanString(it.time, now, DateUtils.DAY_IN_MILLIS).toString() }
                    ?: none,
                label = stringResource(R.string.progress_last_done),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = uiState.sessions.size.toString(),
                label = stringResource(R.string.progress_times_done),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Spacing.medium, bottom = Spacing.small)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * "155 lb   × 12   Nov 3"; faded once a heavier weight has been done for as many reps. Tap to open
 * the workout the record was set in, where a mistyped set can be corrected with Edit.
 */
@Composable
private fun RepRecordRow(
    record: RepRecord,
    isBodyweight: Boolean,
    now: Long,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClick = onClick)
                .alpha(if (record.isBeaten) 0.5f else 1f)
                .padding(horizontal = Spacing.medium, vertical = Spacing.small + Spacing.extraSmall)
        ) {
            Text(
                text = formatWeight(record.weight, isBodyweight),
                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.reps_times, record.reps),
                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatShortDate(record.date, now),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Date, workout name and every completed set; the best set on the right. Tap to open the workout. */
@Composable
private fun SessionRow(
    session: ExerciseSession,
    isBodyweight: Boolean,
    now: Long,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bw = stringResource(R.string.bodyweight_short)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(Spacing.medium)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatShortDate(session.date, now),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(
                        R.string.session_best_set,
                        formatWeightCompact(session.topWeight, isBodyweight, bw),
                        session.repsAtTopWeight
                    ),
                    style = MaterialTheme.typography.labelLarge.tabularNumbers(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = session.workoutName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = session.sets.joinToString(", ") { set ->
                    "${formatWeightCompact(set.weight, isBodyweight, bw)} × ${set.reps}"
                },
                style = MaterialTheme.typography.bodyMedium.tabularNumbers()
            )
        }
    }
}

/** "Sun, Dec 21", with the year added when it isn't the same year as [now]. */
internal fun formatShortDate(date: Date, now: Long, locale: Locale = Locale.getDefault()): String {
    val calendar = Calendar.getInstance()
    calendar.timeInMillis = now
    val thisYear = calendar.get(Calendar.YEAR)
    calendar.time = date
    val pattern = if (calendar.get(Calendar.YEAR) == thisYear) "EEE, MMM d" else "EEE, MMM d, yyyy"
    return SimpleDateFormat(pattern, locale).format(date)
}

private const val DAY = 86_400_000L

/** Sample data shared by the preview and the screenshot test. */
internal fun sampleExerciseProgressUiState(now: Long): ExerciseProgressUiState {
    fun session(id: Int, daysAgo: Int, name: String, vararg sets: Pair<Float, Int>) = ExerciseSession(
        workoutId = id,
        workoutName = name,
        date = Date(now - daysAgo * DAY),
        sets = sets.map { (weight, reps) -> SessionSet(weight, reps) }
    )
    // Recent sessions as written; older ones climb from 125 to 145 lb about every ten days.
    val recent = listOf(
        session(16, 2, "Upper A", 135f to 10, 155f to 12, 155f to 10, 155f to 9),
        session(15, 6, "Upper A", 135f to 10, 155f to 10, 155f to 9, 155f to 8),
        session(14, 9, "Upper B", 135f to 12, 145f to 12, 145f to 11),
        session(13, 13, "Upper A", 135f to 10, 150f to 8, 150f to 8, 150f to 7),
        session(12, 16, "Upper B", 135f to 15, 135f to 12, 135f to 11),
    )
    val older = (11 downTo 1).map { id ->
        val weight = 125f + (id / 2) * 5f
        session(id, 16 + (12 - id) * 11, if (id % 2 == 0) "Upper A" else "Upper B", weight to 10, weight to 9, weight to 8)
    }
    val sessions = recent + older
    return ExerciseProgressUiState(
        exercise = ExerciseWithCategories(
            exercise = Exercise(id = 1, name = "Bench Press"),
            categories = listOf(Category(1, "Chest"), Category(2, "Push"))
        ),
        stats = ExerciseStats(1, 155f, 155f),
        sessions = sessions,
        repRecords = ExerciseProgress.bestRepsByWeight(sessions),
        isLoading = false
    )
}

@Preview(showBackground = true)
@Composable
private fun ExerciseProgressPreview() {
    LiftAssistantTheme {
        val now = System.currentTimeMillis()
        ExerciseProgressContent(uiState = sampleExerciseProgressUiState(now), onSessionClick = {}, now = now)
    }
}
