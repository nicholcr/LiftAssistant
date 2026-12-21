@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.liftassistant.ui.exercise

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.components.ConfirmDeleteDialog
import com.example.liftassistant.data.Category
import com.example.liftassistant.domain.exercise.DeleteCategory
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import kotlinx.coroutines.launch

/**
 * The exercise's name, whether it is bodyweight, its tags, and (when editing) PR and latest
 * weight overrides. Saving is in the screen's top bar.
 */
@Composable
fun ExerciseForm(
    formState: ExerciseFormState,
    availableCategories: List<Category>,
    onFormStateChange: (ExerciseFormState) -> Unit,
    onAddCategory: suspend (String) -> Unit,
    onDeleteCategory: suspend (Category, Int?) -> DeleteCategory.Result,
    onRenameCategory: suspend (Category, String) -> Unit,
    onGetExerciseCount: suspend (Int) -> Int,
    modifier: Modifier = Modifier
) {
    var showCategoryManager by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenMargin, vertical = Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.large)
    ) {
        OutlinedTextField(
            value = formState.name,
            onValueChange = { onFormStateChange(formState.copy(name = it)) },
            label = { Text(stringResource(R.string.exercise_name)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = (formState.name.isBlank() && formState.name != "") ||
                formState.nameTakenBy != null,
            supportingText = formState.nameTakenBy?.let { existing ->
                { Text(stringResource(R.string.exercise_name_taken, existing)) }
            }
        )

        FormSection {
            ListItem(
                headlineContent = { Text(stringResource(R.string.bodyweight_exercise)) },
                supportingContent = { Text(stringResource(R.string.bodyweight_exercise_description)) },
                trailingContent = { Switch(checked = formState.isBodyweight, onCheckedChange = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.toggleable(
                    value = formState.isBodyweight,
                    role = Role.Switch,
                    onValueChange = { onFormStateChange(formState.copy(isBodyweight = it)) }
                )
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(R.string.categories), Modifier.weight(1f))
                TextButton(onClick = { showCategoryManager = true }) {
                    Text(stringResource(R.string.manage_categories))
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.small)
            ) {
                availableCategories.forEach { category ->
                    val isSelected = formState.selectedCategories.any { it.id == category.id }
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            val updatedCategories = if (isSelected) {
                                formState.selectedCategories.filter { it.id != category.id }
                            } else {
                                formState.selectedCategories + category
                            }
                            onFormStateChange(
                                formState.copy(selectedCategories = updatedCategories)
                            )
                        },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                        } else null,
                        label = { Text(category.name) }
                    )
                }
            }
        }

        if (formState.canOverrideStats) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                SectionTitle(stringResource(R.string.stats_override_title))
                FormSection {
                    Column(
                        modifier = Modifier.padding(Spacing.medium),
                        verticalArrangement = Arrangement.spacedBy(Spacing.small)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                            OutlinedTextField(
                                value = formState.prText,
                                onValueChange = { onFormStateChange(formState.copy(prText = it)) },
                                label = { Text(stringResource(R.string.pr_field)) },
                                singleLine = true,
                                isError = formState.prText.isNotBlank() && formState.prText.toFloatOrNull() == null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = formState.latestText,
                                onValueChange = { onFormStateChange(formState.copy(latestText = it)) },
                                label = { Text(stringResource(R.string.latest_field)) },
                                singleLine = true,
                                isError = formState.latestText.isNotBlank() && formState.latestText.toFloatOrNull() == null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = stringResource(R.string.stats_override_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showCategoryManager) {
        CategoryManagerDialog(
            availableCategories = availableCategories,
            onAddCategory = onAddCategory,
            onDeleteCategory = onDeleteCategory,
            onRenameCategory = onRenameCategory,
            onGetExerciseCount = onGetExerciseCount,
            onDismiss = { showCategoryManager = false }
        )
    }
}

/** A titled group on a form, in the primary color like the app's other section headers. */
@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = Spacing.extraSmall)
    )
}

/** A rounded tonal panel that groups related form controls. */
@Composable
internal fun FormSection(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth(),
        content = content
    )
}

@Composable
fun CategoryManagerDialog(
    availableCategories: List<Category>,
    onAddCategory: suspend (String) -> Unit,
    onDeleteCategory: suspend (Category, Int?) -> DeleteCategory.Result,
    onRenameCategory: suspend (Category, String) -> Unit,
    onGetExerciseCount: suspend (Int) -> Int,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var newCategoryName by remember { mutableStateOf("") }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    var replacementNeeded by remember { mutableStateOf<Pair<Category, Int>?>(null) }
    var exerciseCountForDelete by remember { mutableStateOf(0) }
    var editingCategoryId by remember { mutableStateOf<Int?>(null) }
    var editingCategoryName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.manage_categories)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(
                    Spacing.small
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(
                        Spacing.small
                    )
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        placeholder = { Text(stringResource(R.string.new_category_name)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                onAddCategory(newCategoryName)
                                newCategoryName = ""
                            }
                        },
                        enabled = newCategoryName.isNotBlank()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.add_category)
                        )
                    }
                }
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(
                        items = availableCategories,
                        key = { it.id }
                    ) { category ->
                        if (editingCategoryId == category.id) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(
                                    Spacing.small
                                )
                            ) {
                                OutlinedTextField(
                                    value = editingCategoryName,
                                    onValueChange = { editingCategoryName = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            onRenameCategory(category, editingCategoryName)
                                            editingCategoryId = null
                                        }
                                    },
                                    enabled = editingCategoryName.isNotBlank()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = stringResource(R.string.confirm)
                                    )
                                }
                                IconButton(
                                    onClick = { editingCategoryId = null }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.cancel)
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = !category.isBuiltIn) {
                                            editingCategoryId = category.id
                                            editingCategoryName = category.name
                                        }
                                )
                                if (category.isBuiltIn) {
                                    Text(
                                        text = stringResource(R.string.built_in_tag),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 12.dp)
                                    )
                                } else IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            exerciseCountForDelete =
                                                onGetExerciseCount(category.id)
                                            categoryToDelete = category
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.delete_category)
                                    )
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.done))
            }
        }
    )

    categoryToDelete?.let { category ->
        DeleteCategoryDialog(
            categoryName = category.name,
            exerciseCount = exerciseCountForDelete,
            onConfirm = {
                coroutineScope.launch {
                    val result = onDeleteCategory(category, null)
                    categoryToDelete = null
                    if (result is DeleteCategory.Result.NeedsReplacement) {
                        replacementNeeded = category to result.slotCount
                    }
                }
            },
            onDismiss = { categoryToDelete = null }
        )
    }

    replacementNeeded?.let { (category, slotCount) ->
        ReplacementTagDialog(
            categoryName = category.name,
            slotCount = slotCount,
            choices = availableCategories.filter { it.id != category.id },
            onPick = { replacement ->
                coroutineScope.launch {
                    onDeleteCategory(category, replacement.id)
                    replacementNeeded = null
                }
            },
            onDismiss = { replacementNeeded = null }
        )
    }
}

/** Asks which tag replaces a deleted tag in the routine slots that use it (section 5.1). */
@Composable
private fun ReplacementTagDialog(
    categoryName: String,
    slotCount: Int,
    choices: List<Category>,
    onPick: (Category) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.replace_tag_title, categoryName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Text(
                    LocalContext.current.resources.getQuantityString(
                        R.plurals.replace_tag_message, slotCount, categoryName, slotCount
                    )
                )
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    items(items = choices, key = { it.id }) { choice ->
                        Text(
                            text = choice.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(choice) }
                                .padding(vertical = 12.dp)
                        )
                        HorizontalDivider()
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

@Composable
private fun DeleteCategoryDialog(
    categoryName: String,
    exerciseCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    ConfirmDeleteDialog(
        title = stringResource(R.string.delete_category),
        message = if (exerciseCount > 0)
            stringResource(R.string.delete_category_warning, categoryName, exerciseCount)
        else
            stringResource(R.string.delete_category_confirmation, categoryName),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}
