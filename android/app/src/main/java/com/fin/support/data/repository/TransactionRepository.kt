package com.fin.support.data.repository

import com.fin.support.data.api.ApiService
import com.fin.support.data.model.AdvanceTransactionStatusRequest
import com.fin.support.data.model.CreateTransactionRequest
import com.fin.support.data.model.PaginatedResponse
import com.fin.support.data.model.Result
import com.fin.support.data.model.Transaction
import com.fin.support.data.model.UpdateTransactionRequest
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(private val api: ApiService) {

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

    suspend fun listTransactions(
        status: String? = null,
        type: String? = null,
        page: Int = 1
    ): Result<PaginatedResponse<Transaction>> =
        safeCall { api.listTransactions(status, type, page) }

    suspend fun getTransaction(id: String): Result<Transaction> =
        safeCall { api.getTransaction(id) }

    suspend fun createTransaction(request: CreateTransactionRequest): Result<Transaction> =
        safeCall { api.createTransaction(request) }

    suspend fun updateTransaction(id: String, request: UpdateTransactionRequest): Result<Transaction> =
        safeCall { api.updateTransaction(id, request) }

    suspend fun deleteTransaction(id: String): Result<Unit> =
        safeCall { api.deleteTransaction(id) }

    suspend fun advanceStatus(id: String, status: String): Result<Transaction> =
        safeCall { api.advanceTransactionStatus(id, AdvanceTransactionStatusRequest(status)) }
}
