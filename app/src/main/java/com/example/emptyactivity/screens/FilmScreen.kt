package com.example.emptyactivity.screens

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.emptyactivity.viewmodel.FilmViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.emptyactivity.navigation.LocalNavController
import com.example.emptyactivity.navigation.Routes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import com.example.emptyactivity.data.Photo
import com.example.emptyactivity.data.Session
import com.google.firebase.Timestamp

@Composable
fun FilmScreen(
    eventId: String,
    filmViewModel: FilmViewModel
) {
    val navController = LocalNavController.current

    val uiState by filmViewModel.uiState.collectAsStateWithLifecycle()

    val event = uiState.event

    val now = Timestamp.now()

    val canUploadNow = event?.let {
        it.startAt != null &&
                it.endAt != null &&
                now >= it.startAt &&
                now < it.endAt
    } == true

    var showPhotoOptions by remember { mutableStateOf(false) }

    var photoToRemove by remember { mutableStateOf<Photo?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        Log.d("FilmScreen", "Gallery result: $uri")

        if (uri != null) {
            val currentEvent = uiState.event
            val currentTime = Timestamp.now()

            val uploadAllowed = currentEvent?.let {
                it.startAt != null &&
                        it.endAt != null &&
                        currentTime >= it.startAt &&
                        currentTime < it.endAt
            } == true

            if (uploadAllowed) {
                filmViewModel.uploadPhoto(eventId, uri)
            }
        }
    }

    LaunchedEffect(eventId) {
        filmViewModel.loadEvent(eventId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val event = uiState.event

        if (event == null) {
            Text("Loading event...")
        } else {
            Text(
                text = event.name,
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = event.occasion,
                style = MaterialTheme.typography.bodyLarge
            )

            Text("Event code: ${event.code}")

            Text("Start: ${event.startTime}")
            Text("End: ${event.endTime}")

            val remainingPhotos = uiState.remainingPhotos

            Text(
                text = when {
                    uiState.allowanceMessage.isNotEmpty() ->
                        uiState.allowanceMessage

                    remainingPhotos == null ->
                        "Loading photo allowance..."

                    else ->
                        "$remainingPhotos of ${event.photoCount} photos remaining"
                }
            )

            Button(
                onClick = {
                    showPhotoOptions = true
                },
                enabled = canUploadNow &&
                        !uiState.isUploading &&
                        (uiState.remainingPhotos ?: 0) > 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Upload Photo")
            }

            if (event != null && !canUploadNow) {
                val message = when {
                    event.startAt == null || event.endAt == null ->
                        "Event dates are invalid."

                    Timestamp.now() < event.startAt ->
                        "Photo uploads will become available when the event starts."

                    else ->
                        "This event has ended. Photo uploads are no longer available."
                }

                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (uiState.uploadMessage.isNotEmpty()) {
                Text(uiState.uploadMessage)
            }

            if (uiState.deleteMessage.isNotEmpty()) {
                Text(uiState.deleteMessage)
            }

            Text(
                text = if (uiState.isEventEnded) "Shared album" else "Your photos",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (!uiState.photosRevealed) {
            Text("Other members' photos will be revealed after the event ends.")
        }

        if (uiState.photoMessage.isNotEmpty()) {
            Text(uiState.photoMessage)
        } else if (uiState.isLoadingPhotos) {
            Text("Loading photos...")
        } else if (uiState.photos.isEmpty()) {
            Text(
                if (uiState.photosRevealed) "No photos have been uploaded."
                else "You haven't uploaded any photos yet."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = uiState.photos,
                    key = { it.id }
                ) { photo ->
                    val currentUserId = Session.currentUser?.id
                    val canRemove = currentUserId != null &&
                        if (uiState.isEventEnded) {
                            uiState.event?.hostId == currentUserId
                        } else {
                            photo.uploaderId == currentUserId
                        }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box {
                            AsyncImage(
                                model = photo.downloadUrl,
                                contentDescription = "Photo uploaded by ${photo.uploaderId}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                                contentScale = ContentScale.Crop
                            )

                            if (canRemove) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            photoToRemove = photo
                                        },
                                        enabled = uiState.deletingPhotoId == null,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove photo from album",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "By ${photo.uploaderId}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
    if (showPhotoOptions) {
        AlertDialog(
            onDismissRequest = {
                showPhotoOptions = false
            },
            title = {
                Text("Add a Photo")
            },
            text = {
                Text("Would you like to take a photo or choose one from your gallery?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPhotoOptions = false

                        val currentEvent = uiState.event
                        val currentTime = Timestamp.now()

                        val uploadAllowed = currentEvent?.let {
                            it.startAt != null &&
                                    it.endAt != null &&
                                    currentTime >= it.startAt &&
                                    currentTime < it.endAt
                        } == true

                        if (uploadAllowed) {
                            navController.navigate(Routes.Camera.createRoute(eventId))
                        }
                    },
                    enabled = canUploadNow &&
                            !uiState.isUploading &&
                            (uiState.remainingPhotos ?: 0) > 0
                ) {
                    Text("Take Photo")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPhotoOptions = false
                        galleryLauncher.launch("image/*")
                    },
                    enabled = canUploadNow &&
                            !uiState.isUploading &&
                            (uiState.remainingPhotos ?: 0) > 0
                ) {
                    Text("Choose from Gallery")
                }
            }
        )
    }
    val selectedPhoto = photoToRemove

    if (selectedPhoto != null) {
        AlertDialog(
            onDismissRequest = {
                photoToRemove = null
            },
            title = {
                Text("Remove photo?")
            },
            text = {
                Text("Remove this photo from the album?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        photoToRemove = null
                        filmViewModel.deletePhoto(eventId, selectedPhoto.id)
                    },
                    enabled = uiState.deletingPhotoId == null
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        photoToRemove = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )

    }

}
