package com.example.emptyactivity.data

import android.content.Context

object TutorialPreferences {

    private const val PREFS_NAME = "tutorial_preferences"

    fun hasSeenTutorial(
        context: Context,
        userId: String
    ): Boolean {
        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        return preferences.getBoolean(
            "tutorial_seen_$userId",
            false
        )
    }

    fun markTutorialAsSeen(
        context: Context,
        userId: String
    ) {
        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        preferences.edit()
            .putBoolean("tutorial_seen_$userId", true)
            .apply()
    }
}