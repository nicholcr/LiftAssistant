@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.example.liftassistant.ui.workout_routine

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import com.example.liftassistant.ui.components.SegmentGap
import com.example.liftassistant.ui.components.segmentShape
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
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.components.ExercisePickerDialog
import com.example.liftassistant.ui.components.PickerListItem
import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.ui.theme.LiftAssistantTheme
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * The routine's name and its exercises. Each exercise is a collapsed row (number, name, scheme)
 * so the routine reads as a list and is easy to reorder; tapping one opens its settings. Saving
 * is in the screen's top bar.
 */
@Composable
fun RoutineForm(
    formState: RoutineFormState,
    availableExercises: List<ExerciseWithCategories>,
    availableTags: List<Category>,
    onNameChange: (String) -> Unit,
    onSlotUpdate: (Int, RoutineSlotFormState) -> Unit,
    onSlotRemove: (Int) -> Unit,
    onSlotReorder: (Int, Int) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    initiallyExpandedOrder: Int? = null
) {
    val lazyListState = rememberLazyListState()
    val reorderableLazyListState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        onMove = { from, to -> onSlotReorder(from.index - 1, to.index - 1) }
    )
    var expandedOrder by rememberSaveable { mutableStateOf(initiallyExpandedOrder) }

    // Open a newly added exercise and bring it into view; the first item is the name field.
    var previousSlotCount by remember { mutableIntStateOf(formState.slots.size) }
    LaunchedEffect(formState.slots.size) {
        if (formState.slots.size > previousSlotCount) {
            expandedOrder = formState.slots.last().order
            lazyListState.animateScrollToItem(formState.slots.size)
        }
        previousSlotCount = formState.slots.size
    }

    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        state = lazyListState,
        contentPadding = PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection) + Spacing.screenMargin,
            end = contentPadding.calculateEndPadding(layoutDirection) + Spacing.screenMargin,
            top = contentPadding.calculateTopPadding(),
            // Room to scroll the last exercise clear of the Add exercise button.
            bottom = contentPadding.calculateBottomPadding() + 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(SegmentGap),
        modifier = modifier
    ) {
        item {
            Column(modifier = Modifier.padding(top = Spacing.small, bottom = Spacing.medium)) {
                OutlinedTextField(
                    value = formState.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.routine_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = formState.name.isBlank() && formState.name != ""
                )
                Spacer(modifier = Modifier.height(Spacing.large))
                Text(
                    text = stringResource(R.string.routine_slots_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = Spacing.extraSmall)
                )
                if (formState.slots.isEmpty()) {
                    Spacer(modifier = Modifier.height(Spacing.small))
                    Text(
                        text = stringResource(R.string.empty_routine_form),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = Spacing.extraSmall)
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
                    number = index + 1,
                    slot = slot,
                    availableExercises = availableExercises,
                    availableTags = availableTags,
                    isExpanded = expandedOrder == slot.order,
                    isDragging = isDragging,
                    onToggleExpanded = {
                        expandedOrder = if (expandedOrder == slot.order) null else slot.order
                    },
                    onSlotUpdate = { updatedSlot -> onSlotUpdate(index, updatedSlot) },
                    onSlotRemove = { onSlotRemove(index) },
                    dragHandle = {
                        DragHandle(
                            modifier = Modifier.draggableHandle()
                        )
                    },
                    shape = segmentShape(index, formState.slots.size)
                )
            }
        }
    }
}

@Composable
fun RoutineSlotCard(
    number: Int,
    slot: RoutineSlotFormState,
    availableExercises: List<ExerciseWithCategories>,
    availableTags: List<Category>,
    isExpanded: Boolean,
    isDragging: Boolean,
    onToggleExpanded: () -> Unit,
    onSlotUpdate: (RoutineSlotFormState) -> Unit,
    onSlotRemove: () -> Unit,
    dragHandle: @Composable () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    var showExercisePicker by remember { mutableStateOf(false) }
    val isFlexible = slot.slotType == SlotType.Flexible
    val title = when {
        isFlexible -> slot.name.ifBlank { stringResource(R.string.flexible_slot) }
        else -> slot.fixedExercise?.name ?: stringResource(R.string.select_exercise)
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = if (isDragging) 8.dp else 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        onClickLabel = stringResource(if (isExpanded) R.string.collapse else R.string.expand),
                        onClick = onToggleExpanded
                    )
                    .padding(vertical = Spacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(Spacing.minTouchTarget), contentAlignment = Alignment.Center) { dragHandle() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            if (isFlexible) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.primaryContainer,
                            CircleShape
                        )
                ) {
                    if (isFlexible) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = stringResource(R.string.flexible_slot),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = "$number",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = Spacing.medium)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (!isFlexible && slot.fixedExercise == null) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val details = listOfNotNull(
                        slot.setScheme.takeIf { it.isNotBlank() },
                        slot.tags.takeIf { isFlexible && it.isNotEmpty() }?.joinToString(", ") { it.name },
                        slot.note.takeIf { !isExpanded && it.isNotBlank() }
                    )
                    if (details.isNotEmpty()) {
                        Text(
                            text = details.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = Spacing.medium)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(start = Spacing.medium, end = Spacing.medium, bottom = Spacing.small),
                    verticalArrangement = Arrangement.spacedBy(Spacing.small)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (isFlexible) {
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
                            horizontalArrangement = Arrangement.spacedBy(Spacing.small)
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
                    } else {
                        OutlinedButton(
                            onClick = { showExercisePicker = true },
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                            Text(
                                text = stringResource(R.string.change_exercise),
                                modifier = Modifier.padding(start = Spacing.small)
                            )
                        }
                    }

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
                    TextButton(
                        onClick = onSlotRemove,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Text(
                            text = stringResource(R.string.remove_slot),
                            modifier = Modifier.padding(start = Spacing.small)
                        )
                    }
                }
            }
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
    ExercisePickerDialog(
        title = stringResource(if (onFlexibleSelected != null) R.string.add_exercise else R.string.change_exercise),
        exercises = availableExercises,
        onExerciseSelected = { onExerciseSelected(it.exercise) },
        onDismiss = onDismiss,
        header = onFlexibleSelected?.let { onFlexible ->
            {
                PickerListItem(
                    title = stringResource(R.string.add_flexible_slot),
                    supportingText = stringResource(R.string.add_flexible_slot_description),
                    onClick = onFlexible,
                    leadingContent = { Icon(Icons.Default.Shuffle, contentDescription = null) },
                    emphasized = true
                )
            }
        }
    )
}
