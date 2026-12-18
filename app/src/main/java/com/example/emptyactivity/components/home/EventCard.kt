package com.example.emptyactivity.components.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.emptyactivity.data.Event

@Composable
fun EventCard(
    event: Event,
    featured: Boolean = false,
    remainingPhotos: Int? = null,
    allowanceUnavailable: Boolean = false,
    currentTimeMillis: Long = System.currentTimeMillis(),
    currentUserId: String = "",
    onClick: () -> Unit
) {
    val startMillis = event.startAt?.toDate()?.time
    val endMillis = event.endAt?.toDate()?.time
    val status = when {
        startMillis == null || endMillis == null || endMillis <= startMillis ->
            event.status.ifBlank { "Dates unavailable" }
        currentTimeMillis < startMillis -> "Upcoming"
        currentTimeMillis >= endMillis -> "Ended"
        else -> "Live"
    }
    val isFeatured = featured || status == "Live"

    Card(
        modifier = Modifier.fillMaxWidth()
            .clickable { onClick() }
    ){
        Column(
            modifier = Modifier.padding(
                if (isFeatured) 24.dp else 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(
                if (isFeatured) 24.dp else 8.dp
            )

        ) {
            Text(
                text = event.name,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = when {
                    currentUserId.isNotBlank() && event.hostId == currentUserId ->
                        "Created by you"
                    event.hostName.isNotBlank() -> "Created by ${event.hostName}"
                    else -> "Creator unavailable"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = status,
                    color = if (status == "Live"){
                        MaterialTheme.colorScheme.error
                    } else{
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = when {
                        allowanceUnavailable -> "Photos unavailable"
                        remainingPhotos == null -> "Loading photos..."
                        else -> "$remainingPhotos of ${event.photoCount} left"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
