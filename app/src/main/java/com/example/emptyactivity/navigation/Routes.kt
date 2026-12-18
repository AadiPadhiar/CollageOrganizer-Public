package com.example.emptyactivity.navigation

sealed class Routes(val route: String) {
    object Login : Routes("LoginRoute")           // Sign in with email and password
    object CreateAccount : Routes("CreateAccountRoute") // Sign up with name, email and password
    // Bottom bar tabs
    object Home : Routes("HomeRoute")             // List of the user's films
    object Join : Routes("JoinRoute")             // Join someone else's film
    object Profile : Routes("ProfileRoute")       // User's account and settings
    object Tutorial : Routes("TutorialRoute")

    // Other screens
    object Create : Routes("CreateRoute")         // Host sets up a new film
    object Invite : Routes("InviteRoute")         // QR code + link to invite guests
    object Film : Routes("FilmRoute/{eventId}") {
        fun createRoute(eventId: String) =
            "FilmRoute/$eventId"
    }           // One film's page: stats, camera, photo grid
    object Camera : Routes("CameraRoute/{eventId}") {
        fun createRoute(eventId: String) =
            "CameraRoute/$eventId"
    }
    object Developing : Routes("DevelopingRoute") // Closed film waiting to be revealed
    object Photo : Routes("PhotoRoute")           // One photo in full size
}
