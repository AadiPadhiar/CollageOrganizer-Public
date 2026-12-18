package com.example.emptyactivity.components.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.emptyactivity.data.Event
import kotlinx.coroutines.delay

/** Displays the title, filters, and scrollable events provided by the screen. */
@Composable
fun MyEventsContent(
    events: List<Event>,
    selectedFilter: String,
    onFilterSelected: (String) -> Unit,
    onEventClick: (Event) -> Unit,
    remainingPhotos: Map<String, Int> = emptyMap(),
    allowanceErrors: Set<String> = emptySet(),
    currentUserId: String = "",
    modifier: Modifier = Modifier
) {
    // Refresh date-based labels while this screen is visible.
    val currentTimeMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "My Events",
            style = MaterialTheme.typography.headlineLarge
        )

        EventFilters(
            selectedFilter = selectedFilter,
            onFilterSelected = onFilterSelected
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(events, key = { it.id }) { event ->
                EventCard(
                    event = event,
                    remainingPhotos = remainingPhotos[event.id],
                    allowanceUnavailable = event.id in allowanceErrors,
                    currentTimeMillis = currentTimeMillis,
                    currentUserId = currentUserId,
                    onClick = { onEventClick(event) }
                )
            }
        }
    }
}
