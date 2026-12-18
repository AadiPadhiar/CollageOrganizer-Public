package com.example.emptyactivity.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Source

class FirebasePhotoRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : PhotoRepository {

    private val events = db.collection("events")

    private fun ensureUploadWindow(
        startAt: Timestamp?,
        endAt: Timestamp?
    ) {
        check(startAt != null && endAt != null) {
            "Event dates are invalid."
        }

        val now = Timestamp.now()

        check(now >= startAt && now < endAt) {
            if (now < startAt) {
                "Photo uploads are unavailable until the event starts."
            } else {
                "This event has ended. Photo uploads are closed."
            }
        }
    }

    override suspend fun uploadPhoto(
        eventId: String,
        uploaderId: String,
        imageUri: Uri
    ): Photo {
        val eventDocument = events.document(eventId)

        val usageDocument = eventDocument
            .collection("photoUsage")
            .document(uploaderId)

        // Retrieve the event from the server.
        val eventSnapshot = eventDocument.get(Source.SERVER).await()

        check(eventSnapshot.exists()) {
            "Event not found"
        }

        // Check whether the current time is within the upload window.
        val startAt = eventSnapshot.getTimestamp("startAt")
        val endAt = eventSnapshot.getTimestamp("endAt")

        ensureUploadWindow(startAt, endAt)

        // Retrieve the user's photo usage.
        val usageSnapshot = usageDocument.get(Source.SERVER).await()

        val allowance = eventSnapshot.getLong("photoCount") ?: 0L
        val usedCount = usageSnapshot.getLong("usedCount") ?: 0L

        check(usedCount < allowance) {
            "You have used all your photos for this event"
        }

        val downloadUrl = uploadImageToCloudinary(
            imageUri = imageUri,
            startAt = startAt,
            endAt = endAt
        )
        val photoDocument = eventDocument.collection("photos").document()

        val photo = Photo(
            id = photoDocument.id,
            downloadUrl = downloadUrl,
            uploaderId = uploaderId,
            countsTowardAllowance = true
        )

        // Recheck inside the transaction in case another device submitted a photo.
        db.runTransaction { transaction ->
            val currentEvent = transaction.get(eventDocument)
            val currentUsage = transaction.get(usageDocument)

            val currentStartAt = currentEvent.getTimestamp("startAt")
            val currentEndAt = currentEvent.getTimestamp("endAt")

            ensureUploadWindow(currentStartAt, currentEndAt)

            val currentAllowance = currentEvent.getLong("photoCount") ?: 0L
            val currentUsedCount = currentUsage.getLong("usedCount") ?: 0L

            check(currentUsedCount < currentAllowance) {
                "You have used all your photos for this event"
            }

            transaction.set(photoDocument, photo)

            transaction.set(
                usageDocument,
                mapOf(
                    "usedCount" to currentUsedCount + 1,
                    "lastPhotoId" to photoDocument.id
                )
            )

            Unit
        }.await()

        return photo
    }

    override fun observePhotos(eventId: String, uploaderId: String?): Flow<List<Photo>> =
        callbackFlow {
            val photos = events.document(eventId).collection("photos")
            val query = if (uploaderId == null) {
                photos
            } else {
                photos.whereEqualTo("uploaderId", uploaderId)
            }
            val registration = query.addSnapshotListener { snapshot, error ->

                    if (error != null) {
                        close(error)
                    } else {
                        val photos = snapshot?.documents?.mapNotNull {
                            it.toObject(Photo::class.java)?.copy(id = it.id)
                        } ?: emptyList()

                        trySend(photos)
                    }
                }

            awaitClose {
                registration.remove()
            }
        }

    override suspend fun deletePhoto(eventId: String, photoId: String) {
        val eventDocument = events.document(eventId)
        val photoDocument = eventDocument.collection("photos").document(photoId)

        db.runTransaction { transaction ->
            val eventSnapshot = transaction.get(eventDocument)
            val photoSnapshot = transaction.get(photoDocument)

            if (photoSnapshot.exists()) {
                val countsTowardAllowance =
                    photoSnapshot.getBoolean("countsTowardAllowance") == true

                val endAt = eventSnapshot.getTimestamp("endAt")
                val shouldRefund = endAt != null && Timestamp.now() < endAt

                if (countsTowardAllowance && shouldRefund) {
                    val uploaderId = requireNotNull(
                        photoSnapshot.getString("uploaderId")
                    ) {
                        "This photo has no uploader"
                    }

                    val usageDocument = eventDocument
                        .collection("photoUsage")
                        .document(uploaderId)

                    val usageSnapshot = transaction.get(usageDocument)
                    val usedCount = usageSnapshot.getLong("usedCount") ?: 0L

                    check(usedCount > 0) {
                        "The photo allowance counter is missing or invalid"
                    }

                    transaction.set(
                        usageDocument,
                        mapOf(
                            "usedCount" to usedCount - 1,
                            "lastPhotoId" to photoId
                        )
                    )
                }

                transaction.delete(photoDocument)
            }

            Unit
        }.await()
    }
    override fun observeRemainingPhotos(
        eventId: String,
        userId: String
    ): Flow<Int> = callbackFlow {
        val eventDocument = events.document(eventId)
        val usageDocument = eventDocument
            .collection("photoUsage")
            .document(userId)

        var allowance: Int? = null
        var usedCount: Int? = null

        fun sendRemaining() {
            val limit = allowance ?: return
            val used = usedCount ?: return

            trySend((limit - used).coerceAtLeast(0))
        }

        val eventListener = eventDocument.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot == null || !snapshot.exists()) {
                close(IllegalStateException("Event not found"))
            } else {
                allowance = snapshot.getLong("photoCount")?.toInt() ?: 0
                sendRemaining()
            }
        }

        val usageListener = usageDocument.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else {
                usedCount = snapshot?.getLong("usedCount")?.toInt() ?: 0
                sendRemaining()
            }
        }

        awaitClose {
            eventListener.remove()
            usageListener.remove()
        }
    }
}
