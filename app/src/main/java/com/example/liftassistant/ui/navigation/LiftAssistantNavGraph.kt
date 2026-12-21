@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.style.TextOverflow
import com.example.liftassistant.ui.theme.tabularNumbers
import com.example.liftassistant.ui.workout.formatElapsedTime
import kotlinx.coroutines.delay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.liftassistant.R
import com.example.liftassistant.ui.settings.SettingsScreen
import com.example.liftassistant.ui.settings.SettingsDestination
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.data.Workout
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.exercise.AddExerciseDestination
import com.example.liftassistant.ui.exercise.AddExerciseScreen
import com.example.liftassistant.ui.exercise.EditExerciseDestination
import com.example.liftassistant.ui.exercise.EditExerciseScreen
import com.example.liftassistant.ui.exercise.ExerciseListDestination
import com.example.liftassistant.ui.exercise.ExerciseListScreen
import com.example.liftassistant.ui.exercise.ExerciseProgressDestination
import com.example.liftassistant.ui.exercise.ExerciseProgressScreen
import com.example.liftassistant.ui.home.HomeDestination
import com.example.liftassistant.ui.progress.ProgressDestination
import com.example.liftassistant.ui.progress.ProgressScreen
import com.example.liftassistant.ui.progress.LongWorkoutsDestination
import com.example.liftassistant.ui.progress.LongWorkoutsScreen
import com.example.liftassistant.ui.home.HomeScreen
import com.example.liftassistant.ui.home.HomeViewModel
import com.example.liftassistant.ui.workout.PerformWorkoutDestination
import com.example.liftassistant.ui.workout.PerformWorkoutScreen
import com.example.liftassistant.ui.workout.WorkoutSummaryDestination
import com.example.liftassistant.ui.workout.WorkoutSummaryScreen
import com.example.liftassistant.ui.workout_routine.AddWorkoutRoutineDestination
import com.example.liftassistant.ui.workout_routine.AddWorkoutRoutineScreen
import com.example.liftassistant.ui.workout_routine.EditWorkoutRoutineDestination
import com.example.liftassistant.ui.workout_routine.EditWorkoutRoutineScreen
import com.example.liftassistant.ui.workout_routine.WorkoutRoutineDestination
import com.example.liftassistant.ui.workout_routine.WorkoutRoutineListDestination
import com.example.liftassistant.ui.workout_routine.WorkoutRoutineListScreen
import com.example.liftassistant.ui.workout_routine.WorkoutRoutineScreen

@Composable
fun LiftAssistantNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val homeViewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val homeUiState by homeViewModel.homeUiState.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Full-screen tasks (a live workout, a form, settings) hide the bottom bar, so they get the
    // whole screen and can't be left by tapping a tab by accident.
    val showBottomBar = currentRoute !in fullScreenRoutes
    val showBanner = homeUiState.inProgressWorkout != null && showBottomBar
    // Starting from a routine is offered only when no workout is in progress (R-WO-2).
    val startRoutine: ((Int) -> Unit)? = if (homeUiState.inProgressWorkout == null) {
        { routineId -> navController.navigate("${PerformWorkoutDestination.route}?routineId=$routineId") }
    } else null

    val navigateToExerciseHistory: (Int) -> Unit = { exerciseId ->
        navController.navigate("${ExerciseProgressDestination.route}/$exerciseId")
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = expandVertically(expandFrom = Alignment.Top),
                exit = shrinkVertically(shrinkTowards = Alignment.Top)
            ) {
                Column {
                    ActiveWorkoutBanner(
                        inProgressWorkout = if (showBanner) homeUiState.inProgressWorkout else null,
                        onBannerClick = {
                            homeUiState.inProgressWorkout?.let { workout ->
                                navController.navigate(
                                    "${PerformWorkoutDestination.route}/${workout.id}"
                                ) {
                                    launchSingleTop = true
                                    restoreState = false
                                }
                            }
                        }
                    )
                    LiftAssistantBottomNavBar(navController = navController)
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.History.route,
            enterTransition = NavTransitions.enter,
            exitTransition = NavTransitions.exit,
            popEnterTransition = NavTransitions.popEnter,
            popExitTransition = NavTransitions.popExit,
            // Each screen's own Scaffold handles the status bar; consuming the shell's padding
            // here stops the screens from padding for the status bar a second time.
            modifier = modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            navigation(
                route = BottomNavItem.History.route,
                startDestination = HomeDestination.route
            ) {
                composable(route = HomeDestination.route) {
                    HomeScreen(
                        navigateToStartWorkout = {
                            navController.navigate(PerformWorkoutDestination.route)
                        },
                        navigateToStartWorkoutFromRoutine = { routineId ->
                            navController.navigate(
                                "${PerformWorkoutDestination.route}?routineId=$routineId"
                            )
                        },
                        navigateToWorkoutSummary = { workoutId ->
                            navController.navigate(
                                "${WorkoutSummaryDestination.route}/$workoutId"
                            )
                        },
                        navigateToSettings = {
                            navController.navigate(SettingsDestination.route)
                        }
                    )
                }
                composable(
                    route = WorkoutSummaryDestination.routeWithArgs,
                    arguments = listOf(navArgument(WorkoutSummaryDestination.workoutIdArg) {
                        type = NavType.IntType
                    })
                ) {
                    WorkoutSummaryScreen(
                        navigateBack = { navController.popBackStack() },
                        onNavigateUp = { navController.navigateUp() },
                        navigateToEditWorkout = { workoutId ->
                            navController.navigate("${PerformWorkoutDestination.route}/$workoutId")
                        }
                    )
                }
            }

            navigation(
                route = BottomNavItem.Exercises.route,
                startDestination = ExerciseListDestination.route
            ) {
                composable(route = ExerciseListDestination.route) {
                    ExerciseListScreen(
                        navigateToAddExercise = {
                            navController.navigate(AddExerciseDestination.route)
                        },
                        navigateToEditExercise = { exerciseId ->
                            navController.navigate(
                                "${EditExerciseDestination.route}/$exerciseId"
                            )
                        },
                        navigateToExerciseProgress = { exerciseId ->
                            navController.navigate("${ExerciseProgressDestination.route}/$exerciseId")
                        },
                        onNavigateUp = { navController.navigateUp() }
                    )
                }
                composable(
                    route = ExerciseProgressDestination.routeWithArgs,
                    arguments = listOf(navArgument(ExerciseProgressDestination.exerciseIdArg) {
                        type = NavType.IntType
                    })
                ) {
                    ExerciseProgressScreen(
                        navigateToEditExercise = { exerciseId ->
                            navController.navigate("${EditExerciseDestination.route}/$exerciseId")
                        },
                        navigateToWorkout = { workoutId ->
                            navController.navigate("${WorkoutSummaryDestination.exerciseTabRoute}/$workoutId")
                        },
                        onNavigateUp = { navController.navigateUp() }
                    )
                }
                composable(
                    route = WorkoutSummaryDestination.exerciseTabRouteWithArgs,
                    arguments = listOf(navArgument(WorkoutSummaryDestination.workoutIdArg) {
                        type = NavType.IntType
                    })
                ) {
                    WorkoutSummaryScreen(
                        navigateBack = { navController.popBackStack() },
                        onNavigateUp = { navController.navigateUp() },
                        navigateToEditWorkout = { workoutId ->
                            navController.navigate("${PerformWorkoutDestination.route}/$workoutId")
                        }
                    )
                }
                composable(route = AddExerciseDestination.route) {
                    AddExerciseScreen(
                        navigateBack = { navController.popBackStack() },
                        onNavigateUp = { navController.navigateUp() }
                    )
                }
                composable(
                    route = EditExerciseDestination.routeWithArgs,
                    arguments = listOf(navArgument(EditExerciseDestination.exerciseIdArg) {
                        type = NavType.IntType
                    })
                ) {
                    EditExerciseScreen(
                        navigateBack = { navController.popBackStack() },
                        onNavigateUp = { navController.navigateUp() }
                    )
                }
            }

            navigation(
                route = BottomNavItem.Routines.route,
                startDestination = WorkoutRoutineListDestination.route
            ) {
                composable(route = WorkoutRoutineListDestination.route) {
                    WorkoutRoutineListScreen(
                        onStartRoutine = startRoutine,
                        navigateToAddWorkoutRoutine = {
                            navController.navigate(AddWorkoutRoutineDestination.route)
                        },
                        navigateToWorkoutRoutine = { routineId ->
                            navController.navigate(
                                "${WorkoutRoutineDestination.route}/$routineId"
                            )
                        },
                        navigateToEditWorkoutRoutine = { routineId ->
                            navController.navigate(
                                "${EditWorkoutRoutineDestination.route}/$routineId"
                            )
                        },
                        onNavigateUp = { navController.navigateUp() }
                    )
                }
                composable(
                    route = WorkoutRoutineDestination.routeWithArgs,
                    arguments = listOf(navArgument(WorkoutRoutineDestination.routineIdArg) {
                        type = NavType.IntType
                    })
                ) {
                    WorkoutRoutineScreen(
                        onStartRoutine = startRoutine,
                        navigateToEditWorkoutRoutine = { routineId ->
                            navController.navigate(
                                "${EditWorkoutRoutineDestination.route}/$routineId"
                            )
                        },
                        onNavigateUp = { navController.navigateUp() }
                    )
                }
                composable(route = AddWorkoutRoutineDestination.route) {
                    AddWorkoutRoutineScreen(
                        navigateBack = { navController.popBackStack() },
                        onNavigateUp = { navController.navigateUp() }
                    )
                }
                composable(
                    route = EditWorkoutRoutineDestination.routeWithArgs,
                    arguments = listOf(navArgument(EditWorkoutRoutineDestination.routineIdArg) {
                        type = NavType.IntType
                    })
                ) {
                    EditWorkoutRoutineScreen(
                        navigateBack = { navController.popBackStack() },
                        onNavigateUp = { navController.navigateUp() }
                    )
                }
            }

            navigation(
                route = BottomNavItem.Progress.route,
                startDestination = ProgressDestination.route
            ) {
                composable(route = ProgressDestination.route) {
                    ProgressScreen(
                        navigateToExercise = { exerciseId ->
                            navController.navigate("${ExerciseProgressDestination.progressTabRoute}/$exerciseId")
                        },
                        navigateToLongWorkouts = { navController.navigate(LongWorkoutsDestination.route) }
                    )
                }
                composable(route = LongWorkoutsDestination.route) {
                    LongWorkoutsScreen(
                        navigateToWorkout = { workoutId ->
                            navController.navigate("${WorkoutSummaryDestination.progressTabRoute}/$workoutId")
                        },
                        onNavigateUp = { navController.navigateUp() }
                    )
                }
                composable(
                    route = ExerciseProgressDestination.progressTabRouteWithArgs,
                    arguments = listOf(navArgument(ExerciseProgressDestination.exerciseIdArg) {
                        type = NavType.IntType
                    })
                ) {
                    ExerciseProgressScreen(
                        navigateToEditExercise = { exerciseId ->
                            navController.navigate("${EditExerciseDestination.route}/$exerciseId")
                        },
                        navigateToWorkout = { workoutId ->
                            navController.navigate("${WorkoutSummaryDestination.progressTabRoute}/$workoutId")
                        },
                        onNavigateUp = { navController.navigateUp() }
                    )
                }
                composable(
                    route = WorkoutSummaryDestination.progressTabRouteWithArgs,
                    arguments = listOf(navArgument(WorkoutSummaryDestination.workoutIdArg) {
                        type = NavType.IntType
                    })
                ) {
                    WorkoutSummaryScreen(
                        navigateBack = { navController.popBackStack() },
                        onNavigateUp = { navController.navigateUp() },
                        navigateToEditWorkout = { workoutId ->
                            navController.navigate("${PerformWorkoutDestination.route}/$workoutId")
                        }
                    )
                }
            }

            composable(route = SettingsDestination.route) {
                SettingsScreen(
                    onNavigateUp = { navController.navigateUp() },
                    navigateToLongWorkouts = { navController.navigate(LongWorkoutsDestination.route) }
                )
            }
            composable(route = PerformWorkoutDestination.route) {
                PerformWorkoutScreen(
                    navigateBack = { navController.popBackStack() },
                    navigateToExerciseHistory = navigateToExerciseHistory,
                    navigateToWorkoutSummary = { workoutId ->
                        navController.navigate(
                            "${WorkoutSummaryDestination.route}/$workoutId"
                        ) {
                            popUpTo(PerformWorkoutDestination.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = PerformWorkoutDestination.routeWithArgs,
                arguments = listOf(navArgument(PerformWorkoutDestination.workoutIdArg) {
                    type = NavType.IntType
                })
            ) {
                PerformWorkoutScreen(
                    navigateBack = { navController.popBackStack() },
                    navigateToExerciseHistory = navigateToExerciseHistory,
                    navigateToWorkoutSummary = { workoutId ->
                        navController.navigate(
                            "${WorkoutSummaryDestination.route}/$workoutId"
                        ) {
                            popUpTo(PerformWorkoutDestination.routeWithArgs) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = PerformWorkoutDestination.routeWithRoutineArg,
                arguments = listOf(navArgument(PerformWorkoutDestination.routineIdArg) {
                    type = NavType.IntType
                    defaultValue = -1
                })
            ) {
                PerformWorkoutScreen(
                    navigateBack = { navController.popBackStack() },
                    navigateToExerciseHistory = navigateToExerciseHistory,
                    navigateToWorkoutSummary = { workoutId ->
                        navController.navigate(
                            "${WorkoutSummaryDestination.route}/$workoutId"
                        ) {
                            popUpTo(PerformWorkoutDestination.routeWithRoutineArg) {
                                inclusive = true
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LiftAssistantBottomNavBar(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    Surface {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = modifier
        ) {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            bottomNavItems.forEach { item ->
                NavigationBarItem(
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = stringResource(item.titleRes)
                        )
                    },
                    label = { Text(stringResource(item.titleRes)) },
                    selected = currentDestination?.hierarchy?.any {
                        it.route == item.route
                    } == true,
                    onClick = {
                        val currentRoute = navController.currentBackStackEntry?.destination?.route
                        if (currentRoute == PerformWorkoutDestination.routeWithArgs ||
                            currentRoute == PerformWorkoutDestination.route ||
                            currentRoute == PerformWorkoutDestination.routeWithRoutineArg) {
                            navController.popBackStack()
                        }
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    }
}

/** The workout still running, with its clock, above the tabs; tap to go back to it. */
@Composable
internal fun ActiveWorkoutBanner(
    inProgressWorkout: Workout?,
    onBannerClick: () -> Unit,
    modifier: Modifier = Modifier,
    now: () -> Long = System::currentTimeMillis
) {
    AnimatedVisibility(
        visible = inProgressWorkout != null,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        val start = inProgressWorkout?.date?.time
        fun elapsed() = start?.let { ((now() - it) / 1000).coerceAtLeast(0) } ?: 0L
        var elapsedSeconds by remember(start) { mutableLongStateOf(elapsed()) }
        LaunchedEffect(start) {
            while (start != null) {
                elapsedSeconds = elapsed()
                delay(1000L)
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = modifier
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.resume_workout)) { onBannerClick() }
                    .padding(horizontal = Spacing.medium, vertical = Spacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = Spacing.medium)
                ) {
                    Text(
                        text = inProgressWorkout?.name.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.workout_in_progress_for, formatElapsedTime(elapsedSeconds.toInt())),
                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = stringResource(R.string.resume),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .padding(horizontal = Spacing.medium, vertical = Spacing.small)
                )
            }
        }
    }
}

/** Routes that take the whole screen: the bottom bar and the resume banner are hidden there. */
private val fullScreenRoutes = setOf(
    PerformWorkoutDestination.route,
    PerformWorkoutDestination.routeWithArgs,
    PerformWorkoutDestination.routeWithRoutineArg,
    AddExerciseDestination.route,
    EditExerciseDestination.routeWithArgs,
    AddWorkoutRoutineDestination.route,
    EditWorkoutRoutineDestination.routeWithArgs,
    SettingsDestination.route,
)
