package com.example.emptyactivity

import android.app.Application
import com.cloudinary.android.MediaManager

/*
* Initializes Cloudinary once when the app process starts.
*/
class CollageApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        val cloudName = BuildConfig.CLOUDINARY_CLOUD_NAME
        if (cloudName.isNotBlank()) {
            MediaManager.init(this, mapOf("cloud_name" to cloudName, "secure" to true))
        }
    }
}