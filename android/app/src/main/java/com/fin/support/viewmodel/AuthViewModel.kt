package com.fin.support.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cometchat.uikit.core.CometChatUIKit
import com.fin.support.data.model.CurrentUser
import com.fin.support.data.model.Result
import com.fin.support.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    // True once CometChat has a logged-in user (either restored or freshly authenticated).
    private val _cometChatReady = MutableStateFlow(CometChatUIKit.getLoggedInUser() != null)
    val cometChatReady: StateFlow<Boolean> = _cometChatReady.asStateFlow()

    val currentUser: StateFlow<CurrentUser?> = combine(
        authRepository.getToken(),
        authRepository.getUserId(),
        authRepository.getUserName(),
        authRepository.getUserEmail(),
        authRepository.getUserRole()
    ) { token, uid, name, email, role ->
        if (token != null && uid != null && name != null && email != null && role != null) {
            CurrentUser(
                uid = uid,
                name = name,
                email = email,
                role = role,
                avatarUrl = null,
                token = token
            )
        } else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isLoggedIn: StateFlow<Boolean?> = combine(
        authRepository.getToken(),
        authRepository.getUserId()
    ) { token, uid ->
        if (token == null && uid == null) false
        else token != null && uid != null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            when (val result = authRepository.login(email.trim(), password)) {
                is Result.Success -> {
                    _cometChatReady.value = CometChatUIKit.getLoggedInUser() != null
                    _uiState.value = AuthUiState()
                    onSuccess()
                }
                is Result.Error -> {
                    _uiState.value = AuthUiState(errorMessage = result.message)
                }
            }
        }
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            _cometChatReady.value = false
            _uiState.value = AuthUiState()
            onComplete()
        }
    }

    /**
     * Re-login to CometChat using stored auth token if the SDK session expired.
     * Called lazily when the chat screen is first opened after an app restart.
     */
    fun ensureCometChatLogin() {
        if (_cometChatReady.value) return
        viewModelScope.launch {
            authRepository.ensureCometChatLogin()
            _cometChatReady.value = CometChatUIKit.getLoggedInUser() != null
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
