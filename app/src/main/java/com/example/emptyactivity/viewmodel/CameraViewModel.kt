package com.example.emptyactivity.viewmodel

import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.LifecycleCameraController
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import java.io.File
import java.util.concurrent.Executor
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.emptyactivity.data.FirebasePhotoRepository
import com.example.emptyactivity.data.PhotoRepository
import com.example.emptyactivity.data.Session
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class CameraViewModel(
    private val photoRepository: PhotoRepository = FirebasePhotoRepository()
) : ViewModel() {
    private val _hasCameraPermission = mutableStateOf(false)
    val hasCameraPermission: State<Boolean>
        get() = _hasCameraPermission

    private val _isCapturing = mutableStateOf(false)
    val isCapturing: State<Boolean>
        get() = _isCapturing

    private val _captureMessage = mutableStateOf("")
    val captureMessage: State<String>
        get() = _captureMessage

    private val _capturedPhoto = mutableStateOf<File?>(null)
    val capturedPhoto: State<File?>
        get() = _capturedPhoto

    private val _isSubmitting = mutableStateOf(false)
    val isSubmitting: State<Boolean>
        get() = _isSubmitting

    private val _submissionMessage = mutableStateOf("")
    val submissionMessage: State<String>
        get() = _submissionMessage


    fun retakePhoto() {
        if (_isCapturing.value || _isSubmitting.value) return

        _capturedPhoto.value?.delete()
        _capturedPhoto.value = null
        _captureMessage.value = ""
        _submissionMessage.value = ""
    }

    fun updateCameraPermission(granted: Boolean){
        _hasCameraPermission.value = granted
    }

    fun takePhoto(
        controller: LifecycleCameraController,
        directory: File,
        executor: Executor
    ) {
        if(_isCapturing.value) return

        _isCapturing.value = true
        _captureMessage.value = ""

        var photoFile: File? = null

        //Used AI Here
        // Create a temporary JPEG file and ask CameraX to save the photo.
        // Update capture state on success and delete incomplete files on failure.
        try {
            val file = File.createTempFile("capture_", ".jpg", directory)
            photoFile = file

            val outputOptions = ImageCapture.OutputFileOptions.Builder(file)
                .build()

            controller.takePicture(
                outputOptions,
                executor,
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(
                        outputFileResults: ImageCapture.OutputFileResults
                    ) {
                        _capturedPhoto.value = file
                        _captureMessage.value = "Photo captured successfully"
                        _isCapturing.value = false
                    }

                    override fun onError(exception: ImageCaptureException) {
                        file.delete()
                        _captureMessage.value =
                            "Capture failed: ${exception.message}"
                        _isCapturing.value = false
                    }
                }
            )
        } catch (exception: Exception) {
            photoFile?.delete()
            _captureMessage.value = "Capture failed: ${exception.message}"
            _isCapturing.value = false
        }
        }
    /**
     * Uploads the captured photo and saves its event album record.
     * Keeps the local photo available if submission fails.
     */
    fun submitPhoto(eventId: String, onSubmitted: () -> Unit) {
        if (_isSubmitting.value) return

        val file = _capturedPhoto.value ?: return
        val user = Session.currentUser

        if (user == null) {
            _submissionMessage.value = "Please sign in to submit photos"
            return
        }

        _isSubmitting.value = true
        _submissionMessage.value = ""

        viewModelScope.launch {
            try {
                photoRepository.uploadPhoto(
                    eventId = eventId,
                    uploaderId = user.id,
                    imageUri = Uri.fromFile(file)
                )

                file.delete()
                _capturedPhoto.value = null
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _submissionMessage.value =
                    "Submission failed: ${exception.message}"
                return@launch
            } finally {
                _isSubmitting.value = false
            }

            onSubmitted()
        }
    }
    }
