@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.workout_routine

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.R
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.navigation.NavigationDestination
import kotlinx.coroutines.launch

object AddWorkoutRoutineDestination : NavigationDestination {
    override val route = "add_workout_routine"
    override val titleRes = R.string.add_routine
}

object EditWorkoutRoutineDestination : NavigationDestination {
    override val route = "edit_workout_routine"
    override val titleRes = R.string.edit_routine
    const val routineIdArg = "routineId"
    val routeWithArgs = "$route/{$routineIdArg}"
}

@Composable
fun AddWorkoutRoutineScreen(
    navigateBack: () -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutineFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    RoutineFormScreen(
        title = stringResource(AddWorkoutRoutineDestination.titleRes),
        navigateBack = navigateBack,
        onNavigateUp = onNavigateUp,
        viewModel = viewModel,
        modifier = modifier
    )
}

@Composable
fun EditWorkoutRoutineScreen(
    navigateBack: () -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutineFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    RoutineFormScreen(
        title = stringResource(EditWorkoutRoutineDestination.titleRes),
        navigateBack = navigateBack,
        onNavigateUp = onNavigateUp,
        viewModel = viewModel,
        modifier = modifier
    )
}

@Composable
private fun RoutineFormScreen(
    title: String,
    navigateBack: () -> Unit,
    onNavigateUp: () -> Unit,
    viewModel: RoutineFormViewModel,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val coroutineScope = rememberCoroutineScope()
    val availableExercises by viewModel.availableExercises.collectAsState()
    val availableTags by viewModel.availableTags.collectAsState()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LiftAssistantTopAppBar(
                title = title,
                canNavigateBack = true,
                scrollBehavior = scrollBehavior,
                navigateUp = onNavigateUp
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = viewModel::addSlot) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_slot)
                )
            }
        }
    ) { innerPadding ->
        RoutineForm(
            formState = viewModel.formState,
            availableExercises = availableExercises,
            availableTags = availableTags,
            onNameChange = viewModel::updateName,
            onSlotUpdate = viewModel::updateSlot,
            onSlotRemove = viewModel::removeSlot,
            onSlotReorder = viewModel::reorderSlots,
            onSaveClick = {
                coroutineScope.launch {
                    viewModel.saveRoutine()
                    navigateBack()
                }
            },
            contentPadding = innerPadding,
            modifier = Modifier.fillMaxSize()
        )
    }
}
