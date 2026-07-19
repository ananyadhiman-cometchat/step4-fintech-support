package com.fin.support.data.repository

import com.fin.support.data.api.ApiService
import com.fin.support.data.model.AdvanceTicketStatusRequest
import com.fin.support.data.model.CreateNoteRequest
import com.fin.support.data.model.CreateTicketRequest
import com.fin.support.data.model.PaginatedResponse
import com.fin.support.data.model.Result
import com.fin.support.data.model.SupportTicket
import com.fin.support.data.model.TicketNote
import com.fin.support.data.model.UpdateTicketRequest
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TicketRepository @Inject constructor(private val api: ApiService) {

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

    suspend fun listTickets(
        status: String? = null,
        priority: String? = null,
        page: Int = 1
    ): Result<PaginatedResponse<SupportTicket>> =
        safeCall { api.listTickets(status, priority, page) }

    suspend fun getTicket(id: String): Result<SupportTicket> =
        safeCall { api.getTicket(id) }

    suspend fun createTicket(request: CreateTicketRequest): Result<SupportTicket> =
        safeCall { api.createTicket(request) }

    suspend fun updateTicket(id: String, request: UpdateTicketRequest): Result<SupportTicket> =
        safeCall { api.updateTicket(id, request) }

    suspend fun deleteTicket(id: String, hard: Boolean = false): Result<Unit> =
        safeCall { api.deleteTicket(id, hard) }

    suspend fun advanceStatus(id: String, status: String, note: String? = null): Result<SupportTicket> =
        safeCall { api.advanceTicketStatus(id, AdvanceTicketStatusRequest(status, note)) }

    suspend fun addNote(id: String, content: String, isInternal: Boolean): Result<TicketNote> =
        safeCall { api.addNote(id, CreateNoteRequest(content, isInternal)) }

    suspend fun getNotes(id: String): Result<List<TicketNote>> =
        safeCall { api.getNotes(id) }
}
