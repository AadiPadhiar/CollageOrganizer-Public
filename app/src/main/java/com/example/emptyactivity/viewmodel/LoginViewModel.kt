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

/* Everything the login screen shows. */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val errorMessage: String = "",
    val isLoading: Boolean = false
)

/* Holds the login form. Survives rotation. */
class LoginViewModel(
    private val repository: AuthRepository = FirebaseAuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value) }
    }

    // Checks the database; calls onSuccess if the login is correct
    fun login(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.isLoading) return

        if (state.email.isBlank() || state.password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter your email and password.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = "") }

        viewModelScope.launch {
            val user = repository.login(state.email.trim(), state.password)
            if (user == null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Invalid email or password.") }
            } else {
                Session.currentUser = user
                _uiState.update { it.copy(isLoading = false, password = "", errorMessage = "") }
                onSuccess()
            }
        }
    }
}
