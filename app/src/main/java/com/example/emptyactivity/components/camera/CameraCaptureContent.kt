package com.example.emptyactivity.components.camera

import androidx.camera.view.LifecycleCameraController
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height


/**
 * Displays the camera preview, shutter button, and capture result.
 * Calls onTakePhoto when the user presses the shutter button.
 */
@Composable
fun CameraCaptureContent(
    cameraController: LifecycleCameraController,
    isCapturing: Boolean,
    captureMessage: String,
    onTakePhoto: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        CameraPreview(
            cameraController = cameraController,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        CameraShutterButton(
            isCapturing = isCapturing,
            onTakePhoto = onTakePhoto,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = captureMessage)
        }
    }
}