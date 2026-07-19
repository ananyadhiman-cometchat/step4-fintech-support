package com.fin.support.data.repository

import com.fin.support.data.api.ApiService
import com.fin.support.data.model.CreateUserRequest
import com.fin.support.data.model.PaginatedResponse
import com.fin.support.data.model.Result
import com.fin.support.data.model.UpdateUserRequest
import com.fin.support.data.model.User
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(private val api: ApiService) {

    private suspend fun <T> safeCall(call: suspend () -> Response<T>): Result<T> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                Result.Success(response.body()!!)
            } else {
                Result.Error(
                    response.errorBody()?.string() ?: "Request failed",
                    response.code()
                )
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun listUsers(): Result<PaginatedResponse<User>> =
        safeCall { api.listUsers() }

    suspend fun getUser(uid: String): Result<User> =
        safeCall { api.getUser(uid) }

    suspend fun createUser(request: CreateUserRequest): Result<User> =
        safeCall { api.createUser(request) }

    suspend fun updateUser(uid: String, request: UpdateUserRequest): Result<User> =
        safeCall { api.updateUser(uid, request) }

    suspend fun deleteUser(uid: String): Result<Unit> =
        safeCall { api.deleteUser(uid) }
}
