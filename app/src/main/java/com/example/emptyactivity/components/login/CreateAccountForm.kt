package com.example.emptyactivity.components.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

/* Stateless: just shows the create account form. */
@Composable
fun CreateAccountForm(
    name: String,
    email: String,
    password: String,
    confirmPassword: String,
    errorMessage: String,
    isLoading: Boolean,
    nameSaveFailed: Boolean,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onCreateAccount: () -> Unit,
    onRetrySaveName: () -> Unit,
    onContinue: () -> Unit,
    onGoToLogin: () -> Unit
) {
    // The form is locked while the account is being made, and once it exists
    val fieldsEnabled = !isLoading && !nameSaveFailed

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Create account")

        TextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Name") },
            singleLine = true,
            enabled = fieldsEnabled,
            modifier = Modifier.fillMaxWidth()
        )
        TextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text("Email") },
            singleLine = true,
            enabled = fieldsEnabled,
            modifier = Modifier.fillMaxWidth()
        )
        TextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("Password") },
            singleLine = true,
            enabled = fieldsEnabled,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        TextField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = { Text("Confirm password") },
            singleLine = true,
            enabled = fieldsEnabled,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        if (errorMessage.isNotEmpty()) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error)
        }

        if (nameSaveFailed) {
            Button(
                onClick = onRetrySaveName,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isLoading) "Saving name..." else "Try saving my name again")
            }

            TextButton(onClick = onContinue, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) {
                Text("Continue without a name")
            }
        } else {
            Button(
                onClick = onCreateAccount,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isLoading) "Creating account..." else "Create account")
            }

            // Disabled while creating: leaving would cancel the request after Firebase may already
            // have made the account, so the app wouldn't know it's signed in
            TextButton(onClick = onGoToLogin, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) {
                Text("Already have an account? Sign in")
            }
        }
    }
}
