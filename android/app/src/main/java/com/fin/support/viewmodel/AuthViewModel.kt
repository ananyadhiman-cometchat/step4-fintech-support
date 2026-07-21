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
    //
    // MUST NOT call the SDK here. This is a property initializer, so it runs the instant Hilt
    // constructs the ViewModel — which races FinApplication's CometChatUIKit.init(), an ASYNC
    // callback-based call. Losing that race threw
    //   RuntimeException: Please call the CometChat.init() method ... before calling any other
    //   methods related to CometChat
    // from CometChatUIKit.getLoggedInUser(), killing the process on launch: the app never appeared
    // and the demo screenshot caught whatever was on the emulator instead. Start false; the real
    // value is established by ensureCometChatLogin() and by the login/logout paths below.
    private val _cometChatReady = MutableStateFlow(false)
    val cometChatReady: StateFlow<Boolean> = _cometChatReady.asStateFlow()

    // Set once a connect attempt has FINISHED, whatever the outcome. Without it, "not ready" is
    // indistinguishable from "still connecting", so the chat screen spins forever when chat is
    // genuinely unavailable (e.g. the APK was built with blank CometChat credentials) — which is
    // the "chat doesn't open or show anything" symptom. A finished-but-not-ready state has to say so.
    private val _cometChatChecked = MutableStateFlow(false)
    val cometChatChecked: StateFlow<Boolean> = _cometChatChecked.asStateFlow()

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
                    _cometChatReady.value = runCatching { CometChatUIKit.getLoggedInUser() != null }.getOrDefault(false)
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
            _cometChatReady.value = runCatching { CometChatUIKit.getLoggedInUser() != null }.getOrDefault(false)
            _cometChatChecked.value = true
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
