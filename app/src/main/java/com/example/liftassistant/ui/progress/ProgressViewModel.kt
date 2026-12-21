package com.example.liftassistant.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.TagSetCount
import com.example.liftassistant.data.WorkoutTotals
import com.example.liftassistant.data.repos.ProgressRepository
import com.example.liftassistant.domain.progress.DayRange
import com.example.liftassistant.domain.progress.ExerciseChart
import com.example.liftassistant.domain.progress.LongWorkouts
import com.example.liftassistant.domain.progress.PrEvent
import com.example.liftassistant.domain.progress.PrHistory
import com.example.liftassistant.domain.progress.ProgressRanges
import com.example.liftassistant.domain.progress.RangeSelection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Date
import java.util.TimeZone

/**
 * The Progress tab (R-PG-10..17): every finished workout's totals, and the sets per tag and PRs
 * within the selected range.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(
    progressRepository: ProgressRepository,
    private val now: () -> Long = System::currentTimeMillis,
    private val timeZone: () -> TimeZone = TimeZone::getDefault
) : ViewModel() {

    private val selection = MutableStateFlow(RangeSelection())

    fun select(newSelection: RangeSelection) {
        selection.value = newSelection
    }

    private val workouts = progressRepository.getWorkoutTotalsStream()

    /** The selected range in days; all time needs the first workout to know where it starts. */
    private val range = combine(selection, workouts) { selected, all ->
        val zone = timeZone()
        val today = ExerciseChart.epochDay(Date(now()), zone)
        val first = all.firstOrNull()?.let { ExerciseChart.epochDay(it.date, zone) }
        ProgressRanges.resolve(selected, today, first).days
    }.distinctUntilChanged()

    private val tagSets = range.flatMapLatest { days ->
        progressRepository.getSetsPerTagStream(
            since = ProgressRanges.startOfDay(days.startDay, timeZone()),
            until = ProgressRanges.startOfDay(days.endDay + 1, timeZone())
        )
    }

    private val prs = combine(
        progressRepository.getAllCompletedSetsStream().map { PrHistory.events(it) },
        range
    ) { events, days -> inRange(events, days) }

    val uiState: StateFlow<ProgressUiState> = combine(
        workouts,
        selection,
        tagSets,
        prs,
        progressRepository.getWorkoutTimingsStream().map { LongWorkouts.find(it).size }
    ) { workouts, selection, tagSets, prs, longWorkoutCount ->
        ProgressUiState(
            workouts = workouts,
            selection = selection,
            tagSets = tagSets,
            prs = prs,
            longWorkoutCount = longWorkoutCount,
            isLoading = false
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
            initialValue = ProgressUiState()
        )

    /** PRs set within [days], newest first. */
    private fun inRange(events: List<PrEvent>, days: DayRange): List<PrEvent> {
        val zone = timeZone()
        return events.filter { ExerciseChart.epochDay(it.date, zone) in days.startDay..days.endDay }.asReversed()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}

data class ProgressUiState(
    /** Finished workouts, oldest first. */
    val workouts: List<WorkoutTotals> = emptyList(),
    val selection: RangeSelection = RangeSelection(),
    /** Completed sets per tag within the range, most first. */
    val tagSets: List<TagSetCount> = emptyList(),
    /** PRs within the range, newest first. */
    val prs: List<PrEvent> = emptyList(),
    /** Finished workouts that look left running (R-PG-17). */
    val longWorkoutCount: Int = 0,
    val isLoading: Boolean = true
)
