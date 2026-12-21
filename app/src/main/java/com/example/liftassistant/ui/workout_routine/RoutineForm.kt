@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.example.liftassistant.ui.workout_routine

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import com.example.liftassistant.ui.search.ListSearch
import com.example.liftassistant.ui.search.SearchField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.liftassistant.R
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun RoutineForm(
    formState: RoutineFormState,
    availableExercises: List<ExerciseWithCategories>,
    availableTags: List<Category>,
    onNameChange: (String) -> Unit,
    onSlotUpdate: (Int, RoutineSlotFormState) -> Unit,
    onSlotRemove: (Int) -> Unit,
    onSlotReorder: (Int, Int) -> Unit,
    onSaveClick: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val lazyListState = rememberLazyListState()
    val reorderableLazyListState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        onMove = { from, to -> onSlotReorder(from.index - 1, to.index - 1) }
    )

    // Bring a newly added exercise into view; the first item is the name field.
    var previousSlotCount by remember { mutableIntStateOf(formState.slots.size) }
    LaunchedEffect(formState.slots.size) {
        if (formState.slots.size > previousSlotCount && previousSlotCount > 0) {
            lazyListState.animateScrollToItem(formState.slots.size)
        }
        previousSlotCount = formState.slots.size
    }

    LazyColumn(
        state = lazyListState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small)),
        modifier = modifier.padding(horizontal = dimensionResource(R.dimen.padding_small))
    ) {
        item {
            Column(
                modifier = Modifier.padding(
                    vertical = dimensionResource(R.dimen.padding_small)
                )
            ) {
                OutlinedTextField(
                    value = formState.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.routine_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = formState.name.isBlank() && formState.name != ""
                )
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                Text(
                    text = stringResource(R.string.routine_slots_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (formState.slots.isEmpty()) {
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                    Text(
                        text = stringResource(R.string.empty_routine_form),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        itemsIndexed(
            items = formState.slots,
            key = { _, slot -> slot.order }
        ) { index, slot ->
            ReorderableItem(
                state = reorderableLazyListState,
                key = slot.order
            ) { isDragging ->
                RoutineSlotCard(
                    slot = slot,
                    availableExercises = availableExercises,
                    availableTags = availableTags,
                    isDragging = isDragging,
                    onSlotUpdate = { updatedSlot -> onSlotUpdate(index, updatedSlot) },
                    onSlotRemove = { onSlotRemove(index) },
                    dragHandle = {
                        DragHandle(
                            modifier = Modifier.draggableHandle()
                        )
                    }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
            Button(
                onClick = onSaveClick,
                enabled = formState.isValid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.save))
            }
            // Room to scroll the Save button clear of the Add exercise button.
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun RoutineSlotCard(
    slot: RoutineSlotFormState,
    availableExercises: List<ExerciseWithCategories>,
    availableTags: List<Category>,
    isDragging: Boolean,
    onSlotUpdate: (RoutineSlotFormState) -> Unit,
    onSlotRemove: () -> Unit,
    dragHandle: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExercisePicker by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isDragging) 8.dp else 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (slot.slotType) {
                    SlotType.Fixed -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClickLabel = stringResource(R.string.change_exercise)) {
                                showExercisePicker = true
                            }
                    ) {
                        Text(
                            text = slot.fixedExercise?.name ?: stringResource(R.string.select_exercise),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (slot.fixedExercise == null) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.change_exercise),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(start = dimensionResource(R.dimen.padding_small))
                                .size(18.dp)
                        )
                    }
                    SlotType.Flexible -> Text(
                        text = stringResource(R.string.flexible_slot),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
                dragHandle()
                IconButton(onClick = onSlotRemove) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.remove_slot)
                    )
                }
            }

            if (slot.slotType == SlotType.Flexible) {
                OutlinedTextField(
                    value = slot.name,
                    onValueChange = { onSlotUpdate(slot.copy(name = it)) },
                    label = { Text(stringResource(R.string.slot_name)) },
                    placeholder = { Text(stringResource(R.string.slot_name_placeholder)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = slot.name.isBlank() && slot.name != ""
                )
                Text(
                    text = stringResource(R.string.slot_tags_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (slot.tags.isEmpty()) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                ) {
                    availableTags.forEach { tag ->
                        val isSelected = slot.tags.any { it.id == tag.id }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val tags = if (isSelected) slot.tags.filter { it.id != tag.id }
                                else slot.tags + tag
                                onSlotUpdate(slot.copy(tags = tags))
                            },
                            label = { Text(tag.name) }
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.sets_and_reps),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SetSchemeEditor(
                scheme = slot.setScheme,
                onSchemeChange = { onSlotUpdate(slot.copy(setScheme = it)) }
            )

            OutlinedTextField(
                value = slot.note,
                onValueChange = { onSlotUpdate(slot.copy(note = it)) },
                label = { Text(stringResource(R.string.slot_note)) },
                placeholder = { Text(stringResource(R.string.slot_note_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 1,
                maxLines = 3
            )
        }
    }

    if (showExercisePicker) {
        RoutineExercisePickerDialog(
            availableExercises = availableExercises,
            onExerciseSelected = { exercise ->
                onSlotUpdate(slot.copy(fixedExercise = exercise))
                showExercisePicker = false
            },
            onFlexibleSelected = null,
            onDismiss = { showExercisePicker = false }
        )
    }
}

@Composable
fun DragHandle(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Default.DragHandle,
        contentDescription = stringResource(R.string.drag_to_reorder),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

/**
 * Searchable exercise list for a routine. With [onFlexibleSelected], the first row offers a
 * flexible slot instead of a specific exercise.
 */
@Composable
fun RoutineExercisePickerDialog(
    availableExercises: List<ExerciseWithCategories>,
    onExerciseSelected: (Exercise) -> Unit,
    onFlexibleSelected: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredExercises = remember(availableExercises, searchQuery) {
        ListSearch.filterExercises(availableExercises, searchQuery, categoryId = null)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (onFlexibleSelected != null) R.string.add_exercise else R.string.change_exercise))
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(
                    dimensionResource(R.dimen.padding_small)
                )
            ) {
                SearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.search_exercises),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (onFlexibleSelected != null) {
                        item(key = "flexible") {
                            PickerRow(
                                title = stringResource(R.string.add_flexible_slot),
                                subtitle = stringResource(R.string.add_flexible_slot_description),
                                onClick = onFlexibleSelected
                            )
                            HorizontalDivider()
                        }
                    }
                    items(
                        items = filteredExercises,
                        key = { it.exercise.id }
                    ) { exerciseWithCategories ->
                        PickerRow(
                            title = exerciseWithCategories.exercise.name,
                            subtitle = exerciseWithCategories.categories
                                .joinToString(", ") { it.name }
                                .ifEmpty { null },
                            onClick = { onExerciseSelected(exerciseWithCategories.exercise) }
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
private fun PickerRow(title: String, subtitle: String?, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutineFormEmptyPreview() {
    LiftAssistantTheme {
        RoutineForm(
            formState = RoutineFormState(),
            availableExercises = emptyList(),
            availableTags = listOf(Category(id = 1, name = "Push"), Category(id = 2, name = "Chest"), Category(id = 3, name = "Pull")),
            onNameChange = {},
            onSlotUpdate = { _, _ -> },
            onSlotRemove = {},
            onSlotReorder = { _, _ -> },
            onSaveClick = {},
            contentPadding = PaddingValues(0.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutineFormWithSlotsPreview() {
    LiftAssistantTheme {
        RoutineForm(
            formState = RoutineFormState(
                name = "Upper A",
                slots = listOf(
                    RoutineSlotFormState(
                        order = 0,
                        setScheme = "2x5, 1x5+",
                        slotType = SlotType.Fixed,
                        fixedExercise = Exercise(id = 1, name = "Bench Press"),
                        isValid = true
                    ),
                    RoutineSlotFormState(
                        order = 1,
                        setScheme = "3x8-12",
                        slotType = SlotType.Flexible,
                        name = "Push accessory",
                        tags = listOf(Category(id = 1, name = "Push"), Category(id = 2, name = "Chest")),
                        isValid = true
                    )
                ),
                isValid = true
            ),
            availableExercises = emptyList(),
            availableTags = listOf(Category(id = 1, name = "Push"), Category(id = 2, name = "Chest"), Category(id = 3, name = "Pull")),
            onNameChange = {},
            onSlotUpdate = { _, _ -> },
            onSlotRemove = {},
            onSlotReorder = { _, _ -> },
            onSaveClick = {},
            contentPadding = PaddingValues(0.dp)
        )
    }
}
