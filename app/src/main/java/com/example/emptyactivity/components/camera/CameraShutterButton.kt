package com.example.emptyactivity.components.camera

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Displays a circular shutter button.
 * Disables the button and shows progress while a photo is being captured.
 */
@Composable
fun CameraShutterButton(
    isCapturing: Boolean,
    onTakePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onTakePhoto,
        enabled = !isCapturing,
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Color.Black
        ),
        modifier = modifier
            .padding(vertical = 16.dp)
            .size(72.dp)
            .semantics {
                contentDescription =
                    if (isCapturing) "Capturing photo" else "Take photo"
            }
    ) {
        if (isCapturing) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.Black,
                strokeWidth = 2.dp
            )
        }
    }
}