package com.example.emptyactivity.navigation

import android.content.Context
import androidx.navigation.NavHostController
import com.example.emptyactivity.data.Session
import com.example.emptyactivity.data.TutorialPreferences

fun navigateAfterAuthentication(
    context: Context,
    navController: NavHostController
) {
    val userId = Session.currentUser?.id ?: return

    val hasSeenTutorial =
        TutorialPreferences.hasSeenTutorial(context, userId)

    val destination = if (hasSeenTutorial) {
        Routes.Home.route
    } else {
        TutorialPreferences.markTutorialAsSeen(context, userId)
        Routes.Tutorial.route
    }

    navController.navigate(destination) {
        popUpTo(navController.graph.id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}