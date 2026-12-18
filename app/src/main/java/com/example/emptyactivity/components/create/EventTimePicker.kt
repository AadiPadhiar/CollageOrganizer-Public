package com.example.emptyactivity.components.create

import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable

/**
 * A time picker for an event
 *
 * @param title Title of the time picker.
 * @param modifier Modifier used to customize the layout.
 * @param onDismiss Callback invoked when the time picker is dismissed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventTimePicker(title: String, onTimeSelected: (String) -> Unit, onDismiss: () -> Unit) {
    val timePickerState = rememberTimePickerState();

    TimePickerDialog(
        onDismissRequest = {
            onDismiss();
        },
        confirmButton = {
            Button(
                onClick = {
                    onTimeSelected(String.format("%02d:%02d", timePickerState.hour, timePickerState.minute));
                }
            ) {
                Text("OK")
            }
        },
        title = {
            Text(title)
        },
        dismissButton = {
            Button(
                onClick = {
                    onDismiss()
                }
            ) {
                Text("Cancel")
            }
        }
    ) {
        TimePicker(state = timePickerState)
    }
}