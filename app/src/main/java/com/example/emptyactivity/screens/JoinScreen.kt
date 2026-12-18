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
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.emptyactivity.navigation.LocalNavController
import com.example.emptyactivity.navigation.Routes
import com.example.emptyactivity.viewmodel.MyEventsViewModel

/* Join tab.
   Lets a guest join someone else's film: scan the QR code with the camera,
   or type the film code. Guest enters the name shown on their photos.
   "Join film" opens Camera for that film. */
@Composable
fun JoinScreen(myEventsViewModel: MyEventsViewModel) {
    val navController = LocalNavController.current

    var code by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var isJoining by remember { mutableStateOf(false) }

    // Shows each join result once, when the view model sends it
    LaunchedEffect(Unit) {
        myEventsViewModel.joinMessages.collect { result ->
            message = result
            isJoining = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Join an Event",
            style = MaterialTheme.typography.headlineMedium
        )

        TextField(
            value = code,
            onValueChange = {
                code = it
                message = ""
            },
            label = { Text("Event Code") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            onClick = {
                if (code.isBlank()) {
                    message = "Please enter an event code."
                } else {
                    isJoining = true
                    myEventsViewModel.joinEvent(code)
                }
            },
            enabled = !isJoining,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isJoining) "Joining..." else "Join Event")
        }

        if (message.isNotBlank()) {
            Text(
                text = message,
                color = if (message.startsWith("Successfully")) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
        }
    }
}