@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.example.liftassistant.ui.workout

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.example.liftassistant.R
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.domain.workout.ExerciseCardRules
import com.example.liftassistant.domain.workout.TypoWarning

/**
 * Confirms ending the workout. Lists the PRs it will save (P-CARD-8) and offers to complete the
 * sets that were filled in but not ticked, on by default so a forgotten ✓ loses nothing.
 */
@Composable
internal fun EndWorkoutDialog(
    isSaving: Boolean,
    filledInNotCompleted: Int,
    newPrs: (includeFilledIn: Boolean) -> List<NewPr>,
    onConfirm: (completeFilledIn: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var completeFilledIn by remember { mutableStateOf(true) }
    val prs = newPrs(completeFilledIn)
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(stringResource(R.string.end_workout)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))) {
                Text(stringResource(R.string.end_workout_confirmation))
                if (filledInNotCompleted > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = completeFilledIn,
                                role = Role.Checkbox,
                                onValueChange = { completeFilledIn = it }
                            )
                    ) {
                        Checkbox(checked = completeFilledIn, onCheckedChange = null)
                        Text(
                            text = pluralStringResource(
                                R.plurals.complete_filled_in_sets,
                                filledInNotCompleted,
                                filledInNotCompleted
                            ),
                            modifier = Modifier.padding(start = dimensionResource(R.dimen.padding_small))
                        )
                    }
                }
                if (prs.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.new_prs_title),
                        style = MaterialTheme.typography.titleSmall
                    )
                    prs.forEach { pr ->
                        Text(
                            text = stringResource(
                                R.string.new_pr_line,
                                pr.exerciseName,
                                ExerciseCardRules.formatWeight(pr.weight),
                                ExerciseCardRules.formatWeight(pr.previousPr)
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(completeFilledIn) },
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator()
                } else {
                    Text(stringResource(R.string.confirm))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

/** P-CARD-7: "1600 lb is 1415 lb above your PR. Is that right?" */
@Composable
internal fun TypoCheckDialog(
    warning: TypoWarning,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.typo_check_title)) },
        text = {
            Text(
                stringResource(
                    if (warning.isPr) R.string.typo_check_above_pr else R.string.typo_check_above_last_time,
                    ExerciseCardRules.formatWeight(warning.weight),
                    ExerciseCardRules.formatWeight(warning.difference)
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.typo_check_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.typo_check_fix)) }
        }
    )
}

@Composable
internal fun AddExerciseDialog(
    exerciseList: List<ExerciseWithCategories>,
    onExerciseSelected: (ExerciseWithCategories) -> Unit,
    onQuickAdd: ((String) -> Unit)?,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.add_exercise)
) {
    var searchQuery by remember { mutableStateOf("") }
    val newExerciseLabel = stringResource(R.string.new_exercise)
    val filteredExercises = remember(exerciseList, searchQuery) {
        if (searchQuery.isBlank()) exerciseList
        else exerciseList.filter {
            it.exercise.name.contains(searchQuery, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(
                    dimensionResource(R.dimen.padding_small)
                )
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search_exercises)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(
                        items = filteredExercises,
                        key = { it.exercise.id }
                    ) { exerciseWithCategories ->
                        TextButton(
                            onClick = { onExerciseSelected(exerciseWithCategories) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = exerciseWithCategories.exercise.name,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                if (exerciseWithCategories.categories.isNotEmpty()) {
                                    Text(
                                        text = exerciseWithCategories.categories
                                            .joinToString(", ") { it.name },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
                if (onQuickAdd != null) {
                HorizontalDivider()
                TextButton(
                    onClick = {
                        onQuickAdd(
                            searchQuery.ifBlank { newExerciseLabel }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null
                    )
                    Text(
                        text = if (searchQuery.isBlank())
                            stringResource(R.string.create_and_add_new_exercise)
                        else
                            stringResource(R.string.create_and_add_exercise, searchQuery),
                        modifier = Modifier.padding(
                            start = dimensionResource(R.dimen.padding_small)
                        )
                    )
                }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
