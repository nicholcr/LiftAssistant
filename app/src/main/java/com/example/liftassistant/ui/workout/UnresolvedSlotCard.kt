package com.example.liftassistant.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.liftassistant.R
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.ui.components.ExercisePickerDialog
import com.example.liftassistant.ui.theme.Spacing

/**
 * A flexible routine slot that has no exercise yet (R-WO-4): its name, tags and scheme, with a
 * button that opens the picker (limited to exercises with the slot's tags) and a Skip button.
 */
@Composable
internal fun UnresolvedSlotCard(
    unresolvedSlot: UnresolvedSlotItem,
    onExerciseSelected: (ExerciseWithCategories) -> Unit,
    modifier: Modifier = Modifier,
    onSkip: () -> Unit = {}
) {
    var showExercisePicker by remember { mutableStateOf(false) }
    val slotName = unresolvedSlot.routineSlot.name ?: stringResource(R.string.flexible_slot)

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.small)
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = stringResource(R.string.flexible_slot_label),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(text = slotName, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = (unresolvedSlot.tags + unresolvedSlot.routineSlot.setScheme).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            unresolvedSlot.routineSlot.note?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                modifier = Modifier.padding(top = Spacing.extraSmall)
            ) {
                FilledTonalButton(
                    onClick = { showExercisePicker = true },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.choose_exercise),
                        modifier = Modifier.padding(start = Spacing.small)
                    )
                }
                TextButton(onClick = onSkip) { Text(stringResource(R.string.skip_slot)) }
            }
        }
    }

    if (showExercisePicker) {
        ExercisePickerDialog(
            title = stringResource(R.string.select_exercise_for_slot, slotName),
            exercises = unresolvedSlot.availableExercises,
            onExerciseSelected = {
                onExerciseSelected(it)
                showExercisePicker = false
            },
            onDismiss = { showExercisePicker = false }
        )
    }
}
