package com.fin.support.data.api

import com.fin.support.data.model.AdvanceTicketStatusRequest
import com.fin.support.data.model.AdvanceTransactionStatusRequest
import com.fin.support.data.model.AuthResponse
import com.fin.support.data.model.CreateNoteRequest
import com.fin.support.data.model.CreateTicketRequest
import com.fin.support.data.model.CreateTransactionRequest
import com.fin.support.data.model.CreateUserRequest
import com.fin.support.data.model.LoginRequest
import com.fin.support.data.model.PaginatedResponse
import com.fin.support.data.model.SupportTicket
import com.fin.support.data.model.TicketNote
import com.fin.support.data.model.Transaction
import com.fin.support.data.model.UpdateTicketRequest
import com.fin.support.data.model.UpdateTransactionRequest
import com.fin.support.data.model.UpdateUserRequest
import com.fin.support.data.model.User
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    // Auth
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    // Tickets
    @POST("api/tickets")
    suspend fun createTicket(@Body request: CreateTicketRequest): Response<SupportTicket>

    @GET("api/tickets")
    suspend fun listTickets(
        @Query("status") status: String? = null,
        @Query("priority") priority: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<PaginatedResponse<SupportTicket>>

    @GET("api/tickets/{id}")
    suspend fun getTicket(@Path("id") id: String): Response<SupportTicket>

    @PATCH("api/tickets/{id}")
    suspend fun updateTicket(
        @Path("id") id: String,
        @Body request: UpdateTicketRequest
    ): Response<SupportTicket>

    @DELETE("api/tickets/{id}")
    suspend fun deleteTicket(
        @Path("id") id: String,
        @Query("hard") hard: Boolean = false
    ): Response<Unit>

    @PATCH("api/tickets/{id}/status")
    suspend fun advanceTicketStatus(
        @Path("id") id: String,
        @Body request: AdvanceTicketStatusRequest
    ): Response<SupportTicket>

    @POST("api/tickets/{id}/notes")
    suspend fun addNote(
        @Path("id") id: String,
        @Body request: CreateNoteRequest
    ): Response<TicketNote>

    @GET("api/tickets/{id}/notes")
    suspend fun getNotes(@Path("id") id: String): Response<List<TicketNote>>

    // Transactions
    @POST("api/transactions")
    suspend fun createTransaction(@Body request: CreateTransactionRequest): Response<Transaction>

    @GET("api/transactions")
    suspend fun listTransactions(
        @Query("status") status: String? = null,
        @Query("type") type: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<PaginatedResponse<Transaction>>

    @GET("api/transactions/{id}")
    suspend fun getTransaction(@Path("id") id: String): Response<Transaction>

    @PATCH("api/transactions/{id}")
    suspend fun updateTransaction(
        @Path("id") id: String,
        @Body request: UpdateTransactionRequest
    ): Response<Transaction>

    @DELETE("api/transactions/{id}")
    suspend fun deleteTransaction(@Path("id") id: String): Response<Unit>

    @PATCH("api/transactions/{id}/status")
    suspend fun advanceTransactionStatus(
        @Path("id") id: String,
        @Body request: AdvanceTransactionStatusRequest
    ): Response<Transaction>

    // Users (admin)
    @GET("api/users")
    suspend fun listUsers(): Response<PaginatedResponse<User>>

    @GET("api/users/{uid}")
    suspend fun getUser(@Path("uid") uid: String): Response<User>

    @PATCH("api/users/{uid}")
    suspend fun updateUser(
        @Path("uid") uid: String,
        @Body request: UpdateUserRequest
    ): Response<User>

    @DELETE("api/users/{uid}")
    suspend fun deleteUser(@Path("uid") uid: String): Response<Unit>

    @POST("api/users")
    suspend fun createUser(@Body request: CreateUserRequest): Response<User>

    // Health
    @GET("api/health")
    suspend fun health(): Response<Map<String, String>>
}
