package com.example.emptyactivity.components.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.emptyactivity.navigation.LocalNavController
import com.example.emptyactivity.navigation.Routes

data class NavBarItemSpec(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val items = listOf(
    NavBarItemSpec(
        Routes.Home.route,
        "Films",
        Icons.Filled.Home
    ),
    NavBarItemSpec(
        Routes.Join.route,
        "Join",
        Icons.Filled.AddCircle
    ),
    NavBarItemSpec(
        Routes.Tutorial.route,
        "Tutorial",
        Icons.Filled.Info
    ),
    NavBarItemSpec(
        Routes.Profile.route,
        "Profile",
        Icons.Filled.Person
    )
)

@Composable
fun BottomBar(currentRoute: String?) {
    val navController = LocalNavController.current

    NavigationBar {
        items.forEach { item ->
            val selected = currentRoute == item.route

            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        navController.navigate(item.route) {
                            popUpTo(Routes.Home.route)
                            launchSingleTop = true
                        }
                    }
                },
                icon = {
                    Icon(
                        item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(item.label)
                }
            )
        }
    }
}