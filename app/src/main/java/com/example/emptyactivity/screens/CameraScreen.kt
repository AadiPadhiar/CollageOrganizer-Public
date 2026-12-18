package com.example.emptyactivity.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emptyactivity.components.camera.CameraCaptureContent
import com.example.emptyactivity.components.camera.CameraPermissionContent
import com.example.emptyactivity.viewmodel.CameraViewModel
import com.example.emptyactivity.components.camera.PhotoReviewContent
import com.example.emptyactivity.navigation.LocalNavController

/* Camera for a film. (What we want to do)
   Film name and time left at the top, live camera preview in the middle.
   Controls: flash, zoom (0.5 / 1x), flip camera, shutter button.
   Shot counter shows how many shots the guest has used (e.g. 21 of 27).
   Thumbnail of the last photo opens Photo. */

/**
 * Used AI here
 * Checks camera permission when the screen opens and lets the user request access.
 * Updates the ViewModel with the permission result.
 */
@Composable
fun CameraScreen(
    eventId: String,
    cameraViewModel: CameraViewModel = viewModel()
) {
    val context = LocalContext.current

    val navController = LocalNavController.current

    val cameraController = remember(context) {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
        }
    }

    val requestCameraPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraViewModel.updateCameraPermission(granted)
    }

    LaunchedEffect(context, cameraViewModel) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        cameraViewModel.updateCameraPermission(granted)

        if (!granted) {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    val capturedPhoto = cameraViewModel.capturedPhoto.value

    if (capturedPhoto != null) {
        PhotoReviewContent(
            photo = capturedPhoto,
            isSubmitting = cameraViewModel.isSubmitting.value,
            submissionMessage = cameraViewModel.submissionMessage.value,
            onRetake = {
                cameraViewModel.retakePhoto()
            },
            onSubmit = {
                cameraViewModel.submitPhoto(eventId) {
                    navController.popBackStack()
                }
            }
        )
    } else if (cameraViewModel.hasCameraPermission.value) {
        CameraCaptureContent(
            cameraController = cameraController,
            isCapturing = cameraViewModel.isCapturing.value,
            captureMessage = cameraViewModel.captureMessage.value,
            onTakePhoto = {
                cameraViewModel.takePhoto(
                    controller = cameraController,
                    directory = context.cacheDir,
                    executor = ContextCompat.getMainExecutor(context)
                )
            }
        )
    } else {
        CameraPermissionContent(
            onRequestPermission = {
                requestCameraPermission.launch(Manifest.permission.CAMERA)
            }
        )
    }
}