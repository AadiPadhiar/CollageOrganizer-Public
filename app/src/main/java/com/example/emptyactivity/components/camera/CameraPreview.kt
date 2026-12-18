package com.example.emptyactivity.components.camera


import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner


/**
 * Displays a live camera feed using the controller provided by CameraScreen.
 * Binds the controller to the screen's lifecycle so CameraX can start and stop
 * the camera as the screen becomes active or inactive.
 * Displays PreviewView inside Compose using AndroidView.
 * Keeps PreviewView connected to the supplied controller when Compose updates.
 * Unbinds the controller when this component leaves the composition.
 */
@Composable
fun CameraPreview(
    cameraController: LifecycleCameraController,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, cameraController) {
        cameraController.bindToLifecycle(lifecycleOwner)

        onDispose {
            cameraController.unbind()
        }
    }
    AndroidView(
        factory = { context ->
            PreviewView(context).apply {
                controller = cameraController
            }
        },
        update = {previewView ->
            previewView.controller = cameraController
        },
        modifier = modifier
    )
}
