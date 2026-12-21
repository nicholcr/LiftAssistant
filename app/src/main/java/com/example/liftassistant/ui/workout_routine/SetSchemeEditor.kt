@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.workout_routine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.data.SetGroup
import com.example.liftassistant.data.SetScheme
import com.example.liftassistant.ui.theme.LiftAssistantTheme

private const val MAX_SETS = 20
private const val MAX_REPS = 100
private const val DEFAULT_RANGE_WIDTH = 4

/**
 * Edits a set scheme with steppers instead of text. Each row is one group of the scheme
 * (sets × reps, an optional top of the rep range, and AMRAP), so "2x5, 1x5+" is two rows.
 * The scheme is still stored as text; this parses it and writes back the canonical form.
 */
@Composable
fun SetSchemeEditor(
    scheme: String,
    onSchemeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val groups = SetScheme.parseGroups(scheme).ifEmpty { listOf(SetScheme.DEFAULT_GROUP) }

    fun update(newGroups: List<SetGroup>) = onSchemeChange(SetScheme.format(newGroups))
    fun updateGroup(index: Int, group: SetGroup) =
        update(groups.toMutableList().also { it[index] = group })

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        var firstSet = 1
        groups.forEachIndexed { index, group ->
            if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.small))
            // With more than one group, name the sets each covers ("Sets 1–2", "Set 3") so it is
            // clear that range and AMRAP apply to those sets only.
            if (groups.size > 1) {
                val lastSet = firstSet + group.sets - 1
                Text(
                    text = if (group.sets == 1) stringResource(R.string.set_group_single, firstSet)
                    else stringResource(R.string.set_group_range, firstSet, lastSet),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            firstSet += group.sets
            SetGroupRow(
                group = group,
                canRemove = groups.size > 1,
                onChange = { updateGroup(index, it) },
                onRemove = { update(groups.filterIndexed { i, _ -> i != index }) }
            )
        }
        TextButton(onClick = {
            // A new row usually follows the last one (e.g. a back-off or AMRAP set), so copy its reps.
            update(groups + groups.last().copy(sets = 1))
        }) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.size(Spacing.small))
            Text(stringResource(R.string.add_set_group))
        }
    }
}

/**
 * One group as labelled rows (Sets, Reps, and "Up to" when it has a rep range) so every
 * stepper button can be a full 48dp target, then the Range and AMRAP toggles.
 */
@Composable
private fun SetGroupRow(
    group: SetGroup,
    canRemove: Boolean,
    onChange: (SetGroup) -> Unit,
    onRemove: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepperLabel(stringResource(R.string.sets_label))
            Stepper(
                label = stringResource(R.string.sets_label),
                value = group.sets,
                range = 1..MAX_SETS,
                onValueChange = { onChange(group.copy(sets = it)) }
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepperLabel(stringResource(R.string.reps_label))
            // With a range, the lower bound stays below the top so the range never collapses.
            Stepper(
                label = stringResource(R.string.reps_label),
                value = group.reps,
                range = 1..(if (group.hasRange) group.repsMax - 1 else MAX_REPS),
                onValueChange = { reps ->
                    onChange(group.copy(reps = reps, repsMax = if (group.hasRange) group.repsMax else reps))
                }
            )
        }
        if (group.hasRange) {
            // On its own row so all three steppers fit a 360dp-wide phone at 48dp per button.
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepperLabel(stringResource(R.string.reps_max_label))
                Stepper(
                    label = stringResource(R.string.reps_max_label),
                    value = group.repsMax,
                    range = (group.reps + 1)..MAX_REPS,
                    onValueChange = { onChange(group.copy(repsMax = it)) }
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.small)
        ) {
            FilterChip(
                selected = group.hasRange,
                onClick = {
                    onChange(
                        if (group.hasRange) group.copy(repsMax = group.reps)
                        else group.copy(repsMax = (group.reps + DEFAULT_RANGE_WIDTH).coerceAtMost(MAX_REPS))
                    )
                },
                label = { Text(stringResource(R.string.rep_range)) }
            )
            FilterChip(
                selected = group.isAmrap,
                onClick = { onChange(group.copy(isAmrap = !group.isAmrap)) },
                label = { Text(stringResource(R.string.amrap)) }
            )
            Spacer(Modifier.weight(1f))
            if (canRemove) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.remove_set_group))
                }
            }
        }
    }
}

@Composable
private fun StepperLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.width(56.dp)
    )
}

/** A number between − and + buttons (48dp each), clamped to [range]. */
@Composable
private fun Stepper(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(
            onClick = { onValueChange((value - 1).coerceIn(range)) },
            enabled = value > range.first,
            modifier = Modifier.size(Spacing.minTouchTarget)
        ) {
            Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.decrease, label))
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 40.dp)
        )
        FilledTonalIconButton(
            onClick = { onValueChange((value + 1).coerceIn(range)) },
            enabled = value < range.last,
            modifier = Modifier.size(Spacing.minTouchTarget)
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.increase, label))
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun SetSchemeEditorPreview() {
    LiftAssistantTheme {
        SetSchemeEditor(scheme = "2x5, 1x8-12+", onSchemeChange = {})
    }
}
