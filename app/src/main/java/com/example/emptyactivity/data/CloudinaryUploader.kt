package com.example.emptyactivity.data

import android.net.Uri
import com.example.emptyactivity.BuildConfig
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.google.firebase.Timestamp
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun uploadImageToCloudinary(
    imageUri: Uri,
    startAt: Timestamp?,
    endAt: Timestamp?
): String {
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

    val preset = BuildConfig.CLOUDINARY_UPLOAD_PRESET
    check(BuildConfig.CLOUDINARY_CLOUD_NAME.isNotBlank() && preset.isNotBlank()) {
        "Set the Cloudinary cloud name and upload preset in your Gradle properties to enable photo uploads."
    }

    return suspendCancellableCoroutine { continuation ->
        val requestId = MediaManager.get()
            .upload(imageUri)
            .unsigned(preset)
            .callback(object : UploadCallback {

                override fun onStart(requestId: String) {}

                override fun onProgress(
                    requestId: String,
                    bytes: Long,
                    totalBytes: Long
                ) {}

                override fun onSuccess(
                    requestId: String,
                    resultData: MutableMap<Any?, Any?>?
                ) {
                    if (!continuation.isActive) return

                    val url = resultData?.get("secure_url") as? String

                    if (url.isNullOrBlank()) {
                        continuation.resumeWithException(
                            IllegalStateException(
                                "Cloudinary did not return an image URL"
                            )
                        )
                    } else {
                        continuation.resume(url)
                    }
                }

                override fun onError(
                    requestId: String,
                    error: ErrorInfo
                ) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(
                            IllegalStateException(error.description)
                        )
                    }
                }

                override fun onReschedule(
                    requestId: String,
                    error: ErrorInfo
                ) {}
            })
            .dispatch()

        continuation.invokeOnCancellation {
            MediaManager.get().cancelRequest(requestId)
        }
    }
}