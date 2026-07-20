package com.fin.support.data.repository

import android.util.Log
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.uikit.core.CometChatUIKit
import com.fin.support.data.api.ApiService
import com.fin.support.data.local.TokenManager
import com.fin.support.data.model.LoginRequest
import com.fin.support.data.model.Result
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import com.cometchat.chat.models.User as CometChatUser

@Singleton
class AuthRepository @Inject constructor(
    private val api: ApiService,
    private val tokenManager: TokenManager
) {
    suspend fun login(email: String, password: String): Result<Unit> {
        return try {
            val response = api.login(LoginRequest(email, password))
            if (response.isSuccessful) {
                val body = response.body()!!
                tokenManager.saveAuth(
                    token = body.token,
                    userId = body.user.uid,
                    userName = body.user.name,
                    email = email,
                    role = body.user.role,
                    avatarUrl = body.user.avatarUrl,
                    cometchatToken = body.cometchatAuthToken
                )
                // Login to CometChat — failure must not block the app login
                val cometchatToken = body.cometchatAuthToken
                if (!cometchatToken.isNullOrBlank()) {
                    loginCometChat(cometchatToken)
                } else {
                    Log.w("AuthRepository", "CometChat auth token is empty — chat will be unavailable")
                }
                Result.Success(Unit)
            } else {
                Result.Error(response.errorBody()?.string() ?: "Login failed", response.code())
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun logout() {
        logoutCometChat()
        tokenManager.clearAuth()
    }

    fun getToken() = tokenManager.getToken()
    fun getUserId() = tokenManager.getUserId()
    fun getUserName() = tokenManager.getUserName()
    fun getUserEmail() = tokenManager.getUserEmail()
    fun getUserRole() = tokenManager.getUserRole()
    fun getUserAvatar() = tokenManager.getUserAvatar()
    fun getCometChatToken() = tokenManager.getCometChatToken()

    /**
     * Re-authenticate with CometChat using the stored auth token.
     * Called when the SDK session expires after app restart.
     */
    suspend fun ensureCometChatLogin() {
        if (CometChatUIKit.getLoggedInUser() != null) return
        val token = tokenManager.getCometChatToken().firstOrNull()
        if (!token.isNullOrBlank()) {
            loginCometChat(token)
        }
    }

    private suspend fun loginCometChat(authToken: String) = suspendCancellableCoroutine { cont ->
        CometChatUIKit.loginWithAuthToken(authToken, object : CometChat.CallbackListener<CometChatUser>() {
            override fun onSuccess(user: CometChatUser) {
                Log.d("AuthRepository", "CometChat login succeeded uid=${user.uid}")
                if (cont.isActive) cont.resume(Unit) {}
            }

            override fun onError(e: CometChatException) {
                Log.e("AuthRepository", "CometChat login failed: ${e.message}")
                if (cont.isActive) cont.resume(Unit) {} // don't fail the app login
            }
        })
    }

    private suspend fun logoutCometChat() = suspendCancellableCoroutine { cont ->
        CometChatUIKit.logout(object : CometChat.CallbackListener<String>() {
            override fun onSuccess(message: String) {
                if (cont.isActive) cont.resume(Unit) {}
            }

            override fun onError(e: CometChatException) {
                Log.w("AuthRepository", "CometChat logout error: ${e.message}")
                if (cont.isActive) cont.resume(Unit) {}
            }
        })
    }
}
