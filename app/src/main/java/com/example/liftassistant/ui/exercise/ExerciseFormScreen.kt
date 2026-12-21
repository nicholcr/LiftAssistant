@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.exercise

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.liftassistant.ui.components.SaveButton
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.navigation.NavigationDestination
import kotlinx.coroutines.launch

object AddExerciseDestination : NavigationDestination {
    override val route = "add_exercise"
    override val titleRes = R.string.add_exercise
}

object EditExerciseDestination : NavigationDestination {
    override val route = "edit_exercise"
    override val titleRes = R.string.edit_exercise
    const val exerciseIdArg = "exerciseId"
    val routeWithArgs = "$route/{$exerciseIdArg}"
}

@Composable
fun AddExerciseScreen(
    navigateBack: () -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExerciseFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    ExerciseFormScreen(
        title = stringResource(AddExerciseDestination.titleRes),
        navigateBack = navigateBack,
        onNavigateUp = onNavigateUp,
        viewModel = viewModel,
        modifier = modifier
    )
}

@Composable
fun EditExerciseScreen(
    navigateBack: () -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExerciseFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    ExerciseFormScreen(
        title = stringResource(EditExerciseDestination.titleRes),
        navigateBack = navigateBack,
        onNavigateUp = onNavigateUp,
        viewModel = viewModel,
        modifier = modifier
    )
}

@Composable
private fun ExerciseFormScreen(
    title: String,
    navigateBack: () -> Unit,
    onNavigateUp: () -> Unit,
    viewModel: ExerciseFormViewModel,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val coroutineScope = rememberCoroutineScope()
    val availableCategories by viewModel.availableCategories.collectAsState()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LiftAssistantTopAppBar(
                title = title,
                canNavigateBack = true,
                scrollBehavior = scrollBehavior,
                navigateUp = onNavigateUp,
                actions = {
                    SaveButton(
                        enabled = viewModel.formState.isValid,
                        onClick = {
                            coroutineScope.launch {
                                if (viewModel.saveExercise()) navigateBack()
                            }
                        }
                    )
                }
            )
        }
    ) { innerPadding ->
        ExerciseForm(
            formState = viewModel.formState,
            availableCategories = availableCategories,
            onFormStateChange = viewModel::updateFormState,
            onAddCategory = viewModel::addCategory,
            onDeleteCategory = viewModel::deleteCategory,
            onRenameCategory = viewModel::renameCategory,
            onGetExerciseCount = viewModel::getExerciseCountForCategory,
            modifier = Modifier.padding(innerPadding)
        )
    }
}
