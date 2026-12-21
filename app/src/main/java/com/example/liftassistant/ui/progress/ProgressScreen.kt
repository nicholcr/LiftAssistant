@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.progress

import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.example.liftassistant.domain.progress.ChartStyle
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.Dp
import com.example.liftassistant.domain.progress.RangeSelection
import com.example.liftassistant.domain.progress.RangePreset
import com.example.liftassistant.domain.progress.ProgressRanges
import com.example.liftassistant.domain.progress.ProgressRange
import com.example.liftassistant.domain.progress.Granularity
import com.example.liftassistant.domain.progress.Bucket
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.TextButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
import com.example.liftassistant.domain.progress.DayRange
import com.example.liftassistant.ui.theme.extendedColors
import com.example.liftassistant.ui.exercise.formatWeight
import com.example.liftassistant.ui.exercise.formatShortDate
import com.example.liftassistant.domain.workout.ExerciseCardRules
import com.example.liftassistant.domain.progress.PrEvent
import com.example.liftassistant.data.TagSetCount
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.R
import com.example.liftassistant.data.WorkoutTotals
import com.example.liftassistant.domain.progress.Dashboard
import com.example.liftassistant.domain.progress.ExerciseChart
import com.example.liftassistant.domain.progress.PeriodComparison
import com.example.liftassistant.domain.progress.Streaks
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.components.EmptyState
import com.example.liftassistant.ui.formatDuration
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.theme.tabularNumbers
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLineComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.DashedShape
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Position
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.common.component.TextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.roundToInt

object ProgressDestination : NavigationDestination {
    override val route = "progress"
    override val titleRes = R.string.progress_title
}

/**
 * The Progress tab (R-PG-10..17): totals for a chosen range against the period before, workouts
 * per day, week or month, a calendar of workout days with week streaks, sets per tag and PRs.
 */
@Composable
fun ProgressScreen(
    navigateToExercise: (Int) -> Unit,
    navigateToLongWorkouts: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProgressViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LiftAssistantTopAppBar(
                title = stringResource(ProgressDestination.titleRes),
                canNavigateBack = false,
                scrollBehavior = scrollBehavior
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
            ProgressContent(
                workouts = uiState.workouts,
                selection = uiState.selection,
                onSelect = viewModel::select,
                tagSets = uiState.tagSets,
                prs = uiState.prs,
                onPrClick = navigateToExercise,
                longWorkoutCount = uiState.longWorkoutCount,
                onReviewLongWorkouts = navigateToLongWorkouts,
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Everything on the tab follows the selected range except the streaks, which are about now.
 * [tagSets] and [prs] must already be limited to the range.
 */
@Composable
internal fun ProgressContent(
    workouts: List<WorkoutTotals>,
    modifier: Modifier = Modifier,
    selection: RangeSelection = RangeSelection(),
    onSelect: (RangeSelection) -> Unit = {},
    tagSets: List<TagSetCount> = emptyList(),
    prs: List<PrEvent> = emptyList(),
    onPrClick: (Int) -> Unit = {},
    longWorkoutCount: Int = 0,
    onReviewLongWorkouts: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    now: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault()
) {
    if (workouts.isEmpty()) {
        Box(modifier = modifier.padding(contentPadding)) {
            EmptyState(
                icon = Icons.Default.Insights,
                title = stringResource(R.string.progress_empty_title),
                message = stringResource(R.string.progress_empty_message)
            )
        }
        return
    }

    val today = remember(now, timeZone) { ExerciseChart.epochDay(Date(now), timeZone) }
    val firstDay = remember(workouts, timeZone) { ExerciseChart.epochDay(workouts.first().date, timeZone) }
    val range = remember(selection, today, firstDay) { ProgressRanges.resolve(selection, today, firstDay) }
    val comparison = remember(workouts, range) { ProgressRanges.compare(workouts, range, timeZone) }
    val style = remember(range) { ProgressRanges.chartStyle(range.days) }
    val buckets = remember(workouts, range, style) {
        ProgressRanges.buckets(workouts, range.days, style.granularity, timeZone)
    }
    val days = remember(workouts) { Dashboard.workoutDays(workouts, timeZone) }
    val streaks = remember(workouts, now) { Dashboard.streaks(workouts, now, timeZone) }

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
        if (longWorkoutCount > 0) {
            item(key = "long_workouts") {
                LongWorkoutsBanner(count = longWorkoutCount, onReview = onReviewLongWorkouts)
            }
        }
        item(key = "totals") {
            RangeTotalsSection(range = range, onSelect = onSelect, comparison = comparison, today = today)
        }
        item(key = "frequency") {
            FrequencyChartCard(buckets = buckets, style = style, today = today)
        }
        item(key = "calendar") {
            ConsistencyCard(workoutDays = days, range = range.days, today = today, streaks = streaks)
        }
        item(key = "tags") {
            TagBalanceCard(tagSets = tagSets)
        }
        if (prs.isNotEmpty()) {
            item(key = "prs") {
                RecentPrsCard(prs = prs, now = now, onPrClick = onPrClick)
            }
        }
    }
}

// ---- Sets per muscle group ----

/** How many tags the balance card lists before the rest are left out. */
private const val TAGS_SHOWN = 10

/** Completed sets per tag in the range, as bars scaled to the busiest tag (R-PG-14). */
@Composable
internal fun TagBalanceCard(tagSets: List<TagSetCount>, modifier: Modifier = Modifier) {
    val shown = tagSets.take(TAGS_SHOWN)
    val most = (shown.maxOfOrNull { it.sets } ?: 0).coerceAtLeast(1)
    SectionCard(
        title = stringResource(R.string.progress_tags_title),
        subtitle = stringResource(R.string.progress_tags_subtitle),
        modifier = modifier
    ) {
        if (shown.isEmpty()) {
            Text(
                text = stringResource(R.string.progress_tags_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            shown.forEach { tag ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tag.tag,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(96.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth(tag.sets.toFloat() / most)
                                .height(14.dp)
                        ) {}
                    }
                    Text(
                        text = tag.sets.toString(),
                        style = MaterialTheme.typography.labelLarge.tabularNumbers(),
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(40.dp)
                    )
                }
            }
        }
    }
}

// ---- Recent PRs ----

/** How many PRs the card lists. */
private const val PRS_SHOWN = 10

/** The range's PRs, newest first: exercise, weight × reps, how much it beat the old best, and when (R-PG-15). */
@Composable
internal fun RecentPrsCard(
    prs: List<PrEvent>,
    now: Long,
    onPrClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(
        title = stringResource(R.string.progress_recent_prs_title),
        subtitle = if (prs.size > PRS_SHOWN) {
            pluralStringResource(R.plurals.progress_prs_count, prs.size, prs.size, PRS_SHOWN)
        } else null,
        modifier = modifier
    ) {
        Column {
            prs.take(PRS_SHOWN).forEach { pr ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onPrClick(pr.exerciseId) }
                        .padding(vertical = Spacing.small)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.extendedColors.record,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = Spacing.small)
                    ) {
                        Text(
                            text = pr.exerciseName,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatShortDate(pr.date, now),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(
                                R.string.progress_pr_set,
                                formatWeight(pr.weight, pr.isBodyweight),
                                pr.reps
                            ),
                            style = MaterialTheme.typography.titleMedium.tabularNumbers()
                        )
                        Text(
                            text = stringResource(
                                R.string.progress_pr_gain,
                                ExerciseCardRules.formatWeight(pr.weight - pr.previousBest)
                            ),
                            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                            color = MaterialTheme.extendedColors.record
                        )
                    }
                }
            }
        }
    }
}

// ---- Range bar and totals ----

/** The quick choices, in order, with their chip labels. */
private val presetLabels = listOf(
    RangePreset.WEEK to R.string.progress_range_week,
    RangePreset.MONTH to R.string.progress_range_month,
    RangePreset.THREE_MONTHS to R.string.progress_range_3_months,
    RangePreset.YEAR to R.string.progress_range_year,
    RangePreset.ALL_TIME to R.string.progress_all_time
)

/**
 * Preset chips, the range's dates between ‹ › arrows (tap the dates for a calendar), and four tiles
 * comparing the range with the equally long period before it (R-PG-11).
 */
@Composable
private fun RangeTotalsSection(
    range: ProgressRange,
    onSelect: (RangeSelection) -> Unit,
    comparison: PeriodComparison,
    today: Long,
    modifier: Modifier = Modifier
) {
    val current = comparison.current
    val previous = comparison.previous
    val isAllTime = range.previous == null
    val previousLabel = stringResource(R.string.progress_previous)
    val perWorkout = current.workouts.coerceAtLeast(1)
    var pickingDates by rememberSaveable { mutableStateOf(false) }
    val selection = range.selection

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small), modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            presetLabels.forEach { (preset, label) ->
                FilterChip(
                    selected = selection.preset == preset,
                    onClick = { onSelect(RangeSelection(preset)) },
                    label = { Text(stringResource(label)) }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!isAllTime) {
                IconButton(
                    onClick = { onSelect(selection.copy(offset = selection.offset + 1)) },
                    enabled = range.canStepBack
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.progress_range_earlier))
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { pickingDates = true }
                    .padding(vertical = Spacing.extraSmall)
            ) {
                // The dates open a calendar for a custom range, so they carry a calendar icon.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = stringResource(R.string.progress_range_custom),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(end = Spacing.small)
                            .size(18.dp)
                    )
                    Text(
                        text = if (isAllTime) {
                            stringResource(R.string.progress_since, formatDay(range.days.startDay, today))
                        } else formatDayRange(range.days, today),
                        style = MaterialTheme.typography.titleMedium.tabularNumbers()
                    )
                }
                range.previous?.let { before ->
                    Text(
                        text = stringResource(R.string.progress_compared_with, formatDayRange(before, today)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!isAllTime) {
                IconButton(
                    onClick = { onSelect(selection.copy(offset = selection.offset - 1)) },
                    enabled = range.canStepForward
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.progress_range_later))
                }
            }
        }
        // All time has nothing to compare with, so its tiles show averages instead.
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            ComparisonTile(
                value = current.workouts.toString(),
                label = stringResource(R.string.progress_workouts),
                comparison = if (isAllTime) {
                    stringResource(
                        R.string.progress_avg_per_week,
                        String.format(Locale.getDefault(), "%.1f", current.workouts.toDouble() / comparison.weeks)
                    )
                } else "$previousLabel ${previous.workouts}",
                modifier = Modifier.weight(1f)
            )
            ComparisonTile(
                value = formatDuration(current.durationMillis),
                label = stringResource(R.string.progress_time),
                comparison = if (isAllTime) {
                    stringResource(R.string.progress_avg_per_workout, formatDuration(current.durationMillis / perWorkout))
                } else "$previousLabel ${formatDuration(previous.durationMillis)}",
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            ComparisonTile(
                value = current.sets.toString(),
                label = stringResource(R.string.summary_sets),
                comparison = if (isAllTime) {
                    stringResource(R.string.progress_avg_per_workout, (current.sets.toDouble() / perWorkout).roundToInt().toString())
                } else "$previousLabel ${previous.sets}",
                modifier = Modifier.weight(1f)
            )
            ComparisonTile(
                value = formatVolume(current.volume),
                label = stringResource(R.string.summary_volume),
                comparison = if (isAllTime) {
                    stringResource(R.string.progress_avg_per_workout, formatVolume(current.volume / perWorkout))
                } else "$previousLabel ${formatVolume(previous.volume)}",
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (pickingDates) {
        RangePickerDialog(
            initial = range.days,
            today = today,
            onConfirm = { picked ->
                pickingDates = false
                onSelect(RangeSelection(RangePreset.CUSTOM, custom = picked))
            },
            onDismiss = { pickingDates = false }
        )
    }
}

/** A calendar to pick any range up to today; a single tapped day is a one-day range. */
@Composable
private fun RangePickerDialog(
    initial: DayRange,
    today: Long,
    onConfirm: (DayRange) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = ExerciseChart.dayToUtcMillis(initial.startDay),
        initialSelectedEndDateMillis = ExerciseChart.dayToUtcMillis(minOf(initial.endDay, today)),
        selectableDates = remember(today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = Math.floorDiv(utcTimeMillis, DAY) <= today
            }
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val start = state.selectedStartDateMillis?.let { Math.floorDiv(it, DAY) }
                    if (start != null) {
                        val end = state.selectedEndDateMillis?.let { Math.floorDiv(it, DAY) } ?: start
                        onConfirm(DayRange(start, end))
                    }
                },
                enabled = state.selectedStartDateMillis != null
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    ) {
        DateRangePicker(
            state = state,
            showModeToggle = false,
            modifier = Modifier.height(480.dp)
        )
    }
}

/** A stat tile with the previous period's value underneath: "4 / Workouts / Last week 3". */
@Composable
private fun ComparisonTile(
    value: String,
    label: String,
    comparison: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small + Spacing.extraSmall)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = comparison,
                style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = Spacing.extraSmall)
            )
        }
    }
}

/** An epoch day as "Dec 21", or "Dec 21, 2025" when it isn't in the same year as [today]. */
internal fun formatDay(day: Long, today: Long, locale: Locale = Locale.getDefault()): String {
    val utc = TimeZone.getTimeZone("UTC")
    val sameYear = Dashboard.monthOf(day) / 12 == Dashboard.monthOf(today) / 12
    return SimpleDateFormat(if (sameYear) "MMM d" else "MMM d, yyyy", locale)
        .apply { timeZone = utc }
        .format(Date(ExerciseChart.dayToUtcMillis(day)))
}

/** "Dec 15 – Dec 21". */
internal fun formatDayRange(range: DayRange, today: Long, locale: Locale = Locale.getDefault()): String =
    "${formatDay(range.startDay, today, locale)} – ${formatDay(range.endDay, today, locale)}"

/** "12,340", or "212k" once it no longer fits a half-width tile. */
private fun formatVolume(volume: Double): String =
    if (volume >= 100_000) "${(volume / 1000).roundToInt()}k"
    else NumberFormat.getIntegerInstance().format(volume.roundToInt())

// ---- Workouts per week ----

@Composable
private fun SectionCard(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
            modifier = Modifier.padding(Spacing.medium)
        ) {
            Column {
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
            content()
        }
    }
}

/**
 * How often you trained in the range (R-PG-12): day dots for a week, weekly bars up to about six
 * months, and a smoothed weekly trend over faint weekly bars for longer ranges.
 */
@Composable
private fun FrequencyChartCard(
    buckets: List<Bucket>,
    style: ChartStyle,
    today: Long,
    modifier: Modifier = Modifier
) {
    if (style == ChartStyle.DAY_STRIP) {
        val past = buckets.filter { it.startDay <= today }
        SectionCard(
            title = stringResource(R.string.progress_workout_days_title),
            subtitle = stringResource(
                R.string.progress_workout_days_count,
                past.count { it.count > 0 },
                past.size
            ),
            modifier = modifier
        ) {
            DayStrip(days = buckets, today = today)
        }
        return
    }

    val average = remember(buckets, today) { ProgressRanges.average(buckets, Granularity.WEEK, today) }
    val averageText = String.format(Locale.getDefault(), "%.1f", average)
    val trend = remember(buckets, today, style) {
        if (style == ChartStyle.WEEK_TREND) ProgressRanges.movingAverage(buckets, today) else null
    }
    SectionCard(
        title = stringResource(R.string.progress_weekly_title),
        subtitle = if (trend != null) {
            stringResource(R.string.progress_trend_subtitle, ProgressRanges.TREND_WINDOW, averageText)
        } else stringResource(R.string.progress_per_week_average, averageText),
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            // Size bars to the width, so the chart never has to shrink to fit (which made many
            // bars hairline-thin). The y-axis labels take about 32 dp.
            val pitch = (maxWidth - 32.dp) / buckets.size.coerceAtLeast(1)
            val thickness = (pitch * 0.6f).coerceIn(2.dp, 14.dp)
            WeeklyChart(
                buckets = buckets,
                currentIndex = remember(buckets, today) {
                    ProgressRanges.currentBucketIndex(buckets, Granularity.WEEK, today)
                },
                average = average,
                trend = trend,
                thickness = thickness,
                spacing = (pitch - thickness).coerceAtLeast(1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
        }
    }
}

/** Mon to Sun as dots, filled on workout days, today outlined, days ahead faded. */
@Composable
private fun DayStrip(days: List<Bucket>, today: Long, modifier: Modifier = Modifier) {
    val dayFormat = remember { SimpleDateFormat("EEE", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") } }
    val dateFormat = remember { SimpleDateFormat("d", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") } }
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        days.forEach { day ->
            val date = Date(ExerciseChart.dayToUtcMillis(day.startDay))
            val isFuture = day.startDay > today
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
                modifier = Modifier.alpha(if (isFuture) 0.4f else 1f)
            ) {
                Text(
                    text = dayFormat.format(date),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = CircleShape,
                    color = if (day.count > 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    border = if (day.startDay == today) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                    } else null,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = dateFormat.format(date),
                            style = MaterialTheme.typography.labelLarge.tabularNumbers(),
                            color = if (day.count > 0) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Weekly bars with the average dashed; with a [trend], the bars go faint behind a line of the
 * moving average so the direction stands out.
 */
@Composable
private fun WeeklyChart(
    buckets: List<Bucket>,
    currentIndex: Int,
    average: Double,
    trend: List<Double?>?,
    thickness: Dp,
    spacing: Dp,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = textColor)

    val maxCount = buckets.maxOf { it.count }
    val yStep = if (maxCount <= 6) 1.0 else ceil(maxCount / 4.0)
    val yMax = maxOf(3.0, ceil(maxOf(maxCount.toDouble(), average) / yStep) * yStep)

    // The trend line starts at the first finished week; Vico needs at least one point.
    val trendPoints = remember(trend) {
        trend?.mapIndexedNotNull { i, value -> value?.let { i to it } }?.takeIf { it.isNotEmpty() }
    }
    val model = remember(buckets, trendPoints) {
        val columns = ColumnCartesianLayerModel.build { series(x = buckets.indices.toList(), y = buckets.map { it.count }) }
        if (trendPoints == null) CartesianChartModel(columns)
        else CartesianChartModel(
            columns,
            LineCartesianLayerModel.build { series(x = trendPoints.map { it.first }, y = trendPoints.map { it.second }) }
        )
    }
    val barAlpha = if (trendPoints != null) 0.25f else 1f
    val barShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
    val doneBar = remember(barColor, thickness, barAlpha) {
        LineComponent(Fill(barColor.copy(alpha = barAlpha)), thickness = thickness, shape = barShape)
    }
    val currentBar = remember(barColor, thickness, barAlpha) {
        LineComponent(Fill(barColor.copy(alpha = 0.45f * barAlpha)), thickness = thickness, shape = barShape)
    }
    val current = currentIndex.toDouble()
    val columnProvider = remember(doneBar, currentBar, current) {
        object : ColumnCartesianLayer.ColumnProvider {
            override fun getColumn(entry: ColumnCartesianLayerModel.Entry, extraStore: ExtraStore) =
                if (entry.x == current) currentBar else doneBar

            override fun getWidestSeriesColumn(seriesKey: Any, seriesIndex: Int, extraStore: ExtraStore) = doneBar
        }
    }
    val spansYears = Dashboard.monthOf(buckets.first().startDay) / 12 != Dashboard.monthOf(buckets.last().startDay) / 12
    val dateFormat = remember(spansYears, trendPoints != null) {
        val pattern = when {
            trendPoints == null -> "MMM d"
            spansYears -> "MMM yy"
            else -> "MMM"
        }
        SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") }
    }
    val xFormatter = remember(buckets, dateFormat) {
        CartesianValueFormatter { _, value, _ ->
            buckets.getOrNull(value.roundToInt())
                ?.let { dateFormat.format(Date(ExerciseChart.dayToUtcMillis(it.startDay))) }
                .orEmpty()
        }
    }
    val averageLine = remember(average, textColor, labelStyle) {
        HorizontalLine(
            y = { average },
            line = LineComponent(Fill(textColor), thickness = 1.dp, shape = DashedShape()),
            labelComponent = TextComponent(labelStyle),
            label = { String.format(Locale.getDefault(), "%.1f", average) },
            horizontalLabelPosition = Position.Horizontal.End
        )
    }
    // About four labels, ending on the last bar.
    val labelSpacing = maxOf(1, ceil(buckets.size / 4.0).toInt())
    val labelOffset = buckets.lastIndex % labelSpacing
    val rangeProvider = remember(yMax) { CartesianLayerRangeProvider.fixed(minY = 0.0, maxY = yMax) }

    val columnLayer = rememberColumnCartesianLayer(
        columnProvider = columnProvider,
        groupSpacing = spacing,
        rangeProvider = rangeProvider
    )
    val lineLayer = rememberLineCartesianLayer(
        lineProvider = LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.rememberLine(
                fill = remember(barColor) { LineCartesianLayer.LineFill.single(Fill(barColor)) },
                stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 3.dp),
                areaFill = null,
                interpolator = LineCartesianLayer.Interpolator.cubic()
            )
        ),
        // Match the bars' pitch, or the line's default spacing widens the chart and the
        // content zoom shrinks the bars back to hairlines.
        pointSpacing = thickness + spacing,
        rangeProvider = rangeProvider
    )
    // rememberCartesianChart remembers with the layers spread as keys, so a different number of
    // layers would shift the slot table and crash on recomposition (Month <-> Year). Give each
    // layer count its own group.
    key(trendPoints != null) {
        val chart = rememberCartesianChart(
            *(if (trendPoints != null) arrayOf(columnLayer, lineLayer) else arrayOf(columnLayer)),
            startAxis = VerticalAxis.rememberStart(
                line = null,
                label = rememberAxisLabelComponent(style = labelStyle),
                valueFormatter = remember { CartesianValueFormatter.decimal(decimalCount = 0) },
                tick = null,
                guideline = rememberAxisGuidelineComponent(fill = Fill(gridColor)),
                itemPlacer = remember(yStep) { VerticalAxis.ItemPlacer.step(step = { yStep }) }
            ),
            bottomAxis = HorizontalAxis.rememberBottom(
                line = rememberAxisLineComponent(fill = Fill(gridColor)),
                label = rememberAxisLabelComponent(style = labelStyle),
                valueFormatter = xFormatter,
                tick = null,
                guideline = null,
                itemPlacer = remember(labelSpacing, labelOffset) {
                    HorizontalAxis.ItemPlacer.aligned(spacing = { labelSpacing }, offset = { labelOffset })
                }
            ),
            decorations = if (average > 0 && trendPoints == null) listOf(averageLine) else emptyList()
        )
        CartesianChartHost(
            chart = chart,
            model = model,
            modifier = modifier,
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            zoomState = rememberVicoZoomState(
                zoomEnabled = false,
                initialZoom = Zoom.Content,
                minZoom = Zoom.Content,
                maxZoom = Zoom.Content
            )
        )
    }
}

// ---- Consistency calendar ----

@Composable
private fun ConsistencyCard(
    workoutDays: Set<Long>,
    range: DayRange,
    today: Long,
    streaks: Streaks,
    modifier: Modifier = Modifier
) {
    // A single week is already shown day by day in the chart above, so it gets no calendar.
    val showCalendar = Dashboard.weekOf(range.endDay) > Dashboard.weekOf(range.startDay)
    SectionCard(
        title = stringResource(R.string.progress_consistency_title),
        subtitle = if (showCalendar) stringResource(R.string.progress_consistency_subtitle) else null,
        modifier = modifier
    ) {
        if (showCalendar) {
            WorkoutCalendar(workoutDays = workoutDays, range = range, today = today)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            StreakTile(
                weeks = streaks.current,
                label = stringResource(R.string.progress_current_streak),
                modifier = Modifier.weight(1f)
            )
            StreakTile(
                weeks = streaks.longest,
                label = stringResource(R.string.progress_longest_streak),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StreakTile(weeks: Int, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small)) {
            Text(
                text = pluralStringResource(R.plurals.progress_weeks, weeks, weeks),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Squares never grow past this, so a one-week range doesn't fill the card with one column. */
private val MAX_CELL_PITCH = 22.dp

/** Squares never shrink past this; longer ranges scroll sideways, opening on the latest weeks. */
private val MIN_CELL_PITCH = 11.dp

/**
 * The range's weeks as a grid: a column per week (Monday on top), a filled square for each day
 * with a workout, today outlined, month names above the week they start in. Days outside the
 * range or after today are left blank.
 */
@Composable
private fun WorkoutCalendar(workoutDays: Set<Long>, range: DayRange, today: Long, modifier: Modifier = Modifier) {
    val filled = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val todayOutline = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val textMeasurer = rememberTextMeasurer()
    val monthFormat = remember { SimpleDateFormat("MMM", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") } }
    val dayNames = listOf(
        stringResource(R.string.progress_day_mon),
        stringResource(R.string.progress_day_wed),
        stringResource(R.string.progress_day_fri)
    )

    val firstWeek = Dashboard.weekOf(range.startDay)
    val weeks = (Dashboard.weekOf(range.endDay) - firstWeek + 1).toInt()
    val scroll = rememberScrollState()
    LaunchedEffect(range) { scroll.scrollTo(scroll.maxValue) }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val labelColumn = 28.dp
        val headerHeight = 18.dp
        val pitch = ((maxWidth - labelColumn) / weeks).coerceIn(MIN_CELL_PITCH, MAX_CELL_PITCH)
        val gap = 2.dp
        Row {
            Canvas(
                modifier = Modifier
                    .width(labelColumn)
                    .height(headerHeight + pitch * 7)
            ) {
                val pitchPx = pitch.toPx()
                val cellPx = pitchPx - gap.toPx()
                val top = headerHeight.toPx()
                // Day names on Monday, Wednesday and Friday rows.
                listOf(0, 2, 4).forEachIndexed { i, row ->
                    val layout = textMeasurer.measure(dayNames[i], labelStyle)
                    drawText(layout, topLeft = Offset(0f, top + row * pitchPx + (cellPx - layout.size.height) / 2))
                }
            }
            Box(modifier = Modifier.horizontalScroll(scroll)) {
                Canvas(
                    modifier = Modifier
                        .width(pitch * weeks)
                        .height(headerHeight + pitch * 7)
                ) {
                    val pitchPx = pitch.toPx()
                    val cellPx = pitchPx - gap.toPx()
                    val top = headerHeight.toPx()
                    val corner = CornerRadius(cellPx / 4)

                    var lastLabelColumn = -3
                    for (column in 0 until weeks) {
                        val weekStart = Dashboard.weekStartDay(firstWeek + column)
                        // A month name over the week holding its first day, if there's room since the last one.
                        val firstOfMonth = (0..6).map { weekStart + it }.firstOrNull { day ->
                            Dashboard.monthOf(day) != Dashboard.monthOf(day - 1) &&
                                day in range.startDay..minOf(range.endDay, today)
                        } ?: range.startDay.takeIf { column == 0 }
                        if (firstOfMonth != null && column - lastLabelColumn >= 3) {
                            val name = monthFormat.format(Date(ExerciseChart.dayToUtcMillis(firstOfMonth)))
                            drawText(textMeasurer.measure(name, labelStyle), topLeft = Offset(column * pitchPx, 0f))
                            lastLabelColumn = column
                        }
                        for (row in 0..6) {
                            val day = weekStart + row
                            if (day > today || day < range.startDay || day > range.endDay) continue
                            val topLeft = Offset(column * pitchPx, top + row * pitchPx)
                            drawRoundRect(
                                color = if (day in workoutDays) filled else empty,
                                topLeft = topLeft,
                                size = Size(cellPx, cellPx),
                                cornerRadius = corner
                            )
                            if (day == today) {
                                drawRoundRect(
                                    color = todayOutline,
                                    topLeft = topLeft,
                                    size = Size(cellPx, cellPx),
                                    cornerRadius = corner,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val DAY = 86_400_000L

/** About four months of three or four workouts a week, for the preview and screenshot tests. */
internal fun sampleProgressWorkouts(now: Long): List<WorkoutTotals> {
    val pattern = listOf(0, 2, 4, 5) // days back within each week, varied below
    // Ten months back, sparser further back so the long-range trend has a shape.
    return (0 until 44).flatMap { week ->
        pattern.filterIndexed { i, _ ->
            when {
                week < 18 -> (week + i) % 5 != 0 && week != 7
                week < 30 -> (week + i) % 3 != 0 && i != 3
                else -> i == 0 || (i == 1 && week % 3 == 0)
            }
        }.map { offset ->
            val start = now - (week * 7L + offset + 1) * DAY - 5 * 3_600_000L
            WorkoutTotals(
                workoutId = week * 10 + offset,
                date = Date(start),
                endTime = Date(start + (50 + (week * 7 + offset) % 25) * 60_000L),
                completedSets = 14 + (week + offset) % 8,
                volume = 9_000.0 + ((week * 13 + offset * 7) % 20) * 400.0
            )
        }
    }.sortedBy { it.date }
}

/** Four weeks of sets per tag, for the preview and screenshot tests. */
internal fun sampleTagSets(): List<TagSetCount> = listOf(
    TagSetCount("Chest", 36),
    TagSetCount("Back", 34),
    TagSetCount("Legs", 30),
    TagSetCount("Shoulders", 22),
    TagSetCount("Triceps", 15),
    TagSetCount("Biceps", 12),
    TagSetCount("Core", 6),
)

/** Recent PRs, newest first, for the preview and screenshot tests. */
internal fun sampleRecentPrs(now: Long): List<PrEvent> {
    fun pr(id: Int, name: String, daysAgo: Int, weight: Float, reps: Int, was: Float, bw: Boolean = false) =
        PrEvent(id, name, bw, workoutId = 100 - daysAgo, date = Date(now - daysAgo * DAY), weight = weight,
            reps = reps, previousBest = was)
    return listOf(
        pr(1, "Bench Press", 1, 190f, 6, 185f),
        pr(2, "Chin-up", 1, 30f, 5, 25f, bw = true),
        pr(3, "Squat", 3, 245f, 5, 235f),
        pr(4, "Romanian Deadlift", 8, 205f, 8, 195f),
        pr(5, "Overhead Press", 15, 115f, 5, 110f),
    )
}
