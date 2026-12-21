package com.example.liftassistant.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.liftassistant.R
import com.example.liftassistant.domain.progress.ChartPoint
import com.example.liftassistant.domain.progress.ChartRange
import com.example.liftassistant.domain.progress.ExerciseChart
import com.example.liftassistant.domain.progress.ExerciseSession
import com.example.liftassistant.domain.progress.ProgressMetric
import com.example.liftassistant.domain.workout.ExerciseCardRules
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.theme.extendedColors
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
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarkerController
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.component.ShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToLong

private val ChartHeight = 200.dp

/**
 * Progress over time for one exercise (R-PG-6): metric chips, the line chart, and range chips.
 * Days that beat every earlier day are marked in the record color. Tap a point to see that day.
 */
@Composable
internal fun ExerciseProgressChartCard(
    sessions: List<ExerciseSession>,
    isBodyweight: Boolean,
    metric: ProgressMetric,
    onMetricChange: (ProgressMetric) -> Unit,
    range: ChartRange,
    onRangeChange: (ChartRange) -> Unit,
    now: Long,
    modifier: Modifier = Modifier
) {
    val points = remember(sessions, metric, range, now) {
        ExerciseChart.points(sessions, metric, range, now)
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
            modifier = Modifier.padding(vertical = Spacing.medium)
        ) {
            ChipRow(
                options = ProgressMetric.entries,
                selected = metric,
                label = { metricLabel(it, isBodyweight) },
                onSelect = onMetricChange
            )
            if (points.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ChartHeight)
                ) {
                    Text(
                        text = stringResource(R.string.chart_no_workouts_in_range),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                ProgressLineChart(
                    points = points,
                    metric = metric,
                    isBodyweight = isBodyweight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ChartHeight)
                        .padding(horizontal = Spacing.small)
                )
            }
            ChipRow(
                options = ChartRange.entries,
                selected = range,
                label = { rangeLabel(it) },
                onSelect = onRangeChange
            )
            if (points.any { it.isNewBest }) {
                NewBestLegend(modifier = Modifier.padding(horizontal = Spacing.medium))
            }
        }
    }
}

@Composable
private fun <T> ChipRow(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = modifier.padding(horizontal = Spacing.medium)
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) }
            )
        }
    }
}

@Composable
private fun NewBestLegend(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = modifier
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.extendedColors.record,
            modifier = Modifier.size(10.dp)
        ) {}
        Text(
            text = stringResource(R.string.chart_new_best),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun metricLabel(metric: ProgressMetric, isBodyweight: Boolean): String = when (metric) {
    ProgressMetric.TOP_WEIGHT -> stringResource(
        if (isBodyweight) R.string.chart_metric_added_weight else R.string.chart_metric_top_weight
    )
    ProgressMetric.VOLUME -> stringResource(R.string.chart_metric_volume)
    ProgressMetric.TOP_REPS -> stringResource(R.string.chart_metric_reps)
}

@Composable
private fun rangeLabel(range: ChartRange): String = stringResource(
    when (range) {
        ChartRange.ONE_MONTH -> R.string.chart_range_1m
        ChartRange.THREE_MONTHS -> R.string.chart_range_3m
        ChartRange.SIX_MONTHS -> R.string.chart_range_6m
        ChartRange.ONE_YEAR -> R.string.chart_range_1y
        ChartRange.ALL -> R.string.chart_range_all
    }
)

/** The Vico line chart itself, colored from the Material theme so it follows the app's palette. */
@Composable
private fun ProgressLineChart(
    points: List<ChartPoint>,
    metric: ProgressMetric,
    isBodyweight: Boolean,
    modifier: Modifier = Modifier
) {
    val recordColor = MaterialTheme.extendedColors.record
    // Some palettes use the record color as primary (gold in dark mode); then the line takes
    // the secondary color so new-best points still stand out.
    val lineColor = MaterialTheme.colorScheme.primary
        .takeUnless { it.isCloseTo(recordColor) } ?: MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val bodyweightLabel = stringResource(R.string.bodyweight_short)
    val repsLabel = stringResource(R.string.chart_reps_suffix)
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = textColor)

    val axis = remember(points) { ExerciseChart.axis(points.map { it.value }) }
    val model = remember(points) {
        CartesianChartModel(
            LineCartesianLayerModel.build {
                series(x = points.map { it.day }, y = points.map { it.value })
            }
        )
    }
    val pointsByDay = remember(points) { points.associateBy { it.day.toDouble() } }
    val labelSpacing = remember(points) { ExerciseChart.labelSpacingDays(points) }

    val normalPoint = LineCartesianLayer.Point(
        component = rememberShapeComponent(
            fill = Fill(lineColor),
            shape = CircleShape,
            strokeFill = Fill(surfaceColor),
            strokeThickness = 2.dp
        ),
        size = 9.dp
    )
    val bestPoint = LineCartesianLayer.Point(
        component = rememberShapeComponent(
            fill = Fill(recordColor),
            shape = CircleShape,
            strokeFill = Fill(surfaceColor),
            strokeThickness = 2.dp
        ),
        size = 13.dp
    )
    val pointProvider = remember(pointsByDay, normalPoint, bestPoint) {
        object : LineCartesianLayer.PointProvider {
            override fun getPoint(entry: LineCartesianLayerModel.Entry, extraStore: ExtraStore) =
                if (pointsByDay[entry.x]?.isNewBest == true) bestPoint else normalPoint

            override fun getLargestPoint(extraStore: ExtraStore) = bestPoint
        }
    }

    val dateFormat = remember { utcDateFormat("MMM d") }
    val xFormatter = remember(dateFormat) {
        CartesianValueFormatter { _, value, _ ->
            dateFormat.format(Date(ExerciseChart.dayToUtcMillis(value.roundToLong())))
        }
    }
    val yFormatter = remember(metric) {
        val numbers = NumberFormat.getIntegerInstance()
        CartesianValueFormatter { _, value, _ ->
            when (metric) {
                ProgressMetric.VOLUME -> if (value >= 10_000) "${numbers.format(value / 1000)}k" else numbers.format(value)
                ProgressMetric.TOP_WEIGHT -> ExerciseCardRules.formatWeight(value.toFloat())
                ProgressMetric.TOP_REPS -> numbers.format(value)
            }
        }
    }
    val markerFormatter = remember(pointsByDay, metric, isBodyweight, bodyweightLabel, repsLabel) {
        val markerDate = utcDateFormat("EEE, MMM d")
        val numbers = NumberFormat.getIntegerInstance()
        DefaultCartesianMarker.ValueFormatter { _, targets ->
            val point = targets.firstOrNull()?.let { pointsByDay[it.x] } ?: return@ValueFormatter ""
            val date = markerDate.format(Date(ExerciseChart.dayToUtcMillis(point.day)))
            val detail = when (metric) {
                ProgressMetric.VOLUME -> "${numbers.format(point.value)} lb"
                ProgressMetric.TOP_REPS -> "${point.value.toLong()} $repsLabel"
                ProgressMetric.TOP_WEIGHT ->
                    "${formatWeightCompact(point.topWeight, isBodyweight, bodyweightLabel)} × ${point.repsAtTopWeight}"
            }
            "$date · $detail"
        }
    }

    val marker = rememberDefaultCartesianMarker(
        label = rememberTextComponent(
            style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.inverseOnSurface),
            padding = Insets(8.dp, 4.dp),
            background = rememberShapeComponent(
                fill = Fill(MaterialTheme.colorScheme.inverseSurface),
                shape = RoundedCornerShape(8.dp)
            )
        ),
        valueFormatter = markerFormatter,
        indicator = { color -> ShapeComponent(Fill(color), CircleShape, strokeFill = Fill(surfaceColor), strokeThickness = 2.dp) },
        indicatorSize = 14.dp,
        guideline = rememberAxisGuidelineComponent(fill = Fill(textColor))
    )

    val chart = rememberCartesianChart(
        rememberLineCartesianLayer(
            lineProvider = LineCartesianLayer.LineProvider.series(
                LineCartesianLayer.rememberLine(
                    fill = remember(lineColor) { LineCartesianLayer.LineFill.single(Fill(lineColor)) },
                    areaFill = remember(lineColor, axis) {
                        LineCartesianLayer.AreaFill.single(
                            Fill(Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.22f), lineColor.copy(alpha = 0.02f)))),
                            splitY = { axis.min }
                        )
                    },
                    pointProvider = pointProvider
                )
            ),
            rangeProvider = remember(axis) {
                CartesianLayerRangeProvider.fixed(minY = axis.min, maxY = axis.max)
            }
        ),
        startAxis = VerticalAxis.rememberStart(
            line = null,
            label = rememberAxisLabelComponent(style = labelStyle),
            valueFormatter = yFormatter,
            tick = null,
            guideline = rememberAxisGuidelineComponent(fill = Fill(gridColor)),
            itemPlacer = remember(axis) { VerticalAxis.ItemPlacer.step(step = { axis.step }) }
        ),
        bottomAxis = HorizontalAxis.rememberBottom(
            line = rememberAxisLineComponent(fill = Fill(gridColor)),
            label = rememberAxisLabelComponent(style = labelStyle),
            valueFormatter = xFormatter,
            guideline = null,
            itemPlacer = remember(labelSpacing) {
                HorizontalAxis.ItemPlacer.aligned(spacing = { labelSpacing }, addExtremeLabelPadding = true)
            }
        ),
        marker = marker,
        getXStep = { _, _, _ -> 1.0 },
        markerController = CartesianMarkerController.rememberToggleOnTap()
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

/** Whether two colors are too alike to tell apart at a glance (sum of RGB differences). */
private fun Color.isCloseTo(other: Color): Boolean =
    abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue) < 0.3f

/** Chart days are midnight UTC, so they are formatted in UTC to get the calendar date back. */
private fun utcDateFormat(pattern: String): SimpleDateFormat =
    SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") }

