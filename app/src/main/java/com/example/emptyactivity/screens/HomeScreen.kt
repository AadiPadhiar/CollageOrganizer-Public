package com.example.emptyactivity.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.emptyactivity.components.home.CreateEventButton
import com.example.emptyactivity.components.home.MyEventsContent
import com.example.emptyactivity.navigation.LocalNavController
import com.example.emptyactivity.navigation.Routes
import com.example.emptyactivity.viewmodel.MyEventsViewModel

/** Connects My Events state and navigation to the content and floating control. */
@Composable
fun HomeScreen(myEventsViewModel: MyEventsViewModel) {
    val navController = LocalNavController.current
    val uiState by myEventsViewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        MyEventsContent(
            events = uiState.filteredEvents,
            selectedFilter = uiState.selectedFilter,
            remainingPhotos = uiState.remainingPhotos,
            allowanceErrors = uiState.allowanceErrors,
            currentUserId = uiState.userId,
            onFilterSelected = myEventsViewModel::selectFilter,
            onEventClick = { event ->
                navController.navigate(Routes.Film.createRoute(event.id))
            }
        )

        CreateEventButton(
            onClick = {
                navController.navigate(Routes.Create.route)
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 32.dp)
        )
    }
}
