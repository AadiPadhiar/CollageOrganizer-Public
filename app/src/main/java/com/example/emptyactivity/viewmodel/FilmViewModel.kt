package com.example.emptyactivity.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emptyactivity.data.Event
import com.example.emptyactivity.data.EventRepository
import com.example.emptyactivity.data.FirebaseEventRepository
import com.example.emptyactivity.data.FirebasePhotoRepository
import com.example.emptyactivity.data.Photo
import com.example.emptyactivity.data.PhotoRepository
import com.example.emptyactivity.data.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.util.Log
import com.google.firebase.Timestamp
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext

data class FilmUiState(
    val event: Event? = null,
    val photos: List<Photo> = emptyList(),
    val isEventStarted: Boolean = false,
    val isEventEnded: Boolean = false,
    val photosRevealed: Boolean = false,
    val isLoadingPhotos: Boolean = true,
    val photoMessage: String = "",
    val isUploading: Boolean = false,
    val uploadMessage: String = "",
    val deletingPhotoId: String? = null,
    val deleteMessage: String = "",
    val remainingPhotos: Int? = null,
    val allowanceMessage: String = ""
)

class FilmViewModel(
    private val eventRepository: EventRepository = FirebaseEventRepository(),
    private val photoRepository: PhotoRepository = FirebasePhotoRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(FilmUiState())

    private var allowanceJob: Job? = null
    private var photoObservationJob: Job? = null
    val uiState: StateFlow<FilmUiState> = _uiState.asStateFlow()

    fun loadEvent(eventId: String) {
        observeAllowance(eventId)

        // Stop observing the previous event, if necessary.
        photoObservationJob?.cancel()

        _uiState.update {
            it.copy(
                event = null,
                photos = emptyList(),
                isEventStarted = false,
                isEventEnded = false,
                photosRevealed = false,
                isLoadingPhotos = true,
                photoMessage = ""
            )
        }

        photoObservationJob = viewModelScope.launch {
            val event = try {
                eventRepository.getEventById(eventId)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(isLoadingPhotos = false, photoMessage = "Could not load event")
                }
                return@launch
            }

            if (event == null) {
                _uiState.update {
                    it.copy(isLoadingPhotos = false, photoMessage = "Event not found")
                }
                return@launch
            }

            val userId = Session.currentUser?.id
            if (userId == null) {
                _uiState.update {
                    it.copy(isLoadingPhotos = false, photoMessage = "Please sign in")
                }
                return@launch
            }

            val startAt = event.startAt
            val endAt = event.endAt

            _uiState.update {
                val now = System.currentTimeMillis()

                it.copy(
                    event = event,
                    isEventStarted = startAt != null &&
                            now >= startAt.toDate().time,
                    isEventEnded = endAt != null &&
                            now >= endAt.toDate().time
                )
            }

            val ownPhotosJob = launch {
                observePhotoList(eventId, userId, revealed = false)
            }

            // Own photos remain available even for older events without an end date.
            if (endAt == null) {
                ownPhotosJob.join()
                return@launch
            }

            // Update the event's start/end status as time passes.
            while (isActive) {
                val now = System.currentTimeMillis()

                val hasStarted = startAt != null &&
                        now >= startAt.toDate().time

                val hasEnded = now >= endAt.toDate().time

                _uiState.update {
                    it.copy(
                        isEventStarted = hasStarted,
                        isEventEnded = hasEnded
                    )
                }

                if (hasEnded) {
                    break
                }

                val nextBoundary = if (!hasStarted && startAt != null) {
                    startAt.toDate().time
                } else {
                    endAt.toDate().time
                }

                val remainingTime = (nextBoundary - now).coerceAtLeast(1L)

                delay(minOf(remainingTime, 60_000L))
            }

            ownPhotosJob.cancelAndJoin()
            _uiState.update {
                it.copy(photos = emptyList(), isLoadingPhotos = true, photoMessage = "")
            }
            observePhotoList(eventId, uploaderId = null, revealed = true)
        }
    }

    // Retry around the reveal boundary if device time is ahead of Firestore time.
    private suspend fun observePhotoList(
        eventId: String,
        uploaderId: String?,
        revealed: Boolean
    ) {
        while (currentCoroutineContext().isActive) {
            try {
                photoRepository.observePhotos(eventId, uploaderId).collect { photos ->
                    _uiState.update {
                        it.copy(
                            photos = photos,
                            photosRevealed = revealed,
                            isLoadingPhotos = false,
                            photoMessage = ""
                        )
                    }
                }
                return
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        photos = emptyList(),
                        isLoadingPhotos = false,
                        photoMessage = "Could not load photos: ${exception.message}"
                    )
                }
                delay(5_000L)
            }
        }
    }

    fun uploadPhoto(eventId: String, imageUri: Uri) {
        if (_uiState.value.isUploading) return

        val event = _uiState.value.event

        if (event == null || event.startAt == null || event.endAt == null) {
            _uiState.update {
                it.copy(uploadMessage = "Event dates are invalid.")
            }
            return
        }

        val now = Timestamp.now()

        if (now < event.startAt) {
            _uiState.update {
                it.copy(
                    uploadMessage = "Photo uploads are unavailable until the event starts."
                )
            }
            return
        }

        if (now >= event.endAt) {
            _uiState.update {
                it.copy(
                    isEventEnded = true,
                    uploadMessage = "This event has ended. Photos can no longer be uploaded."
                )
            }
            return
        }

        if ((_uiState.value.remainingPhotos ?: 0) <= 0) {
            _uiState.update {
                it.copy(uploadMessage = "No photo slots are currently available")
            }
            return
        }

        val user = Session.currentUser
        if (user == null) {
            _uiState.update {
                it.copy(uploadMessage = "Please sign in to upload photos")
            }
            return
        }

        _uiState.update {
            it.copy(
                isUploading = true,
                uploadMessage = "Uploading photo..."
            )
        }

        viewModelScope.launch {
            try {
                photoRepository.uploadPhoto(
                    eventId = eventId,
                    uploaderId = user.id,
                    imageUri = imageUri
                )

                _uiState.update {
                    it.copy(uploadMessage = "Photo added to the album")
                }
            } catch (exception: kotlinx.coroutines.CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        uploadMessage = "Upload failed: ${exception.message}"
                    )
                }
            } finally {
                _uiState.update {
                    it.copy(isUploading = false)
                }
            }
        }
    }
    fun deletePhoto(eventId: String, photoId: String) {
        if (_uiState.value.deletingPhotoId != null) return

        _uiState.update {
            it.copy(deletingPhotoId = photoId, deleteMessage = "")
        }

        viewModelScope.launch {
            try {
                photoRepository.deletePhoto(eventId, photoId)

                _uiState.update {
                    it.copy(deleteMessage = "Photo removed from the album")
                }
            } catch (exception: kotlinx.coroutines.CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        deleteMessage = "Could not remove photo: ${exception.message}"
                    )
                }
            } finally {
                _uiState.update {
                    it.copy(deletingPhotoId = null)
                }
            }
        }
    }
    private fun observeAllowance(eventId: String) {
        allowanceJob?.cancel()

        _uiState.update {
            it.copy(remainingPhotos = null, allowanceMessage = "")
        }

        val userId = Session.currentUser?.id
        if (userId == null) {
            _uiState.update {
                it.copy(allowanceMessage = "Please sign in")
            }
            return
        }

        allowanceJob = viewModelScope.launch {
            photoRepository.observeRemainingPhotos(eventId, userId)
                .catch { exception ->
                    _uiState.update {
                        it.copy(
                            remainingPhotos = null,
                            allowanceMessage =
                                "Could not load photo allowance: ${exception.message}"
                        )
                    }
                }
                .collect { remaining ->
                    _uiState.update {
                        it.copy(
                            remainingPhotos = remaining,
                            allowanceMessage = ""
                        )
                    }
                }
        }
    }
}
