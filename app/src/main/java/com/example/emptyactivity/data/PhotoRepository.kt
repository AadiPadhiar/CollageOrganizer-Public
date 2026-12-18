package com.example.emptyactivity.data

import android.net.Uri
import kotlinx.coroutines.flow.Flow

interface PhotoRepository {
    suspend fun uploadPhoto(
        eventId: String,
        uploaderId: String,
        imageUri: Uri,
    ): Photo

    fun observePhotos(eventId: String, uploaderId: String? = null): Flow<List<Photo>>

    fun observeRemainingPhotos(
        eventId: String,
        userId: String
    ): Flow<Int>

    suspend fun deletePhoto(eventId: String, photoId: String)
}
