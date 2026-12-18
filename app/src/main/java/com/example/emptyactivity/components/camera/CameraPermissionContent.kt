package com.example.emptyactivity.components.camera

import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun CameraPermissionContent(onRequestPermission: () -> Unit){
    Column() {
        Text("Allow camera access to take photos.")

        Button(onClick = onRequestPermission){
            Text("Allow camera access")
        }
    }
}