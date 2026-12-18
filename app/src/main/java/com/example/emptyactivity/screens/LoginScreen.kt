package com.example.emptyactivity.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emptyactivity.components.login.LoginForm
import com.example.emptyactivity.navigation.LocalNavController
import com.example.emptyactivity.navigation.navigateAfterAuthentication
import com.example.emptyactivity.viewmodel.LoginViewModel

@Composable
fun LoginScreen(loginViewModel: LoginViewModel = viewModel()) {

    val navController = LocalNavController.current
    val context = LocalContext.current

    val uiState by loginViewModel.uiState.collectAsStateWithLifecycle()

    LoginForm(
        email = uiState.email,
        password = uiState.password,
        errorMessage = uiState.errorMessage,
        onEmailChange = loginViewModel::onEmailChange,
        onPasswordChange = loginViewModel::onPasswordChange,
        onLogin = {
            loginViewModel.login {
                navigateAfterAuthentication(
                    context,
                    navController
                )
            }
        },
        onCreateAccount = {
            navController.navigate(
                com.example.emptyactivity.navigation.Routes.CreateAccount.route
            )
        }
    )
}
