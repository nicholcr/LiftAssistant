package com.example.liftassistant.ui.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutExerciseDetail
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.WorkoutRepository
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.workout.DeleteSet
import com.example.liftassistant.domain.workout.ReplaceWorkoutExercise
import com.example.liftassistant.domain.workout.EndWorkout
import com.example.liftassistant.domain.workout.QuickAddExercise
import com.example.liftassistant.domain.workout.ReorderWorkoutExercises
import com.example.liftassistant.domain.workout.ResolveFlexibleSlot
import com.example.liftassistant.domain.workout.StartWorkout
import com.example.liftassistant.domain.workout.UpdateWorkoutDetails
import com.example.liftassistant.data.SetScheme
import com.example.liftassistant.domain.workout.ExerciseCardRules
import com.example.liftassistant.domain.workout.Recommendation
import com.example.liftassistant.domain.workout.RepTarget
import com.example.liftassistant.domain.workout.TypoWarning
import com.example.liftassistant.domain.workout.repTarget
import com.example.liftassistant.domain.workout.withCompletionKept
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date

data class WorkoutExerciseItem(
    val workoutExercise: WorkoutExercise,
    val exercise: Exercise,
    val categories: List<String> = emptyList(),
    val sets: List<WorkoutSet> = emptyList(),
    val setScheme: String? = null,
    /** PR and latest weight from finished workouts; null if the exercise has no history. */
    val stats: ExerciseStats? = null,
    /** Completed sets of the previous finished workout with this exercise (P-CARD-1). */
    val lastTime: List<WorkoutSet> = emptyList()
) {
    /** Increase / stay / decrease, judged on last time against this workout's targets (P-CARD-3). */
    val recommendation: Recommendation?
        get() = ExerciseCardRules.recommend(lastTime, targets)

    /** Each set's rep target from this workout's plan, else from the set scheme. */
    private val targets: List<RepTarget?>
        get() {
            val planned = setScheme?.let(SetScheme::parse).orEmpty()
            val count = maxOf(sets.size, planned.size, lastTime.size)
            return List(count) { index ->
                sets.getOrNull(index)?.repTarget
                    ?: planned.getOrNull(index)?.let { RepTarget(it.reps, it.repsMax) }
            }
        }

    fun isNewPr(set: WorkoutSet): Boolean = ExerciseCardRules.isNewPr(set, stats?.prWeight)
}

/** A PR that ending the workout will save (P-CARD-8). */
data class NewPr(val exerciseName: String, val weight: Float, val previousPr: Float)

/** A ✓ waiting for the user to confirm an unusually heavy weight (P-CARD-7). */
data class PendingCompletion(val set: WorkoutSet, val warning: TypoWarning)

/** A set just swiped away, kept so the snackbar's Undo can put it back where it was. */
data class DeletedSet(val set: WorkoutSet, val index: Int, val exerciseName: String)

data class UnresolvedSlotItem(
    val routineSlot: RoutineSlot,
    /** The slot's tag names; the picker offers exercises with any of them. */
    val tags: List<String> = emptyList(),
    val availableExercises: List<ExerciseWithCategories>,
    val workoutExerciseId: Int = 0,
    /** The placeholder WorkoutExercise's order, i.e. where this slot sits in the workout. */
    val order: Int = routineSlot.order
)

data class PerformWorkoutUiState(
    val workout: Workout? = null,
    val exerciseItems: List<WorkoutExerciseItem> = emptyList(),
    val unresolvedSlots: List<UnresolvedSlotItem> = emptyList(),
    val availableExercises: List<ExerciseWithCategories> = emptyList(),
    val isSaving: Boolean = false,
    /** Set once the user ends the workout, to move on to the summary. */
    val isComplete: Boolean = false,
    val pendingCompletion: PendingCompletion? = null,
    /** The last deleted set, until its Undo snackbar is gone. */
    val deletedSet: DeletedSet? = null
) {
    val completedSetCount: Int
        get() = exerciseItems.sumOf { item -> item.sets.count { it.isCompleted } }

    /** When the last set was ticked, if any was. */
    val lastSetCompletedAt: java.util.Date?
        get() = exerciseItems.flatMap { it.sets }.mapNotNull { it.completedAt }.maxOrNull()

    /** Sets filled in but not ticked; ending the workout offers to complete them. */
    val filledInNotCompletedCount: Int
        get() = exerciseItems.sumOf { item ->
            item.sets.count { !it.isCompleted && it.isFilledIn(item.exercise.isBodyweight) }
        }

    /**
     * The PRs ending the workout would set: per exercise, the heaviest completed set above its PR
     * (with [includeFilledIn], counting filled-in sets that will be completed too).
     */
    fun newPrs(includeFilledIn: Boolean): List<NewPr> = exerciseItems
        .groupBy { it.exercise.id }
        .mapNotNull { (_, items) ->
            val item = items.first()
            val previous = item.stats?.prWeight ?: return@mapNotNull null
            val best = items.flatMap { it.sets }
                .filter { (it.isCompleted || (includeFilledIn && it.isFilledIn(item.exercise.isBodyweight))) && it.reps >= 1 }
                .maxOfOrNull { it.weight }
                ?: return@mapNotNull null
            if (best > previous) NewPr(item.exercise.name, best, previous) else null
        }

    /** Editing a workout that had already ended before this screen opened (R-HI-4). */
    val isEditingFinishedWorkout: Boolean
        get() = workout?.isInProgress == false && !isComplete
}

/**
 * Backs the workout screen, for a workout in progress and for editing a finished one. The state
 * is read from the database as a Flow, so every write (here, from a routine edit, or anywhere
 * else) shows up without the screen patching its own copy.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PerformWorkoutViewModel(
    private val workoutRepository: WorkoutRepository,
    private val workoutExerciseRepository: WorkoutExerciseRepository,
    private val workoutSetRepository: WorkoutSetRepository,
    private val exerciseRepository: ExerciseRepository,
    private val startWorkout: StartWorkout,
    private val resolveFlexibleSlot: ResolveFlexibleSlot,
    private val quickAdd: QuickAddExercise,
    private val deleteSetUseCase: DeleteSet,
    private val replaceWorkoutExercise: ReplaceWorkoutExercise,
    private val reorderWorkoutExercises: ReorderWorkoutExercises,
    private val endWorkoutUseCase: EndWorkout,
    private val updateWorkoutDetails: UpdateWorkoutDetails,
    savedStateHandle: SavedStateHandle,
    /** Called when a set in a live workout is marked complete; starts the rest timer if enabled. */
    private val onLiveSetCompleted: () -> Unit = {}
) : ViewModel() {

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }

    private val workoutIdArg: Int? = savedStateHandle.get<Int>(PerformWorkoutDestination.workoutIdArg)
    private val routineId: Int? = savedStateHandle.get<Int>(PerformWorkoutDestination.routineIdArg)
        ?.takeIf { it != -1 }

    private val workoutId = MutableStateFlow<Int?>(null)

    /**
     * PR and latest weight per exercise. Read once: they only change when a workout ends, so
     * nothing typed during this workout can move them (R-WT-2).
     */
    private var statsByExercise: Map<Int, ExerciseStats> = emptyMap()

    /** Orders from a drag that may not have come back from the database yet. */
    private val draggedOrder = MutableStateFlow<Map<Int, Int>?>(null)

    private val progress = MutableStateFlow(PerformWorkoutUiState())

    /** "Last time" sets per exercise id. Like the stats, they only change when a workout ends. */
    private val lastTimes = MutableStateFlow<Map<Int, List<WorkoutSet>>>(emptyMap())

    /** Workout exercises whose untouched rows already got last time's weights (P-CARD-4). */
    private val prefilled = mutableSetOf<Int>()

    init {
        viewModelScope.launch {
            statsByExercise = exerciseRepository.getExerciseStatsStream().first()
            val id = workoutIdArg ?: startWorkout(routineId)
            workoutId.value = id
            workoutExerciseRepository.getWorkoutExerciseDetailsStream(id).collect { details ->
                loadLastTimes(id, details)
            }
        }
    }

    private suspend fun loadLastTimes(workoutId: Int, details: List<WorkoutExerciseDetail>) {
        val workout = workoutRepository.findWorkout(workoutId) ?: return
        val known = lastTimes.value
        val loaded = details.mapNotNull { it.workoutExercise.exerciseId }
            .distinct()
            .filter { it !in known }
            .associateWith { workoutSetRepository.findLastTimeSets(it, workout.date, workoutId) }
        if (loaded.isNotEmpty()) lastTimes.update { it + loaded }
        if (workout.isInProgress) prefillWeights(details)
    }

    /**
     * P-CARD-4: rows nobody has touched (no weight, no reps, not completed) start at last time's
     * weight for that set number, or the row above's. Done once per exercise while this screen is
     * open, so a weight the user clears stays cleared.
     */
    private suspend fun prefillWeights(details: List<WorkoutExerciseDetail>) {
        details.forEach { detail ->
            val exerciseId = detail.workoutExercise.exerciseId ?: return@forEach
            if (!prefilled.add(detail.workoutExercise.id)) return@forEach
            val lastTime = lastTimes.value[exerciseId].orEmpty()
            var previous: Float? = null
            detail.orderedSets.forEachIndexed { index, set ->
                val untouched = set.weight == 0f && set.reps == 0 && !set.isCompleted
                val weight = ExerciseCardRules.prefillWeight(index, lastTime, previous)
                if (untouched && weight != null && weight != 0f) {
                    workoutSetRepository.updateWorkoutSet(set.copy(weight = weight))
                    previous = weight
                } else {
                    previous = if (untouched) weight else set.weight
                }
            }
        }
    }

    val uiState: StateFlow<PerformWorkoutUiState> = workoutId.filterNotNull()
        .flatMapLatest { id ->
            combine(
                workoutRepository.getWorkoutStream(id),
                workoutExerciseRepository.getWorkoutExerciseDetailsStream(id),
                exerciseRepository.getAllExercisesWithCategoriesStream(),
                combine(draggedOrder, lastTimes, ::Pair),
                progress
            ) { workout, details, exercises, (dragged, lastTimes), progress ->
                progress.copy(
                    workout = workout,
                    exerciseItems = exerciseItems(details, dragged, lastTimes),
                    unresolvedSlots = unresolvedSlots(details, exercises),
                    availableExercises = exercises
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
            initialValue = PerformWorkoutUiState()
        )

    private fun exerciseItems(
        details: List<WorkoutExerciseDetail>,
        dragged: Map<Int, Int>?,
        lastTimes: Map<Int, List<WorkoutSet>>
    ): List<WorkoutExerciseItem> {
        val items = details.mapNotNull { detail ->
            val exercise = detail.exercise ?: return@mapNotNull null
            WorkoutExerciseItem(
                workoutExercise = detail.workoutExercise,
                exercise = exercise.exercise,
                categories = exercise.categories.map { it.name },
                sets = detail.orderedSets,
                setScheme = detail.setScheme,
                stats = statsByExercise[exercise.exercise.id],
                lastTime = lastTimes[exercise.exercise.id].orEmpty()
            )
        }
        // Use the dragged orders only while they still describe the same exercises.
        if (dragged == null || dragged.keys != items.map { it.workoutExercise.id }.toSet()) return items
        return items
            .map { it.copy(workoutExercise = it.workoutExercise.copy(order = dragged.getValue(it.workoutExercise.id))) }
            .sortedBy { it.workoutExercise.order }
    }

    private fun unresolvedSlots(
        details: List<WorkoutExerciseDetail>,
        exercises: List<ExerciseWithCategories>
    ): List<UnresolvedSlotItem> = details
        .filter { it.exercise == null }
        .mapNotNull { detail ->
            val slot = detail.slot ?: return@mapNotNull null
            UnresolvedSlotItem(
                routineSlot = slot.slot,
                tags = slot.categories.map { it.name },
                availableExercises = exercises.filter(slot::matches).ifEmpty { exercises },
                workoutExerciseId = detail.workoutExercise.id,
                order = detail.workoutExercise.order
            )
        }

    private fun nextOrder(state: PerformWorkoutUiState): Int = WorkoutOrdering.nextOrder(
        state.exerciseItems.map { it.workoutExercise.order } +
            state.unresolvedSlots.map { it.order }
    )

    fun addExercise(exerciseWithCategories: ExerciseWithCategories) {
        val state = uiState.value
        val workoutId = state.workout?.id ?: return
        viewModelScope.launch {
            workoutExerciseRepository.insertWorkoutExercise(
                WorkoutExercise(
                    workoutId = workoutId,
                    exerciseId = exerciseWithCategories.exercise.id,
                    order = nextOrder(state)
                )
            )
        }
    }

    fun quickAddExercise(name: String) {
        val state = uiState.value
        val workoutId = state.workout?.id ?: return
        viewModelScope.launch { quickAdd(workoutId, name, nextOrder(state)) }
    }

    fun addSet(workoutExerciseId: Int) {
        val item = uiState.value.exerciseItems.find { it.workoutExercise.id == workoutExerciseId } ?: return
        val weight = ExerciseCardRules.prefillWeight(item.sets.size, item.lastTime, item.sets.lastOrNull()?.weight)
        viewModelScope.launch {
            workoutSetRepository.insertWorkoutSet(
                WorkoutSet(
                    workoutExerciseId = workoutExerciseId,
                    order = (item.sets.maxOfOrNull { it.order } ?: -1) + 1,
                    reps = 0,
                    weight = weight ?: 0f
                )
            )
        }
    }

    private fun itemFor(set: WorkoutSet) =
        uiState.value.exerciseItems.find { it.workoutExercise.id == set.workoutExerciseId }

    /** Saves typed weight and reps; called on every change so nothing waits on focus. */
    fun updateSet(updatedSet: WorkoutSet) {
        val isBodyweight = itemFor(updatedSet)?.exercise?.isBodyweight ?: false
        viewModelScope.launch {
            workoutSetRepository.updateWorkoutSet(updatedSet.withCompletionKept(isBodyweight))
        }
    }

    /**
     * The ✓ button (P-CARD-5). [set] carries the row's current values. Un-ticking is immediate;
     * ticking a filled-in set asks first when the weight looks like a typo (P-CARD-7).
     */
    fun toggleComplete(set: WorkoutSet) {
        val item = itemFor(set) ?: return
        if (set.isCompleted) {
            viewModelScope.launch { workoutSetRepository.updateWorkoutSet(set.copy(completedAt = null)) }
            return
        }
        if (!set.isFilledIn(item.exercise.isBodyweight)) return
        val warning = ExerciseCardRules.typoWarning(
            weight = set.weight,
            isBodyweight = item.exercise.isBodyweight,
            prWeight = item.stats?.prWeight,
            referenceWeight = item.recommendation?.referenceWeight ?: item.lastTime.maxOfOrNull { it.weight }
        )
        if (warning != null) {
            progress.update { it.copy(pendingCompletion = PendingCompletion(set, warning)) }
        } else {
            complete(set)
        }
    }

    fun confirmPendingCompletion() {
        val pending = progress.value.pendingCompletion ?: return
        progress.update { it.copy(pendingCompletion = null) }
        complete(pending.set)
    }

    fun dismissPendingCompletion() {
        progress.update { it.copy(pendingCompletion = null) }
    }

    private fun complete(set: WorkoutSet) {
        val workout = uiState.value.workout ?: return
        // A set ticked while editing a finished workout counts as done when that workout ended.
        val completedAt = workout.endTime ?: Date()
        viewModelScope.launch { workoutSetRepository.updateWorkoutSet(set.copy(completedAt = completedAt)) }
        if (workout.isInProgress) onLiveSetCompleted()
    }

    /** Removes an exercise (or skips a routine slot) from the workout, with its sets (R-WO-11). */
    fun removeExercise(workoutExerciseId: Int) {
        val workoutExercise = uiState.value.exerciseItems.find { it.workoutExercise.id == workoutExerciseId }?.workoutExercise
            ?: return
        viewModelScope.launch { workoutExerciseRepository.deleteWorkoutExercise(workoutExercise) }
    }

    fun skipSlot(unresolvedSlot: UnresolvedSlotItem) {
        viewModelScope.launch {
            workoutExerciseRepository.findExercisesForWorkout(uiState.value.workout?.id ?: return@launch)
                .find { it.id == unresolvedSlot.workoutExerciseId }
                ?.let { workoutExerciseRepository.deleteWorkoutExercise(it) }
        }
    }

    /** Swaps an exercise for another, routine slot or not; its sets move to the new one. */
    fun replaceExercise(workoutExerciseId: Int, exercise: ExerciseWithCategories) {
        viewModelScope.launch {
            prefilled.remove(workoutExerciseId)
            replaceWorkoutExercise(workoutExerciseId, exercise.exercise.id)
        }
    }

    fun deleteSet(workoutSet: WorkoutSet) {
        val item = itemFor(workoutSet) ?: return
        val index = item.sets.indexOfFirst { it.id == workoutSet.id }.takeIf { it >= 0 } ?: return
        progress.update { it.copy(deletedSet = DeletedSet(workoutSet, index, item.exercise.name)) }
        viewModelScope.launch { deleteSetUseCase(workoutSet) }
    }

    /** Puts the last deleted set back, unless its exercise has been removed since. */
    fun undoDeleteSet() {
        val deleted = progress.value.deletedSet ?: return
        progress.update { it.copy(deletedSet = null) }
        if (itemFor(deleted.set) == null) return
        viewModelScope.launch { deleteSetUseCase.undo(deleted.set, deleted.index) }
    }

    /** The Undo snackbar timed out or was dismissed. */
    fun deletedSetShown(deleted: DeletedSet) {
        progress.update { if (it.deletedSet == deleted) it.copy(deletedSet = null) else it }
    }

    fun reorderExercises(fromIndex: Int, toIndex: Int) {
        val currentItems = uiState.value.exerciseItems
        if (fromIndex !in currentItems.indices || toIndex !in currentItems.indices) return

        val reordered = WorkoutOrdering.move(
            items = currentItems.map { it.workoutExercise },
            fromIndex = fromIndex,
            toIndex = toIndex,
            orderOf = { it.order },
            withOrder = { workoutExercise, order -> workoutExercise.copy(order = order) }
        )
        draggedOrder.value = reordered.associate { it.id to it.order }
        viewModelScope.launch { reorderWorkoutExercises(reordered) }
    }

    fun endWorkout(completeFilledIn: Boolean, endAt: java.util.Date? = null) {
        val workoutId = uiState.value.workout?.id ?: return
        viewModelScope.launch {
            progress.update { it.copy(isSaving = true) }
            endWorkoutUseCase(workoutId, completeFilledIn, endAt)
            progress.update { it.copy(isSaving = false, isComplete = true) }
        }
    }

    fun resolveSlot(
        unresolvedSlot: UnresolvedSlotItem,
        exerciseWithCategories: ExerciseWithCategories
    ) {
        viewModelScope.launch {
            resolveFlexibleSlot(
                workoutExerciseId = unresolvedSlot.workoutExerciseId,
                exerciseId = exerciseWithCategories.exercise.id,
                setScheme = unresolvedSlot.routineSlot.setScheme
            )
        }
    }

    /** Saves a finished workout's name and times; the result says why it was refused. */
    suspend fun updateDetails(name: String, start: Date, end: Date): UpdateWorkoutDetails.Result {
        val workout = uiState.value.workout ?: return UpdateWorkoutDetails.Result.NOT_FINISHED
        return updateWorkoutDetails(workout, name, start, end)
    }
}
