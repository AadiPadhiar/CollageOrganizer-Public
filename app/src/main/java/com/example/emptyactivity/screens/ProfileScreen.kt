package com.example.emptyactivity.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.emptyactivity.data.Session

/* Profile tab.
   Shows the user's avatar, name and email, plus stats (films, moments, their shots).
   Settings list: My films, Download all my photos, Notifications, Privacy & terms.
   Sign out button at the bottom. */
@Composable
fun ProfileScreen(onSignOut: () -> Unit) {
    val user = Session.currentUser

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Profile",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            text = user?.name ?: "",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = user?.email ?: "",
            style = MaterialTheme.typography.bodyMedium
        )

        Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sign out")
        }
    }
}
