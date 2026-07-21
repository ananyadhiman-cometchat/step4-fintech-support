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
        // CometChat logout is BEST-EFFORT and must never be able to strand the local session.
        //
        // CometChatUIKit.logout() throws SYNCHRONOUSLY — "Please call the CometChat.init() method
        // ... before calling any other methods" — when the SDK was never initialised, e.g. the app
        // was relaunched and the async init in FinApplication.onCreate() has not finished (or
        // failed). That throw escapes the callback-based wrapper below, so it was NOT caught by the
        // onError path: it killed the process outright and clearAuth() was never reached. The
        // user-visible result was Sign Out dumping you to the launcher and the NEXT launch still
        // being signed in as the previous user — i.e. sign-out did not sign you out.
        //
        // Clearing local auth is the part that actually has to happen, so it runs unconditionally.
        runCatching { logoutCometChat() }
            .onFailure { Log.w("AuthRepository", "CometChat logout skipped: ${it.message}") }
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
        // These SDK entry points THROW ("Please call the CometChat.init() method ...") rather than
        // returning null whenever init has not completed: the app was built without CometChat
        // credentials, init failed, or the Chat tab was opened before the async init in
        // FinApplication.onCreate() finished. Uncaught, that takes the whole PROCESS down — opening
        // Chat threw the user out to the launcher. Chat being unavailable must degrade to an empty
        // chat screen, never to a crash.
        val logged = runCatching { CometChatUIKit.getLoggedInUser() }.getOrNull()
        if (logged != null) return
        val token = tokenManager.getCometChatToken().firstOrNull()
        if (!token.isNullOrBlank()) {
            runCatching { loginCometChat(token) }
                .onFailure { Log.w("AuthRepository", "CometChat login unavailable: ${it.message}") }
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
