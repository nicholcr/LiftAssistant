package com.example.liftassistant.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.liftassistant.R
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.ui.search.ListSearch
import com.example.liftassistant.ui.search.SearchField
import com.example.liftassistant.ui.search.SearchFieldDefaults
import com.example.liftassistant.ui.theme.Spacing

/**
 * The one exercise picker: a search box over the exercises (matching names and tags) as list
 * rows with their tags underneath. Used to add an exercise to a workout or routine and to fill a
 * flexible slot.
 *
 * [header] goes above the exercises (the routine editor's "Flexible slot" row); [footer] goes
 * under the list and gets the current search text (the workout's "Create and add" action).
 */
@Composable
fun ExercisePickerDialog(
    title: String,
    exercises: List<ExerciseWithCategories>,
    onExerciseSelected: (ExerciseWithCategories) -> Unit,
    onDismiss: () -> Unit,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable (query: String) -> Unit)? = null
) {
    var query by remember { mutableStateOf("") }
    val results = remember(exercises, query) {
        ListSearch.filterExercises(exercises, query, categoryId = null)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = stringResource(R.string.search_exercises),
                    containerColor = SearchFieldDefaults.inDialogColor
                )
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    if (header != null) {
                        item(key = "header") {
                            header()
                            HorizontalDivider()
                        }
                    }
                    items(items = results, key = { it.exercise.id }) { item ->
                        PickerListItem(
                            title = item.exercise.name,
                            supportingText = item.categories.joinToString(", ") { it.name }
                                .ifEmpty { null },
                            onClick = { onExerciseSelected(item) }
                        )
                    }
                    if (results.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                text = stringResource(R.string.empty_searched_exercise_list),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Spacing.medium)
                            )
                        }
                    }
                }
                if (footer != null) {
                    HorizontalDivider()
                    footer(query)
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
