package com.qubartech.campusly.feature.auth.presentation

import androidx.lifecycle.viewModelScope
import com.qubartech.campusly.feature.auth.domain.AuthRepository
import com.qubartech.campusly.core.model.SessionUser
import com.qubartech.campusly.core.model.UserRole
import com.qubartech.campusly.core.arch.MviViewModel
import com.qubartech.campusly.core.arch.UiState
import com.qubartech.campusly.core.arch.UiEvent
import com.qubartech.campusly.core.arch.UiEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = true,
    val isRegisterMode: Boolean = false,
    val email: String = "",
    val password: String = "",
    val selectedRole: UserRole = UserRole.STUDENT,
    val currentUser: SessionUser? = null,
    val errorMessage: String? = null
) : UiState

sealed interface AuthEvent : UiEvent {
    data class EmailChanged(val value: String) : AuthEvent
    data class PasswordChanged(val value: String) : AuthEvent
    data class RoleChanged(val value: UserRole) : AuthEvent
    data class ModeChanged(val registerMode: Boolean) : AuthEvent
    data object Submit : AuthEvent
    data object Logout : AuthEvent
}

sealed interface AuthEffect : UiEffect {
    data class ShowToast(val message: String) : AuthEffect
    data object NavigateToHome : AuthEffect
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : MviViewModel<AuthUiState, AuthEvent, AuthEffect>(AuthUiState()) {

    init {
        viewModelScope.launch {
            val session = authRepository.currentSession()
            setState {
                copy(
                    isLoading = false,
                    currentUser = session
                )
            }
        }
    }

    override fun handleEvent(event: AuthEvent) {
        when (event) {
            is AuthEvent.EmailChanged -> setState { copy(email = event.value, errorMessage = null) }
            is AuthEvent.PasswordChanged -> setState { copy(password = event.value, errorMessage = null) }
            is AuthEvent.RoleChanged -> setState { copy(selectedRole = event.value) }
            is AuthEvent.ModeChanged -> setState { copy(isRegisterMode = event.registerMode, errorMessage = null) }
            AuthEvent.Submit -> submit()
            AuthEvent.Logout -> logout()
        }
    }

    private fun submit() {
        val state = uiState.value
        if (state.email.isBlank() || state.password.isBlank()) {
            setState { copy(errorMessage = "Email and password are required.") }
            return
        }

        viewModelScope.launch {
            setState { copy(isLoading = true, errorMessage = null) }
            val result = if (state.isRegisterMode) {
                authRepository.register(
                    email = state.email.trim(),
                    password = state.password,
                    role = state.selectedRole
                )
            } else {
                authRepository.login(
                    email = state.email.trim(),
                    password = state.password
                )
            }

            result.onSuccess { user ->
                setState {
                    copy(
                        isLoading = false,
                        currentUser = user,
                        password = ""
                    )
                }
                setEffect { AuthEffect.NavigateToHome }
            }.onFailure { throwable ->
                val error = throwable.message ?: "Authentication failed."
                setState {
                    copy(
                        isLoading = false,
                        errorMessage = error
                    )
                }
                setEffect { AuthEffect.ShowToast(error) }
            }
        }
    }

    private fun logout() {
        authRepository.logout()
        setState {
            copy(
                currentUser = null,
                isLoading = false,
                password = "",
                errorMessage = null
            )
        }
    }
}
