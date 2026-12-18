package com.example.emptyactivity.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.emptyactivity.components.common.BottomBar
import com.example.emptyactivity.data.FirebaseAuthRepository
import com.example.emptyactivity.data.Session
import com.example.emptyactivity.screens.*
import com.example.emptyactivity.screens.EventCreator
import com.example.emptyactivity.viewmodel.LoginViewModel
import com.example.emptyactivity.viewmodel.MyEventsViewModel
import com.example.emptyactivity.viewmodel.FilmViewModel

val LocalNavController = compositionLocalOf<NavHostController> { error("No NavController found!") }

@Composable
fun Router() {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    // Show the bottom bar everywhere except the login and create account screens
    val showBottomBar = currentRoute != null
        && currentRoute != Routes.Login.route
        && currentRoute != Routes.CreateAccount.route

    val authRepository = remember { FirebaseAuthRepository() }

    // Skip Login if Firebase still remembers the user from last time
    val startRoute = remember {
        val user = authRepository.currentUser()
        Session.currentUser = user
        if (user != null) Routes.Home.route else Routes.Login.route
    }

    CompositionLocalProvider(LocalNavController provides navController) {
        val myEventsViewModel: MyEventsViewModel = viewModel();
        val loginViewModel: LoginViewModel = viewModel();
        Scaffold(
            bottomBar = { if (showBottomBar) BottomBar(currentRoute) }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startRoute,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Routes.Login.route) { LoginScreen(loginViewModel) }
                composable(Routes.CreateAccount.route) { CreateAccountScreen() }
                composable(Routes.Home.route) {
                    LaunchedEffect(Session.currentUser?.id) {
                        myEventsViewModel.loadEvents()
                    }

                    HomeScreen(myEventsViewModel)
                }
                composable(Routes.Join.route) { JoinScreen(myEventsViewModel) }
                composable(Routes.Profile.route) {
                    ProfileScreen(onSignOut = {
                        authRepository.logout()
                        Session.currentUser = null
                        myEventsViewModel.clear()
                        // Back to Login with nothing left on the back stack
                        navController.navigate(Routes.Login.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    })
                }
                composable(Routes.Tutorial.route) {
                    TutorialScreen()
                }
                composable(Routes.Create.route) {
                    var creationError by remember {
                        mutableStateOf<String?>(null)
                    }

                    EventCreator(
                        onEventCreated = { event ->
                            creationError = null

                            myEventsViewModel.addEvent(
                                event = event,
                                onCreated = { eventId ->
                                    navController.navigate(
                                        Routes.Film.createRoute(eventId)
                                    ) {
                                        popUpTo(Routes.Create.route) {
                                            inclusive = true
                                        }
                                    }
                                },
                                onError = { message ->
                                    creationError = message
                                }
                            )
                        },
                        creationError = creationError
                    )
                }
                composable(Routes.Invite.route) { InviteScreen() }
                composable(
                    route = Routes.Film.route,
                    arguments = listOf(
                        navArgument("eventId") {
                            type = NavType.StringType
                        }
                    )
                ) { backStackEntry ->

                    val eventId = backStackEntry.arguments
                        ?.getString("eventId") ?: return@composable

                    val filmViewModel: FilmViewModel = viewModel()

                    FilmScreen(
                        eventId = eventId,
                        filmViewModel = filmViewModel
                    )
                }
                composable(
                    route = Routes.Camera.route,
                    arguments = listOf(
                        navArgument("eventId") {
                            type = NavType.StringType
                        }
                    )
                ) { backStackEntry ->
                    val eventId = backStackEntry.arguments
                        ?.getString("eventId") ?: return@composable

                    CameraScreen(eventId = eventId)
                }
                composable(Routes.Developing.route) { DevelopingScreen() }
                composable(Routes.Photo.route) { PhotoScreen() }
            }
        }
    }
}
