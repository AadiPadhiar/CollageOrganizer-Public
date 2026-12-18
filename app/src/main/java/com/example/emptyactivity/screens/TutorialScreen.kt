package com.example.emptyactivity.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.emptyactivity.R

@Composable
fun TutorialScreen() {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {

        Text(
            text = "Welcome to Collage Organizer!",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            text = "Your guide to creating events, sharing photos " +
                    "and collecting memories with friends.",
            style = MaterialTheme.typography.bodyLarge
        )

        TutorialSection(
            title = "1. Your Events",
            description = "The Films page is where you can find all " +
                    "your events. Use the All, Hosting and Joined " +
                    "filters to organize your events. Select an event " +
                    "to open its page."
        )

        TutorialSection(
            title = "2. Creating an Event",
            description = "Create your own event by providing its " +
                    "name, occasion, start and end dates, and photo " +
                    "allowance. Once created, you will automatically " +
                    "be taken to its event page.",
            imageRes = R.drawable.tutorial_02_create_event
        )

        TutorialSection(
            title = "3. Joining an Event",
            description = "Want to participate in someone else's " +
                    "event? Open the Join page and enter the six-digit " +
                    "event code provided by the host.",
            imageRes = R.drawable.tutorial_03_join_event
        )

        TutorialSection(
            title = "4. Taking and Uploading Photos",
            description = "During an active event, you can take " +
                    "pictures directly using your camera or select " +
                    "existing pictures from your gallery. Each user " +
                    "has a limited number of photo uploads based on " +
                    "the event's allowance."
        )

        TutorialSection(
            title = "5. Viewing Your Memories",
            description = "Once the event ends, its photo collection " +
                    "can be revealed to its members. Open the event " +
                    "page to browse the pictures shared by everyone."
        )

        TutorialSection(
            title = "6. Your Profile",
            description = "The Profile page contains your account " +
                    "information and account options. You can also " +
                    "return to this tutorial whenever you need help " +
                    "using the app."
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Enjoy collecting memories!",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun TutorialSection(
    title: String,
    description: String,
    imageRes: Int? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium
            )

            if (imageRes != null) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}