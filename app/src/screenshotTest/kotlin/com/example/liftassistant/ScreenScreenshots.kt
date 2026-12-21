package com.example.liftassistant

import android.content.res.Configuration.UI_MODE_NIGHT_NO
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.example.liftassistant.settings.ColorSchemeChoice
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.RoutineSearchTerm
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutRoutine
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.ui.exercise.ExerciseListBody
import com.example.liftassistant.ui.progress.ProgressContent
import com.example.liftassistant.ui.progress.sampleProgressWorkouts
import com.example.liftassistant.ui.progress.RecentPrsCard
import com.example.liftassistant.ui.progress.TagBalanceCard
import com.example.liftassistant.ui.progress.sampleRecentPrs
import com.example.liftassistant.ui.progress.sampleTagSets
import com.example.liftassistant.domain.progress.PrEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.exercise.ExerciseProgressContent
import com.example.liftassistant.ui.exercise.ExerciseProgressUiState
import com.example.liftassistant.ui.exercise.sampleExerciseProgressUiState
import com.example.liftassistant.ui.home.HomeBody
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.ui.workout_routine.RoutineSlotItem
import com.example.liftassistant.ui.workout_routine.WorkoutRoutineContent
import com.example.liftassistant.ui.workout_routine.WorkoutRoutineUiState
import androidx.compose.material.icons.filled.PlayArrow
import com.example.liftassistant.ui.home.StartWorkoutSheetContent
import com.example.liftassistant.ui.navigation.ActiveWorkoutBanner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import com.example.liftassistant.ui.navigation.bottomNavItems
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import com.example.liftassistant.ui.formatDuration
import com.example.liftassistant.ui.workout.EndWorkoutDialog
import com.example.liftassistant.ui.workout.LiveWorkoutBottomBar
import com.example.liftassistant.ui.workout.LiveWorkoutTopBar
import com.example.liftassistant.ui.workout.NewPr
import com.example.liftassistant.ui.workout.PerformWorkoutContent
import com.example.liftassistant.ui.workout.RestTimerButtonContent
import com.example.liftassistant.ui.workout.formatElapsedTime
import com.example.liftassistant.ui.workout.PerformWorkoutUiState
import com.example.liftassistant.ui.workout.WorkoutExerciseItem
import com.example.liftassistant.ui.workout.WorkoutSummaryContent
import com.example.liftassistant.ui.workout.WorkoutSummaryExerciseItem
import com.example.liftassistant.ui.workout.WorkoutSummaryUiState
import com.example.liftassistant.ui.workout_routine.WorkoutRoutineListBody
import java.util.Date

/*
 * Whole-screen screenshots in light and dark mode, rendered on the JVM so UI changes can be
 * reviewed without a device. The screens' Scaffolds need ViewModels, so each preview rebuilds
 * the screen's top bar, FAB and bottom bar around its real body composable with sample data.
 *
 * Record:  ./gradlew :app:updateDebugScreenshotTestDefaultTestSuite
 * Verify:  ./gradlew :app:testDebugScreenshotTestDefaultTestSuite
 */

@Preview(name = "Light", device = "id:pixel_9", showSystemUi = true, uiMode = UI_MODE_NIGHT_NO)
@Preview(name = "Dark", device = "id:pixel_9", showSystemUi = true, uiMode = UI_MODE_NIGHT_YES)
annotation class PhonePreviews

private const val HOUR = 3_600_000L
private const val DAY = 24 * HOUR
private val now = Date(1_766_300_000_000L) // fixed, so renders don't change from day to day

@Composable
private fun BottomBar(selected: Int) {
    NavigationBar {
        bottomNavItems.forEachIndexed { index, item ->
            NavigationBarItem(
                selected = index == selected,
                onClick = {},
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(stringResource(item.titleRes)) }
            )
        }
    }
}

// ---- History (home) ----

private val historyWorkouts = listOf(
    Workout(1, "Upper A", Date(now.time - 2 * HOUR), Date(now.time - HOUR + 12 * 60_000)),
    Workout(2, "Legs A", Date(now.time - 2 * DAY), Date(now.time - 2 * DAY + 70 * 60_000)),
    Workout(3, "Pull Day", Date(now.time - 4 * DAY), Date(now.time - 4 * DAY + 55 * 60_000)),
    Workout(4, "Upper B", Date(now.time - 6 * DAY), Date(now.time - 6 * DAY + 62 * 60_000)),
    Workout(5, "Legs B", Date(now.time - 8 * DAY), Date(now.time - 8 * DAY + 48 * 60_000)),
    Workout(6, "Upper A", Date(now.time - 10 * DAY), Date(now.time - 10 * DAY + 58 * 60_000)),
    Workout(7, "Legs A", Date(now.time - 17 * DAY), Date(now.time - 17 * DAY + 66 * 60_000)),
)

@Composable
private fun HistoryScreen(
    inProgress: Workout? = null,
    overlay: @Composable () -> Unit = {}
) {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.tab_history), canNavigateBack = false) },
            bottomBar = {
                Column {
                    ActiveWorkoutBanner(inProgressWorkout = inProgress, onBannerClick = {}, now = { now.time })
                    BottomBar(selected = 0)
                }
            },
            floatingActionButton = {
                if (inProgress == null) {
                    ExtendedFloatingActionButton(
                        onClick = {},
                        icon = { Icon(Icons.Default.FitnessCenter, contentDescription = null) },
                        text = { Text(stringResource(R.string.start_workout)) }
                    )
                }
            }
        ) { padding ->
            HomeBody(
                workoutList = historyWorkouts,
                onWorkoutClick = {},
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding,
                today = now
            )
        }
        overlay()
    }
}

@PreviewTest
@PhonePreviews
@Composable
fun HistoryScreenScreenshot() {
    HistoryScreen()
}

@PreviewTest
@PhonePreviews
@Composable
fun HistoryWithLiveWorkoutScreenshot() {
    HistoryScreen(inProgress = Workout(9, "Upper B", Date(now.time - 23 * 60_000 - 41_000)))
}

/** The Start workout sheet, drawn in place (a real ModalBottomSheet needs a window). */
@OptIn(ExperimentalMaterial3Api::class)
@PreviewTest
@PhonePreviews
@Composable
fun StartWorkoutSheetScreenshot() {
    HistoryScreen {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge.copy(bottomStart = CornerSize(0), bottomEnd = CornerSize(0)),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BottomSheetDefaults.DragHandle()
                    StartWorkoutSheetContent(
                        routineList = listOf(
                            WorkoutRoutine(1, "Upper A"),
                            WorkoutRoutine(2, "Upper B"),
                            WorkoutRoutine(3, "Legs A"),
                            WorkoutRoutine(4, "Legs B"),
                        ),
                        onStartFreeform = {},
                        onStartFromRoutine = {},
                        modifier = Modifier.navigationBarsPadding()
                    )
                }
            }
        }
    }
}

// ---- Live workout ----

private fun set(id: Int, weId: Int, order: Int, reps: Int, weight: Float, done: Boolean, amrap: Boolean = false) =
    WorkoutSet(
        id = id, workoutExerciseId = weId, order = order, reps = reps, weight = weight,
        isAmrap = amrap, completedAt = if (done) now else null, targetReps = 8, targetRepsMax = 12
    )

private val liveWorkoutState = PerformWorkoutUiState(
    workout = Workout(id = 1, name = "Upper A", date = Date(now.time - 35 * 60_000)),
    exerciseItems = listOf(
        WorkoutExerciseItem(
            workoutExercise = WorkoutExercise(id = 1, workoutId = 1, exerciseId = 1, order = 0),
            exercise = Exercise(id = 1, name = "Bench Press"),
            categories = listOf("Chest", "Push"),
            stats = ExerciseStats(exerciseId = 1, prWeight = 195f, latestWeight = 185f),
            setScheme = "3x8-12",
            sets = listOf(
                set(1, 1, 0, 12, 185f, done = true),
                set(2, 1, 1, 8, 200f, done = true),
                set(3, 1, 2, 0, 0f, done = false),
            ),
            lastTime = listOf(
                set(11, 9, 0, 12, 180f, done = true),
                set(12, 9, 1, 12, 180f, done = true),
                set(13, 9, 2, 11, 180f, done = true),
            )
        ),
        WorkoutExerciseItem(
            workoutExercise = WorkoutExercise(id = 2, workoutId = 1, exerciseId = 2, order = 1),
            exercise = Exercise(id = 2, name = "Pull-up", isBodyweight = true),
            categories = listOf("Back", "Pull"),
            stats = ExerciseStats(exerciseId = 2, prWeight = 25f, latestWeight = 20f),
            setScheme = "3x6-10",
            sets = listOf(
                set(4, 2, 0, 0, 0f, done = false),
                set(5, 2, 1, 0, 0f, done = false),
                set(6, 2, 2, 0, 0f, done = false),
            ),
            lastTime = listOf(
                set(14, 8, 0, 8, 20f, done = true),
                set(15, 8, 1, 7, 20f, done = true),
                set(16, 8, 2, 6, 20f, done = true),
            )
        ),
    )
)

@Composable
private fun LiveWorkoutScreen(
    colors: ColorSchemeChoice = ColorSchemeChoice.BRAND,
    dialog: @Composable () -> Unit = {}
) {
    LiftAssistantTheme(colors = colors) {
        Scaffold(
            topBar = {
                LiveWorkoutTopBar(
                    title = "Upper A",
                    subtitle = formatElapsedTime(35 * 60 + 12),
                    isEditing = false,
                    onBack = {}, onEditDetails = {}, onDone = {}
                )
            },
            bottomBar = {
                LiveWorkoutBottomBar(
                    isEditing = false,
                    onAddExercise = {},
                    onFinish = {},
                    timer = {
                        RestTimerButtonContent(
                            isRunning = true, label = "1:24", progress = 0.7f, description = "",
                            onClick = {}, onLongClick = {}
                        )
                    }
                )
            }
        ) { padding ->
            PerformWorkoutContent(
                uiState = liveWorkoutState,
                onAddSet = {}, onUpdateSet = {}, onToggleComplete = {}, onDeleteSet = {},
                onReplace = {}, onRemove = {}, onSkipSlot = {}, onReorder = { _, _ -> },
                onResolveSlot = { _, _ -> },
                contentPadding = padding,
                modifier = Modifier.fillMaxSize()
            )
        }
        dialog()
    }
}

@PreviewTest
@PhonePreviews
@Composable
fun LiveWorkoutScreenScreenshot() {
    LiveWorkoutScreen()
}

// The live workout in each of the other palettes (Gilded Eve is above).
@PreviewTest
@PhonePreviews
@Composable
fun LiveWorkoutBlueEclipseScreenshot() = LiveWorkoutScreen(ColorSchemeChoice.BLUE_ECLIPSE)

@PreviewTest
@PhonePreviews
@Composable
fun LiveWorkoutOceanTideScreenshot() = LiveWorkoutScreen(ColorSchemeChoice.OCEAN_TIDE)

@PreviewTest
@PhonePreviews
@Composable
fun LiveWorkoutEmeraldOdysseyScreenshot() = LiveWorkoutScreen(ColorSchemeChoice.EMERALD_ODYSSEY)

@PreviewTest
@PhonePreviews
@Composable
fun LiveWorkoutLushForestScreenshot() = LiveWorkoutScreen(ColorSchemeChoice.LUSH_FOREST)

@PreviewTest
@PhonePreviews
@Composable
fun LiveWorkoutChocolateTruffleScreenshot() = LiveWorkoutScreen(ColorSchemeChoice.CHOCOLATE_TRUFFLE)

@PreviewTest
@PhonePreviews
@Composable
fun LiveWorkoutNeonNoirScreenshot() = LiveWorkoutScreen(ColorSchemeChoice.NEON_NOIR)

@PreviewTest
@PhonePreviews
@Composable
fun FinishWorkoutDialogScreenshot() {
    LiveWorkoutScreen {
        EndWorkoutDialog(
            isSaving = false,
            completedSets = liveWorkoutState.completedSetCount,
            elapsed = formatDuration(47 * 60_000L),
            filledInNotCompleted = 1,
            newPrs = { listOf(NewPr("Bench Press", 205f, 195f), NewPr("Pull-up", 30f, 25f)) },
            onConfirm = { _, _ -> },
            onDismiss = {}
        )
    }
}

/** Finishing a workout left running offers to end it at the last set (R-WO-14). */
@PreviewTest
@PhonePreviews
@Composable
fun FinishStaleWorkoutDialogScreenshot() {
    LiveWorkoutScreen {
        EndWorkoutDialog(
            isSaving = false,
            completedSets = liveWorkoutState.completedSetCount,
            elapsed = formatDuration(26 * 3_600_000L + 12 * 60_000L),
            filledInNotCompleted = 0,
            newPrs = { emptyList() },
            onConfirm = { _, _ -> },
            onDismiss = {},
            staleEnd = Date(now.time - 25 * HOUR)
        )
    }
}

// ---- Exercises ----

@PreviewTest
@PhonePreviews
@Composable
fun ExercisesScreenScreenshot() {
    val chest = Category(1, "Chest", isBuiltIn = true)
    val back = Category(2, "Back", isBuiltIn = true)
    val legs = Category(3, "Legs", isBuiltIn = true)
    val push = Category(4, "Push")
    val pull = Category(5, "Pull")
    val exercises = listOf(
        ExerciseWithCategories(Exercise(1, "Bench Press"), listOf(chest, push)),
        ExerciseWithCategories(Exercise(2, "Pull-up", isBodyweight = true), listOf(back, pull)),
        ExerciseWithCategories(Exercise(3, "Back Squat"), listOf(legs)),
        ExerciseWithCategories(Exercise(4, "Barbell Row"), listOf(back, pull)),
        ExerciseWithCategories(Exercise(5, "Incline Dumbbell Press"), listOf(chest, push)),
        ExerciseWithCategories(Exercise(6, "Romanian Deadlift"), listOf(legs)),
    )
    val stats = mapOf(
        1 to ExerciseStats(1, 195f, 185f),
        2 to ExerciseStats(2, 25f, 20f),
        3 to ExerciseStats(3, 275f, 265f),
        4 to ExerciseStats(4, 165f, 155f),
        5 to ExerciseStats(5, 70f, 65f),
    )
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.exercise_list_title), canNavigateBack = false) },
            bottomBar = { BottomBar(selected = 1) },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {},
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.add_exercise)) }
                )
            }
        ) { padding ->
            ExerciseListBody(
                exerciseList = exercises,
                allCategories = listOf(chest, back, legs, push, pull),
                stats = stats,
                selectedCategoryId = null,
                searchQuery = "",
                onSearchQueryChange = {}, onCategoryFilterClick = {}, onExerciseClick = {},
                onDeleteClick = {},
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding
            )
        }
    }
}

// ---- Routines ----

@PreviewTest
@PhonePreviews
@Composable
fun RoutinesScreenScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.workout_routine_list_title), canNavigateBack = false) },
            bottomBar = { BottomBar(selected = 2) },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {},
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.add_routine)) }
                )
            }
        ) { padding ->
            WorkoutRoutineListBody(
                routineList = listOf(
                    WorkoutRoutine(1, "Upper A"), WorkoutRoutine(2, "Lower A"),
                    WorkoutRoutine(3, "Upper B"), WorkoutRoutine(4, "Lower B"),
                ),
                searchTerms = listOf(
                    RoutineSearchTerm(1, "Bench Press"), RoutineSearchTerm(1, "Barbell Row"),
                    RoutineSearchTerm(1, "Overhead Press"), RoutineSearchTerm(1, "Pull-up"),
                    RoutineSearchTerm(2, "Back Squat"), RoutineSearchTerm(2, "Romanian Deadlift"),
                    RoutineSearchTerm(2, "Calves"),
                    RoutineSearchTerm(3, "Incline Dumbbell Press"), RoutineSearchTerm(3, "Chin-up"),
                    RoutineSearchTerm(3, "Arms"),
                ),
                searchQuery = "",
                onSearchQueryChange = {}, onRoutineClick = {}, onEditClick = {}, onDeleteClick = {},
                onStartClick = {},
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding
            )
        }
    }
}

@PreviewTest
@PhonePreviews
@Composable
fun RoutineDetailScreenScreenshot() {
    fun slot(id: Int, scheme: String, exercise: Exercise? = null, name: String? = null, note: String? = null) =
        RoutineSlot(id = id, routineId = 1, order = id, setScheme = scheme, fixedExerciseId = exercise?.id, name = name, note = note)
    val state = WorkoutRoutineUiState(
        routine = WorkoutRoutine(1, "Upper A"),
        isLoading = false,
        slotItems = listOf(
            RoutineSlotItem(slot(1, "3x5", Exercise(1, "Bench Press"), note = "Pause the first rep"), Exercise(1, "Bench Press")),
            RoutineSlotItem(slot(2, "3x8-12", Exercise(2, "Barbell Row")), Exercise(2, "Barbell Row")),
            RoutineSlotItem(slot(3, "3x8-12", Exercise(3, "Overhead Press")), Exercise(3, "Overhead Press")),
            RoutineSlotItem(slot(4, "3x6-10", Exercise(4, "Pull-up")), Exercise(4, "Pull-up")),
            RoutineSlotItem(slot(5, "2x12-15", name = "Arms"), tags = listOf("Biceps", "Triceps")),
        )
    )
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = "Upper A", canNavigateBack = true) },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {},
                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                    text = { Text(stringResource(R.string.start_workout)) }
                )
            }
        ) { padding ->
            WorkoutRoutineContent(uiState = state, contentPadding = padding, modifier = Modifier.fillMaxSize())
        }
    }
}

// ---- Finished workout summary ----

@PreviewTest
@PhonePreviews
@Composable
fun WorkoutSummaryScreenScreenshot() {
    val workout = Workout(1, "Upper A", Date(now.time - 2 * HOUR), Date(now.time - HOUR + 12 * 60_000))
    val state = WorkoutSummaryUiState(
        workout = workout,
        isLoading = false,
        newPrs = listOf(
            PrEvent(1, "Bench Press", false, 1, workout.date, weight = 185f, reps = 12, previousBest = 180f),
            PrEvent(2, "Pull-up", true, 1, workout.date, weight = 20f, reps = 9, previousBest = 15f),
        ),
        exerciseItems = listOf(
            WorkoutSummaryExerciseItem(
                WorkoutExercise(id = 1, workoutId = 1, exerciseId = 1, order = 0),
                Exercise(1, "Bench Press"),
                listOf(set(1, 1, 0, 12, 185f, true), set(2, 1, 1, 10, 185f, true), set(3, 1, 2, 9, 185f, true))
            ),
            WorkoutSummaryExerciseItem(
                WorkoutExercise(id = 2, workoutId = 1, exerciseId = 2, order = 1),
                Exercise(2, "Pull-up", isBodyweight = true),
                listOf(set(4, 2, 0, 9, 20f, true), set(5, 2, 1, 8, 20f, true), set(6, 2, 2, 7, 20f, true))
            ),
        )
    )
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = workout.name, canNavigateBack = true) }
        ) { padding ->
            WorkoutSummaryContent(uiState = state, contentPadding = padding, modifier = Modifier.fillMaxSize())
        }
    }
}

// ---- Exercise progress ----

@PreviewTest
@PhonePreviews
@Composable
fun ExerciseProgressScreenScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = "Bench Press", canNavigateBack = true) },
            bottomBar = { BottomBar(selected = 1) }
        ) { padding ->
            ExerciseProgressContent(
                uiState = sampleExerciseProgressUiState(now.time),
                onSessionClick = {},
                contentPadding = padding,
                now = now.time,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@PreviewTest
@PhonePreviews
@Composable
fun ExerciseProgressEmptyScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = "Incline Dumbbell Press", canNavigateBack = true) },
            bottomBar = { BottomBar(selected = 1) }
        ) { padding ->
            ExerciseProgressContent(
                uiState = ExerciseProgressUiState(
                    exercise = ExerciseWithCategories(Exercise(id = 2, name = "Incline Dumbbell Press"), emptyList()),
                    isLoading = false
                ),
                onSessionClick = {},
                contentPadding = padding,
                now = now.time,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// ---- Progress tab ----

@PreviewTest
@PhonePreviews
@Composable
fun ProgressScreenScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.progress_title), canNavigateBack = false) },
            bottomBar = { BottomBar(selected = 3) }
        ) { padding ->
            ProgressContent(
                workouts = sampleProgressWorkouts(now.time),
                contentPadding = padding,
                now = now.time,
                timeZone = java.util.TimeZone.getTimeZone("UTC"),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** The Progress tab on Month: a bar per day (R-PG-12). */
@PreviewTest
@PhonePreviews
@Composable
fun ProgressMonthScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.progress_title), canNavigateBack = false) },
            bottomBar = { BottomBar(selected = 3) }
        ) { padding ->
            ProgressContent(
                workouts = sampleProgressWorkouts(now.time),
                contentPadding = padding,
                now = now.time,
                timeZone = java.util.TimeZone.getTimeZone("UTC"),
                selection = com.example.liftassistant.domain.progress.RangeSelection(com.example.liftassistant.domain.progress.RangePreset.MONTH),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** The Progress tab on 3 months: bars per week, the calendar over the range (R-PG-11..13). */
@PreviewTest
@PhonePreviews
@Composable
fun ProgressThreeMonthsScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.progress_title), canNavigateBack = false) },
            bottomBar = { BottomBar(selected = 3) }
        ) { padding ->
            ProgressContent(
                workouts = sampleProgressWorkouts(now.time),
                contentPadding = padding,
                now = now.time,
                timeZone = java.util.TimeZone.getTimeZone("UTC"),
                selection = com.example.liftassistant.domain.progress.RangeSelection(com.example.liftassistant.domain.progress.RangePreset.THREE_MONTHS),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** The Progress tab on All time: totals since the first workout, with averages (R-PG-11). */
@PreviewTest
@PhonePreviews
@Composable
fun ProgressAllTimeScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.progress_title), canNavigateBack = false) },
            bottomBar = { BottomBar(selected = 3) }
        ) { padding ->
            ProgressContent(
                workouts = sampleProgressWorkouts(now.time),
                contentPadding = padding,
                now = now.time,
                timeZone = java.util.TimeZone.getTimeZone("UTC"),
                selection = com.example.liftassistant.domain.progress.RangeSelection(com.example.liftassistant.domain.progress.RangePreset.ALL_TIME),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** Workouts left running, with suggested end times (R-PG-17), and the Progress tab banner. */
@PreviewTest
@PhonePreviews
@Composable
fun LongWorkoutsScreenshot() {
    fun timing(id: Int, name: String, daysAgo: Int, lengthMillis: Long, lastSetAfter: Long?) =
        com.example.liftassistant.data.WorkoutTiming(
            workoutId = id,
            name = name,
            date = Date(now.time - daysAgo * 24 * HOUR - 6 * HOUR),
            endTime = Date(now.time - daysAgo * 24 * HOUR - 6 * HOUR + lengthMillis),
            lastSetAt = lastSetAfter?.let { Date(now.time - daysAgo * 24 * HOUR - 6 * HOUR + it) }
        )
    val workouts = com.example.liftassistant.domain.progress.LongWorkouts.find(
        listOf(
            timing(1, "Upper A", 40, 62 * 60_000L, null),
            timing(2, "Lower A", 38, 58 * 60_000L, null),
            timing(3, "Upper B", 12, 51 * HOUR, 68 * 60_000L),
            timing(4, "Lower B", 3, 9 * HOUR + 20 * 60_000L, null),
        )
    )
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.long_workouts_title), canNavigateBack = true) }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                com.example.liftassistant.ui.progress.LongWorkoutsBanner(
                    count = workouts.size,
                    onReview = {},
                    modifier = Modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.small)
                )
                com.example.liftassistant.ui.progress.LongWorkoutsContent(
                    workouts = workouts,
                    onFix = {},
                    onFixAll = {},
                    onOpen = {},
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(),
                    now = now.time
                )
            }
        }
    }
}

/** The lower half of the Progress tab: sets per muscle group and recent PRs (R-PG-14, R-PG-15). */
@PreviewTest
@PhonePreviews
@Composable
fun ProgressBalanceAndPrsScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.progress_title), canNavigateBack = false) },
            bottomBar = { BottomBar(selected = 3) }
        ) { padding ->
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.listGap),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.screenMargin)
            ) {
                TagBalanceCard(tagSets = sampleTagSets())
                RecentPrsCard(prs = sampleRecentPrs(now.time), now = now.time, onPrClick = {})
            }
        }
    }
}

@PreviewTest
@PhonePreviews
@Composable
fun ProgressEmptyScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.progress_title), canNavigateBack = false) },
            bottomBar = { BottomBar(selected = 3) }
        ) { padding ->
            ProgressContent(workouts = emptyList(), contentPadding = padding, now = now.time, modifier = Modifier.fillMaxSize())
        }
    }
}
