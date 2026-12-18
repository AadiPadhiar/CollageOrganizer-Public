package com.example.emptyactivity.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.emptyactivity.components.create.EventTimePicker
import com.example.emptyactivity.data.Event
import com.example.emptyactivity.data.Session
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.emptyactivity.components.create.CustomDatePicker
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * A form to create an event
 *
 * @param onEventCreated Callback invoked when an event is submitted.
 */
@Composable
fun EventCreator(
    onEventCreated: (Event) -> Unit,
    creationError: String? = null
) {
    var eventName by rememberSaveable { mutableStateOf("") }
    var occasion by rememberSaveable { mutableStateOf("") }
    var photoAllowance by rememberSaveable { mutableStateOf("") }
    var startTime by rememberSaveable { mutableStateOf("Not selected") }
    var endTime by rememberSaveable { mutableStateOf("Not selected") }

    var showStartTimePicker by rememberSaveable { mutableStateOf(false) }
    var showEndTimePicker by rememberSaveable { mutableStateOf(false) }

    var startDateMillis by rememberSaveable {
        mutableStateOf(todayUtcDateMillis())
    }

    var endDateMillis by rememberSaveable {
        mutableStateOf(todayUtcDateMillis())
    }

    var showStartDatePicker by rememberSaveable {
        mutableStateOf(false)
    }

    var showEndDatePicker by rememberSaveable {
        mutableStateOf(false)
    }

    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Create Event",
            style = MaterialTheme.typography.headlineMedium
        )

        TextField(
            value = eventName,
            onValueChange = {
                eventName = it
                errorMessage = null
            },
            label = { Text("Event Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        TextField(
            value = photoAllowance,
            onValueChange = {
                photoAllowance = it
                errorMessage = null
            },
            label = { Text("Photo Allowance") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        TextField(
            value = occasion,
            onValueChange = {
                occasion = it
                errorMessage = null
            },
            label = { Text("Occasion") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            onClick = { showStartDatePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Start Date: ${formatSelectedDate(startDateMillis)}")
        }

        Button(
            onClick = { showStartTimePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Start Time: $startTime")
        }

        Button(
            onClick = { showEndDatePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("End Date: ${formatSelectedDate(endDateMillis)}")
        }

        Button(
            onClick = { showEndTimePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("End Time: $endTime")
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (creationError != null) {
            Text(
                text = creationError,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = {
                val allowance = photoAllowance.toIntOrNull()

                when {
                    eventName.isBlank() ->
                        errorMessage = "Enter an event name."

                    allowance == null || allowance <= 0 ->
                        errorMessage = "Photo allowance must be a positive integer."

                    startTime == "Not selected" ||
                            endTime == "Not selected" ->
                        errorMessage = "Time selection necessary."

                    else -> {
                        // Only combine the date and time after validating the times.
                        val startAt = combineDateAndTime(startDateMillis, startTime)
                        val endAt = combineDateAndTime(endDateMillis, endTime)

                        if (!endAt.toDate().after(startAt.toDate())) {
                            errorMessage = "The event must end after it starts."
                        } else {
                            val newEvent = Event(
                                id = "",
                                name = eventName.trim(),
                                occasion = occasion,
                                status = "",
                                code = (100000..999999).random().toString(),
                                photoCount = allowance,
                                hostId = Session.currentUser?.id ?: "",
                                hostName = Session.currentUser?.name?.trim().orEmpty(),
                                guestIds = emptyList(),
                                startTime = startTime,
                                endTime = endTime,
                                startAt = startAt,
                                endAt = endAt
                            )

                            onEventCreated(newEvent)
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Create Event")
        }
    }

    if (showStartTimePicker) {
        EventTimePicker(
            "Start Time",
            { time ->
                startTime = time
                showStartTimePicker = false
            },
            { showStartTimePicker = false }
        )
    }

    if (showEndTimePicker) {
        EventTimePicker(
            "End Time",
            { time ->
                endTime = time
                showEndTimePicker = false
            },
            { showEndTimePicker = false }
        )
    }

    if (showStartDatePicker) {
        CustomDatePicker(
            selectedDateMillis = startDateMillis,
            onDateSelected = { startDateMillis = it },
            onDismiss = { showStartDatePicker = false }
        )
    }

    if (showEndDatePicker) {
        CustomDatePicker(
            selectedDateMillis = endDateMillis,
            onDateSelected = { endDateMillis = it },
            onDismiss = { showEndDatePicker = false }
        )
    }
}

private fun todayUtcDateMillis(): Long {
    val today = Calendar.getInstance()

    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(
            today.get(Calendar.YEAR),
            today.get(Calendar.MONTH),
            today.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun formatSelectedDate(dateMillis: Long): String {
    return SimpleDateFormat(
        "MMM d, yyyy",
        Locale.getDefault()
    ).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date(dateMillis))
}

private fun combineDateAndTime(
    dateMillis: Long,
    time: String
): Timestamp {
    val utcDate = Calendar.getInstance(
        TimeZone.getTimeZone("UTC")
    ).apply {
        timeInMillis = dateMillis
    }

    val parts = time.split(":")

    val calendar = Calendar.getInstance().apply {
        set(
            utcDate.get(Calendar.YEAR),
            utcDate.get(Calendar.MONTH),
            utcDate.get(Calendar.DAY_OF_MONTH),
            parts[0].toInt(),
            parts[1].toInt(),
            0
        )
        set(Calendar.MILLISECOND, 0)
    }

    return Timestamp(Date(calendar.timeInMillis))
}
