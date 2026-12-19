@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.liftassistant.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.example.liftassistant.R
import com.example.liftassistant.data.Workout
import com.example.liftassistant.domain.workout.UpdateWorkoutDetails
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/** Edits a finished workout's name, start and end (R-HI-4). */
@Composable
internal fun EditWorkoutDetailsDialog(
    workout: Workout,
    onSave: suspend (name: String, start: Date, end: Date) -> UpdateWorkoutDetails.Result,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var name by remember { mutableStateOf(workout.name) }
    var start by remember { mutableStateOf(workout.date) }
    var end by remember { mutableStateOf(workout.endTime ?: workout.date) }
    var error by remember { mutableStateOf<UpdateWorkoutDetails.Result?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_workout)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(stringResource(R.string.workout_name)) },
                    singleLine = true,
                    isError = error == UpdateWorkoutDetails.Result.BLANK_NAME,
                    modifier = Modifier.fillMaxWidth()
                )
                DateTimeRow(
                    label = stringResource(R.string.workout_start),
                    value = start,
                    onChange = { start = it; error = null }
                )
                DateTimeRow(
                    label = stringResource(R.string.workout_end),
                    value = end,
                    onChange = { end = it; error = null }
                )
                if (error == UpdateWorkoutDetails.Result.END_BEFORE_START) {
                    Text(
                        text = stringResource(R.string.workout_end_before_start),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                coroutineScope.launch {
                    val result = onSave(name, start, end)
                    if (result == UpdateWorkoutDetails.Result.SAVED) onDismiss() else error = result
                }
            }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

/** A label with a date button and a time button, each opening its picker. */
@Composable
private fun DateTimeRow(label: String, value: Date, onChange: (Date) -> Unit) {
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { pickingDate = true }) {
                Text(DateFormat.getDateInstance(DateFormat.MEDIUM).format(value))
            }
            OutlinedButton(onClick = { pickingTime = true }) {
                Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(value))
            }
        }
    }

    if (pickingDate) {
        // The date picker works in UTC midnights; keep the local time of day.
        val local = Calendar.getInstance().apply { time = value }
        val utcMidnight = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
        val state = rememberDatePickerState(initialSelectedDateMillis = utcMidnight)
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val picked = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                        local.set(picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH))
                        onChange(local.time)
                    }
                    pickingDate = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingDate = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (pickingTime) {
        val local = Calendar.getInstance().apply { time = value }
        val state = rememberTimePickerState(
            initialHour = local.get(Calendar.HOUR_OF_DAY),
            initialMinute = local.get(Calendar.MINUTE)
        )
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    local.set(Calendar.HOUR_OF_DAY, state.hour)
                    local.set(Calendar.MINUTE, state.minute)
                    local.set(Calendar.SECOND, 0)
                    onChange(local.time)
                    pickingTime = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingTime = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
