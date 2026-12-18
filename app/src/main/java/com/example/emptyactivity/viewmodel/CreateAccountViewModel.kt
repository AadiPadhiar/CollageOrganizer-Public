package com.example.emptyactivity.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emptyactivity.data.AuthRepository
import com.example.emptyactivity.data.FirebaseAuthRepository
import com.example.emptyactivity.data.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/* Everything the create account screen shows. */
data class CreateAccountUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val errorMessage: String = "",
    val isLoading: Boolean = false,
    // The account was made and signed in, but the name didn't save. The form then
    // offers to retry the name or continue, instead of making the account again.
    val nameSaveFailed: Boolean = false
)

/* Holds the create account form. Survives rotation. */
class CreateAccountViewModel(
    private val repository: AuthRepository = FirebaseAuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateAccountUiState())
    val uiState: StateFlow<CreateAccountUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value) }
    }

    // Makes the account; calls onSuccess once the new user is signed in
    fun createUser(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.isLoading || state.nameSaveFailed) return

        val error = validate(state)
        if (error != null) {
            _uiState.update { it.copy(errorMessage = error) }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = "") }

        viewModelScope.launch {
            repository.createUser(state.name.trim(), state.email.trim(), state.password)
                .onSuccess { account ->
                    // Signed in either way, so the rest of the app must know who it is
                    Session.currentUser = account.user
                    if (account.nameSaved) {
                        _uiState.value = CreateAccountUiState()
                        onSuccess()
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                nameSaveFailed = true,
                                errorMessage = "Your account was created, but your name couldn't be saved."
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.message ?: "Could not create the account. Please try again."
                        )
                    }
                }
        }
    }

    // After the name failed to save: tries saving it again; calls onSuccess if it works
    fun retrySaveName(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.isLoading || !state.nameSaveFailed) return

        _uiState.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            repository.updateName(state.name.trim())
                .onSuccess { user ->
                    Session.currentUser = user
                    _uiState.value = CreateAccountUiState()
                    onSuccess()
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.message ?: "Couldn't save your name. Please try again."
                        )
                    }
                }
        }
    }

    // After the name failed to save: goes on with the account as it is
    fun continueWithoutName(onSuccess: () -> Unit) {
        if (_uiState.value.isLoading) return
        _uiState.value = CreateAccountUiState()
        onSuccess()
    }

    // Returns a message for the first problem in the form, or null if it looks fine
    private fun validate(state: CreateAccountUiState): String? = when {
        state.name.isBlank() || state.email.isBlank() || state.password.isBlank() ->
            "Please fill in your name, email and password."
        state.password.length < 6 -> "Password must be at least 6 characters."
        state.password != state.confirmPassword -> "Passwords do not match."
        else -> null
    }
}
