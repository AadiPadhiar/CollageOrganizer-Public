
package com.example.emptyactivity.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private val DarkColorScheme = darkColorScheme(
    primary = AppText,
    onPrimary = AppBackground,

    secondary = AppTextMuted,
    onSecondary = AppBackground,

    background = AppBackground,
    onBackground = AppText,

    surface = AppSurface,
    onSurface = AppText,

    surfaceVariant = AppRaised,
    onSurfaceVariant = AppTextMuted,

    outline = AppLine,
    error = AppLive,

    secondaryContainer = AppRaised,
    onSecondaryContainer = AppText,


)

@Composable
fun EmptyActivityTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            content()
        }
    }
}
