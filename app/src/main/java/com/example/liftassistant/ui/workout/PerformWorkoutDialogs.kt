@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.example.liftassistant.ui.workout

import java.util.Date
import java.text.DateFormat
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.material.icons.filled.Flag
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.liftassistant.ui.theme.extendedColors
import com.example.liftassistant.ui.theme.tabularNumbers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.components.ExercisePickerDialog
import com.example.liftassistant.ui.components.PickerListItem
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.domain.workout.ExerciseCardRules
import com.example.liftassistant.domain.workout.TypoWarning

/**
 * Confirms finishing the workout: what was done, the PRs it will save (P-CARD-8), and an offer to
 * complete the sets that were filled in but not ticked, on by default so a forgotten ✓ loses
 * nothing.
 */
@Composable
internal fun EndWorkoutDialog(
    isSaving: Boolean,
    completedSets: Int,
    elapsed: String,
    filledInNotCompleted: Int,
    newPrs: (includeFilledIn: Boolean) -> List<NewPr>,
    onConfirm: (completeFilledIn: Boolean, endAt: Date?) -> Unit,
    onDismiss: () -> Unit,
    staleEnd: Date? = null
) {
    var completeFilledIn by remember { mutableStateOf(true) }
    // A workout left running ends at its last set by default (R-WO-14).
    var endAtLastSet by remember { mutableStateOf(true) }
    val prs = newPrs(completeFilledIn)
    val doneSets = completedSets + if (completeFilledIn) filledInNotCompleted else 0
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        icon = { Icon(Icons.Default.Flag, contentDescription = null) },
        title = { Text(stringResource(R.string.finish_workout_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                Text(
                    text = pluralStringResource(R.plurals.finish_workout_summary, doneSets, doneSets, elapsed),
                    style = MaterialTheme.typography.bodyLarge.tabularNumbers(),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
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
                            modifier = Modifier.padding(start = Spacing.small)
                        )
                    }
                }
                if (staleEnd != null) {
                    StaleEndChoice(
                        staleEnd = staleEnd,
                        endAtLastSet = endAtLastSet,
                        onChange = { endAtLastSet = it }
                    )
                }
                if (prs.isNotEmpty()) NewPrsPanel(prs)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(completeFilledIn, staleEnd?.takeIf { endAtLastSet }) },
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(ButtonDefaults.IconSize), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.finish))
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

/** "Nothing was ticked for a while": end at the last set (default) or now. */
@Composable
private fun StaleEndChoice(staleEnd: Date, endAtLastSet: Boolean, onChange: (Boolean) -> Unit) {
    Column(Modifier.selectableGroup()) {
        Text(
            text = stringResource(R.string.stale_end_question),
            style = MaterialTheme.typography.bodyMedium
        )
        listOf(
            true to stringResource(
                R.string.stale_end_at_last_set,
                DateFormat.getTimeInstance(DateFormat.SHORT).format(staleEnd)
            ),
            false to stringResource(R.string.stale_end_now)
        ).forEach { (option, label) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(selected = endAtLastSet == option, role = Role.RadioButton, onClick = { onChange(option) })
                    .padding(vertical = Spacing.extraSmall)
            ) {
                RadioButton(selected = endAtLastSet == option, onClick = null)
                Text(text = label, modifier = Modifier.padding(start = Spacing.small))
            }
        }
    }
}

/** The new PRs, in the record color: the part of finishing worth celebrating. */
@Composable
private fun NewPrsPanel(prs: List<NewPr>, modifier: Modifier = Modifier) {
    val record = MaterialTheme.extendedColors.record
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, record, MaterialTheme.shapes.medium)
            .padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small)
    ) {
        // The trophy bounces in once when the dialog opens (static in previews and screenshots).
        val inPreview = LocalInspectionMode.current
        val trophyScale = remember { Animatable(if (inPreview) 1f else 0.3f) }
        LaunchedEffect(Unit) {
            trophyScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessLow))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = record,
                modifier = Modifier.graphicsLayer {
                    scaleX = trophyScale.value
                    scaleY = trophyScale.value
                }
            )
            Text(
                text = stringResource(R.string.new_prs_title),
                style = MaterialTheme.typography.titleMedium,
                color = record,
                modifier = Modifier.padding(start = Spacing.small)
            )
        }
        prs.forEach { pr ->
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = pr.exerciseName,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.weight_value, ExerciseCardRules.formatWeight(pr.weight)),
                        style = MaterialTheme.typography.titleLarge,
                        color = record
                    )
                    Text(
                        text = stringResource(R.string.previous_pr, ExerciseCardRules.formatWeight(pr.previousPr)),
                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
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
    val newExerciseLabel = stringResource(R.string.new_exercise)
    ExercisePickerDialog(
        title = title,
        exercises = exerciseList,
        onExerciseSelected = onExerciseSelected,
        onDismiss = onDismiss,
        footer = onQuickAdd?.let { quickAdd ->
            { query ->
                PickerListItem(
                    title = if (query.isBlank()) stringResource(R.string.create_and_add_new_exercise)
                    else stringResource(R.string.create_and_add_exercise, query),
                    onClick = { quickAdd(query.ifBlank { newExerciseLabel }) },
                    leadingContent = { Icon(Icons.Default.Add, contentDescription = null) },
                    emphasized = true
                )
            }
        }
    )
}
