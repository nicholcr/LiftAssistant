package com.example.liftassistant.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.TagSetCount
import com.example.liftassistant.data.WorkoutTotals
import com.example.liftassistant.data.repos.ProgressRepository
import com.example.liftassistant.domain.progress.PrEvent
import com.example.liftassistant.domain.progress.LongWorkouts
import com.example.liftassistant.domain.progress.PrHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Date

/** The Progress tab: every finished workout's totals, sets per tag and recent PRs (R-PG-10..15). */
class ProgressViewModel(
    progressRepository: ProgressRepository,
    now: () -> Long = System::currentTimeMillis
) : ViewModel() {

    val uiState: StateFlow<ProgressUiState> = combine(
        progressRepository.getWorkoutTotalsStream(),
        progressRepository.getSetsPerTagStream(Date(now() - TAG_WINDOW_DAYS * DAY_MILLIS)),
        progressRepository.getAllCompletedSetsStream()
            .map { PrHistory.recent(PrHistory.events(it), RECENT_PR_COUNT) },
        progressRepository.getWorkoutTimingsStream().map { LongWorkouts.find(it).size }
    ) { workouts, tagSets, recentPrs, longWorkoutCount ->
        ProgressUiState(
            workouts = workouts,
            tagSets = tagSets,
            recentPrs = recentPrs,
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

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
        private const val DAY_MILLIS = 86_400_000L

        /** Sets per tag look back this many days (four weeks). */
        const val TAG_WINDOW_DAYS = 28L
        const val RECENT_PR_COUNT = 10
    }
}

data class ProgressUiState(
    /** Finished workouts, oldest first. */
    val workouts: List<WorkoutTotals> = emptyList(),
    /** Completed sets per tag over the last four weeks, most first. */
    val tagSets: List<TagSetCount> = emptyList(),
    /** Newest first. */
    val recentPrs: List<PrEvent> = emptyList(),
    /** Finished workouts that look left running (R-PG-17). */
    val longWorkoutCount: Int = 0,
    val isLoading: Boolean = true
)
