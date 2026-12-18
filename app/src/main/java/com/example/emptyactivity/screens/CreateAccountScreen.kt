package com.example.emptyactivity.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emptyactivity.components.login.CreateAccountForm
import com.example.emptyactivity.navigation.LocalNavController
import com.example.emptyactivity.navigation.navigateAfterAuthentication
import com.example.emptyactivity.viewmodel.CreateAccountViewModel

@Composable
fun CreateAccountScreen(
    createAccountViewModel: CreateAccountViewModel = viewModel()
) {
    val navController = LocalNavController.current
    val context = LocalContext.current

    val uiState by createAccountViewModel.uiState.collectAsStateWithLifecycle()

    val goHome: () -> Unit = {
        navigateAfterAuthentication(
            context,
            navController
        )
    }

    BackHandler(
        enabled = uiState.isLoading || uiState.nameSaveFailed
    ) { }

    CreateAccountForm(
        name = uiState.name,
        email = uiState.email,
        password = uiState.password,
        confirmPassword = uiState.confirmPassword,
        errorMessage = uiState.errorMessage,
        isLoading = uiState.isLoading,
        nameSaveFailed = uiState.nameSaveFailed,
        onNameChange = createAccountViewModel::onNameChange,
        onEmailChange = createAccountViewModel::onEmailChange,
        onPasswordChange = createAccountViewModel::onPasswordChange,
        onConfirmPasswordChange = createAccountViewModel::onConfirmPasswordChange,
        onCreateAccount = {
            createAccountViewModel.createUser(goHome)
        },
        onRetrySaveName = {
            createAccountViewModel.retrySaveName(goHome)
        },
        onContinue = {
            createAccountViewModel.continueWithoutName(goHome)
        },
        onGoToLogin = {
            navController.popBackStack()
        }
    )
}