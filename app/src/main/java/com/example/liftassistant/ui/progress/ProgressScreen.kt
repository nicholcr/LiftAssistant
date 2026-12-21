@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.progress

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
import com.example.liftassistant.domain.progress.Period
import com.example.liftassistant.domain.progress.PeriodComparison
import com.example.liftassistant.domain.progress.Streaks
import com.example.liftassistant.domain.progress.WeekCount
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

/** Weeks of bars in the workouts-per-week chart. */
private const val WEEKS_CHARTED = 12

/** Weeks of days in the consistency calendar. */
private const val CALENDAR_WEEKS = 26

/**
 * The Progress tab (R-PG-10..13): this week or month against the one before, workouts per week,
 * and a calendar of workout days with week streaks.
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
                tagSets = uiState.tagSets,
                recentPrs = uiState.recentPrs,
                onPrClick = navigateToExercise,
                longWorkoutCount = uiState.longWorkoutCount,
                onReviewLongWorkouts = navigateToLongWorkouts,
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
internal fun ProgressContent(
    workouts: List<WorkoutTotals>,
    modifier: Modifier = Modifier,
    tagSets: List<TagSetCount> = emptyList(),
    recentPrs: List<PrEvent> = emptyList(),
    onPrClick: (Int) -> Unit = {},
    initialPeriod: Period = Period.WEEK,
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

    var period by rememberSaveable { mutableStateOf(initialPeriod) }
    val comparison = remember(workouts, period, now) { Dashboard.compare(workouts, period, now, timeZone) }
    val weekly = remember(workouts, now) { Dashboard.weeklyCounts(workouts, now, WEEKS_CHARTED, timeZone) }
    val days = remember(workouts) { Dashboard.workoutDays(workouts, timeZone) }
    val streaks = remember(workouts, now) { Dashboard.streaks(workouts, now, timeZone) }
    val today = remember(now) { ExerciseChart.epochDay(Date(now), timeZone) }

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
            PeriodTotalsSection(period = period, onPeriodChange = { period = it }, comparison = comparison, today = today)
        }
        item(key = "weekly") {
            WeeklyChartCard(weekly = weekly)
        }
        item(key = "calendar") {
            ConsistencyCard(workoutDays = days, today = today, streaks = streaks)
        }
        if (tagSets.isNotEmpty()) {
            item(key = "tags") {
                TagBalanceCard(tagSets = tagSets)
            }
        }
        if (recentPrs.isNotEmpty()) {
            item(key = "prs") {
                RecentPrsCard(prs = recentPrs, now = now, onPrClick = onPrClick)
            }
        }
    }
}

// ---- Sets per muscle group ----

/** How many tags the balance card lists before the rest are left out. */
private const val TAGS_SHOWN = 10

/** Completed sets per tag over the last four weeks, as bars scaled to the busiest tag (R-PG-14). */
@Composable
internal fun TagBalanceCard(tagSets: List<TagSetCount>, modifier: Modifier = Modifier) {
    val shown = tagSets.take(TAGS_SHOWN)
    val most = shown.maxOf { it.sets }.coerceAtLeast(1)
    SectionCard(
        title = stringResource(R.string.progress_tags_title),
        subtitle = stringResource(R.string.progress_tags_subtitle),
        modifier = modifier
    ) {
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

/** The last PRs, newest first: exercise, weight × reps, how much it beat the old best, and when (R-PG-15). */
@Composable
internal fun RecentPrsCard(
    prs: List<PrEvent>,
    now: Long,
    onPrClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(
        title = stringResource(R.string.progress_recent_prs_title),
        subtitle = null,
        modifier = modifier
    ) {
        Column {
            prs.forEach { pr ->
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

// ---- This week / this month ----

@Composable
private fun PeriodTotalsSection(
    period: Period,
    onPeriodChange: (Period) -> Unit,
    comparison: PeriodComparison,
    today: Long,
    modifier: Modifier = Modifier
) {
    val current = comparison.current
    val previous = comparison.previous
    val isAllTime = period == Period.ALL_TIME
    val previousLabel = stringResource(
        if (period == Period.WEEK) R.string.progress_last_week else R.string.progress_last_month
    )
    val perWorkout = current.workouts.coerceAtLeast(1)
    val range = comparison.currentRange
    val caption = when (val previousRange = comparison.previousRange) {
        null -> stringResource(R.string.progress_since, formatDay(range.startDay, today))
        else -> stringResource(
            R.string.progress_range_compared,
            formatDayRange(range, today),
            formatDayRange(previousRange, today)
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small), modifier = modifier) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            Period.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == period,
                    onClick = { onPeriodChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, Period.entries.size)
                ) {
                    Text(
                        text = stringResource(
                            when (option) {
                                Period.WEEK -> R.string.progress_this_week
                                Period.MONTH -> R.string.progress_this_month
                                Period.ALL_TIME -> R.string.progress_all_time
                            }
                        ),
                        maxLines = 1
                    )
                }
            }
        }
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.extraSmall)
        )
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

/** Bars of workouts per week, this week last (drawn lighter while under way), with the average dashed. */
@Composable
private fun WeeklyChartCard(weekly: List<WeekCount>, modifier: Modifier = Modifier) {
    val average = remember(weekly) { Dashboard.averagePerWeek(weekly) }
    val averageText = String.format(Locale.getDefault(), "%.1f", average)
    SectionCard(
        title = stringResource(R.string.progress_weekly_title),
        subtitle = stringResource(R.string.progress_weekly_average, averageText, weekly.size - 1),
        modifier = modifier
    ) {
        WeeklyColumnChart(
            weekly = weekly,
            average = average,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        )
    }
}

@Composable
private fun WeeklyColumnChart(
    weekly: List<WeekCount>,
    average: Double,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = textColor)

    val maxCount = weekly.maxOf { it.count }
    val yStep = if (maxCount <= 6) 1.0 else ceil(maxCount / 4.0)
    val yMax = maxOf(3.0, ceil(maxOf(maxCount.toDouble(), average) / yStep) * yStep)

    val model = remember(weekly) {
        CartesianChartModel(
            ColumnCartesianLayerModel.build { series(x = weekly.indices.toList(), y = weekly.map { it.count }) }
        )
    }
    val barShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
    val doneBar = remember(barColor) { LineComponent(Fill(barColor), thickness = 14.dp, shape = barShape) }
    val currentBar = remember(barColor) { LineComponent(Fill(barColor.copy(alpha = 0.45f)), thickness = 14.dp, shape = barShape) }
    val lastIndex = weekly.lastIndex.toDouble()
    val columnProvider = remember(doneBar, currentBar, lastIndex) {
        object : ColumnCartesianLayer.ColumnProvider {
            override fun getColumn(entry: ColumnCartesianLayerModel.Entry, extraStore: ExtraStore) =
                if (entry.x == lastIndex) currentBar else doneBar

            override fun getWidestSeriesColumn(seriesKey: Any, seriesIndex: Int, extraStore: ExtraStore) = doneBar
        }
    }
    val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") } }
    val xFormatter = remember(weekly) {
        CartesianValueFormatter { _, value, _ ->
            weekly.getOrNull(value.roundToInt())
                ?.let { dateFormat.format(Date(ExerciseChart.dayToUtcMillis(it.weekStartDay))) }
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
    // Labels every third week, ending on this week.
    val labelOffset = weekly.lastIndex % 3

    val chart = rememberCartesianChart(
        rememberColumnCartesianLayer(
            columnProvider = columnProvider,
            rangeProvider = remember(yMax) { CartesianLayerRangeProvider.fixed(minY = 0.0, maxY = yMax) }
        ),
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
            itemPlacer = remember(labelOffset) {
                HorizontalAxis.ItemPlacer.aligned(spacing = { 3 }, offset = { labelOffset })
            }
        ),
        decorations = listOf(averageLine)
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

// ---- Consistency calendar ----

@Composable
private fun ConsistencyCard(
    workoutDays: Set<Long>,
    today: Long,
    streaks: Streaks,
    modifier: Modifier = Modifier
) {
    SectionCard(
        title = stringResource(R.string.progress_consistency_title),
        subtitle = stringResource(R.string.progress_consistency_subtitle),
        modifier = modifier
    ) {
        WorkoutCalendar(workoutDays = workoutDays, today = today)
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

/**
 * The last [CALENDAR_WEEKS] weeks as a grid: a column per week (Monday on top), a filled square
 * for each day with a workout, today outlined, month names above the week they start in.
 */
@Composable
private fun WorkoutCalendar(workoutDays: Set<Long>, today: Long, modifier: Modifier = Modifier) {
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

    val thisWeek = Dashboard.weekOf(today)
    val firstWeek = thisWeek - CALENDAR_WEEKS + 1

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val labelColumn = 28.dp
        val headerHeight = 18.dp
        val pitch = (maxWidth - labelColumn) / CALENDAR_WEEKS
        val gap = 2.dp
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight + pitch * 7)
        ) {
            val pitchPx = pitch.toPx()
            val cellPx = pitchPx - gap.toPx()
            val left = labelColumn.toPx()
            val top = headerHeight.toPx()
            val corner = CornerRadius(cellPx / 4)

            // Day names on Monday, Wednesday and Friday rows.
            listOf(0, 2, 4).forEachIndexed { i, row ->
                val layout = textMeasurer.measure(dayNames[i], labelStyle)
                drawText(layout, topLeft = Offset(0f, top + row * pitchPx + (cellPx - layout.size.height) / 2))
            }

            var lastLabelColumn = -3
            for (column in 0 until CALENDAR_WEEKS) {
                val week = firstWeek + column
                val weekStart = Dashboard.weekStartDay(week)
                // A month name over the week holding its first day, if there's room since the last one.
                val firstOfMonth = (0..6).map { weekStart + it }.firstOrNull { day ->
                    Dashboard.monthOf(day) != Dashboard.monthOf(day - 1)
                }
                if (firstOfMonth != null && column - lastLabelColumn >= 3) {
                    val name = monthFormat.format(Date(ExerciseChart.dayToUtcMillis(firstOfMonth)))
                    drawText(textMeasurer.measure(name, labelStyle), topLeft = Offset(left + column * pitchPx, 0f))
                    lastLabelColumn = column
                }
                for (row in 0..6) {
                    val day = weekStart + row
                    if (day > today) break
                    val topLeft = Offset(left + column * pitchPx, top + row * pitchPx)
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

private const val DAY = 86_400_000L

/** About four months of three or four workouts a week, for the preview and screenshot tests. */
internal fun sampleProgressWorkouts(now: Long): List<WorkoutTotals> {
    val pattern = listOf(0, 2, 4, 5) // days back within each week, varied below
    return (0 until 18).flatMap { week ->
        pattern.filterIndexed { i, _ -> (week + i) % 5 != 0 && !(week == 7) }.map { offset ->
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
