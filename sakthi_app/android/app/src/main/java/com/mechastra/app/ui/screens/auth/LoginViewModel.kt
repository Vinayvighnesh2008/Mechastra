package com.mechastra.app.ui.screens.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mechastra.app.data.model.LoginResponse
import com.mechastra.app.data.remote.ApiClient
import com.mechastra.app.data.repository.AuthRepository
import com.mechastra.app.util.Constants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val serverOnline: Boolean? = null,
    val resetMessage: String? = null,
    val loggedInUser: LoginResponse? = null
)

class LoginViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = AuthRepository()
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        checkServer()
    }

    fun checkServer() {
        viewModelScope.launch {
            val ok = authRepository.checkServerHealth()
            _uiState.value = _uiState.value.copy(serverOnline = ok)
        }
    }

    fun updateServerUrl(url: String) {
        ApiClient.updateBaseUrl(url)
        Constants.saveBaseUrl(getApplication(), Constants.BASE_URL)
        checkServer()
    }

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Enter both username/email and password.")
            return
        }
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            val result = authRepository.login(getApplication(), username, password)
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    loggedInUser = result.getOrThrow()
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = result.exceptionOrNull()?.message ?: "Sign in failed."
                )
            }
        }
    }

    fun forgotPassword(usernameOrEmail: String, newPassword: String) {
        viewModelScope.launch {
            val res = authRepository.forgotPassword(usernameOrEmail, newPassword)
            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    resetMessage = "Password reset successful. Please log in with your new password.",
                    error = null
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    error = res.exceptionOrNull()?.message ?: "Could not reset password."
                )
            }
        }
    }

    fun clearNotices() {
        _uiState.value = _uiState.value.copy(error = null, resetMessage = null)
    }
}

