package com.fin.support.data.repository

import com.fin.support.data.api.ApiService
import com.fin.support.data.local.TokenManager
import com.fin.support.data.model.LoginRequest
import com.fin.support.data.model.Result
import javax.inject.Inject
import javax.inject.Singleton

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
                    avatarUrl = body.user.avatarUrl
                )
                Result.Success(Unit)
            } else {
                Result.Error(response.errorBody()?.string() ?: "Login failed", response.code())
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun logout() {
        tokenManager.clearAuth()
    }

    fun getToken() = tokenManager.getToken()
    fun getUserId() = tokenManager.getUserId()
    fun getUserName() = tokenManager.getUserName()
    fun getUserEmail() = tokenManager.getUserEmail()
    fun getUserRole() = tokenManager.getUserRole()
    fun getUserAvatar() = tokenManager.getUserAvatar()
}
