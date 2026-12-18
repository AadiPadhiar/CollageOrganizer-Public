package com.example.emptyactivity.components.create

import android.app.DatePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import java.util.Calendar
import java.util.TimeZone

@Composable
fun CustomDatePicker(
    selectedDateMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val currentOnDateSelected by rememberUpdatedState(onDateSelected)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    // The selected date is stored as a UTC date-only timestamp.
    val calendar = Calendar.getInstance(
        TimeZone.getTimeZone("UTC")
    ).apply {
        timeInMillis = selectedDateMillis
    }

    val dialog = remember(context, selectedDateMillis) {
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val selectedDate = Calendar.getInstance(
                    TimeZone.getTimeZone("UTC")
                ).apply {
                    clear()
                    set(year, month, day, 0, 0, 0)
                }

                currentOnDateSelected(selectedDate.timeInMillis)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    // Show the dialog once when this composable enters composition.
    DisposableEffect(dialog) {
        dialog.setOnCancelListener {
            currentOnDismiss()
        }

        dialog.setOnDismissListener {
            currentOnDismiss()
        }

        dialog.show()

        onDispose {
            dialog.dismiss()
        }
    }
}