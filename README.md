# Collage Organizer

Collage Organizer is an Android app for friends and event hosts who want to collect everyone’s photos in one place. A host creates an event and shares a join code. Guests join, take or select photos, and add them to the shared event album.

## Why we built it

We built Collage Organizer as a team project for our Android development course. We wanted to make it easier to share photos from a gathering without chasing people through several group chats. The app organizes photos by event and tracks when guests can upload and how many photos each guest can share.

## My contribution

I built the camera flow in Kotlin and Jetpack Compose, including camera permissions, capture, preview, and photo submission. I also connected the My Events screen to the shared event repository and improved how it displays hosted and joined events, event status, and photo counts.

## How to run it

1. Open the project in Android Studio with JDK 17 and Android SDK 37.
2. Create a Firebase project and register an Android app with the package name `com.example.emptyactivity`. Enable email/password Authentication and create a Firestore database. Place your own `google-services.json` in `app/`.
3. Deploy the included `firestore.rules` to that Firebase project. The app uses these rules to restrict access to event members and enforce event permissions.
4. For photo uploads, create a Cloudinary cloud and an unsigned image upload preset. Add these settings to your user-level Gradle properties file, `%USERPROFILE%\.gradle\gradle.properties` on Windows.

   ```properties
   collageCloudinaryCloudName=your-cloud-name
   collageCloudinaryUploadPreset=your-upload-preset
   ```

5. Run the debug app on an Android device or emulator. Create your own account in the app and use a second account if you want to test joining an event.

## Technology

Kotlin, Jetpack Compose, CameraX, Firebase Authentication, Cloud Firestore, and Cloudinary.

## Contributors

Aadi Padhiar, Jainder Bal, and Alireza Satvati.
