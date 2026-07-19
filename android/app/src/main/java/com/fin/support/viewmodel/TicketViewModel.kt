package com.fin.support.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fin.support.data.model.CreateTicketRequest
import com.fin.support.data.model.Result
import com.fin.support.data.model.SupportTicket
import com.fin.support.data.model.TicketNote
import com.fin.support.data.model.UpdateTicketRequest
import com.fin.support.data.repository.TicketRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class TicketListState {
    data object Loading : TicketListState()
    data class Success(val tickets: List<SupportTicket>, val total: Int) : TicketListState()
    data class Error(val message: String) : TicketListState()
}

sealed class TicketDetailState {
    data object Loading : TicketDetailState()
    data class Success(
        val ticket: SupportTicket,
        val notes: List<TicketNote>
    ) : TicketDetailState()
    data class Error(val message: String) : TicketDetailState()
}

@HiltViewModel
class TicketViewModel @Inject constructor(
    private val repository: TicketRepository
) : ViewModel() {

    private val _listState = MutableStateFlow<TicketListState>(TicketListState.Loading)
    val listState: StateFlow<TicketListState> = _listState

    private val _detailState = MutableStateFlow<TicketDetailState>(TicketDetailState.Loading)
    val detailState: StateFlow<TicketDetailState> = _detailState

    private val _actionResult = MutableStateFlow<String?>(null)
    val actionResult: StateFlow<String?> = _actionResult

    fun loadTickets(status: String? = null, priority: String? = null) {
        viewModelScope.launch {
            _listState.value = TicketListState.Loading
            when (val result = repository.listTickets(status, priority)) {
                is Result.Success -> _listState.value = TicketListState.Success(
                    result.data.data, result.data.pagination.total
                )
                is Result.Error -> _listState.value = TicketListState.Error(result.message)
            }
        }
    }

    fun loadTicketDetail(id: String) {
        viewModelScope.launch {
            _detailState.value = TicketDetailState.Loading
            val ticketResult = repository.getTicket(id)
            val notesResult = repository.getNotes(id)
            if (ticketResult is Result.Success) {
                val notes = if (notesResult is Result.Success) notesResult.data else emptyList()
                _detailState.value = TicketDetailState.Success(ticketResult.data, notes)
            } else if (ticketResult is Result.Error) {
                _detailState.value = TicketDetailState.Error(ticketResult.message)
            }
        }
    }

    fun createTicket(request: CreateTicketRequest, onSuccess: (SupportTicket) -> Unit) {
        viewModelScope.launch {
            when (val result = repository.createTicket(request)) {
                is Result.Success -> {
                    loadTickets()
                    onSuccess(result.data)
                }
                is Result.Error -> _actionResult.value = "Error: ${result.message}"
            }
        }
    }

    fun updateTicket(id: String, request: UpdateTicketRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val result = repository.updateTicket(id, request)) {
                is Result.Success -> {
                    loadTicketDetail(id)
                    onSuccess()
                }
                is Result.Error -> _actionResult.value = "Error: ${result.message}"
            }
        }
    }

    fun advanceStatus(id: String, status: String, note: String? = null) {
        viewModelScope.launch {
            when (val result = repository.advanceStatus(id, status, note)) {
                is Result.Success -> loadTicketDetail(id)
                is Result.Error -> {
                    if (result.code == 403) {
                        _actionResult.value = "403 Forbidden: You don't have permission to perform this action."
                    } else {
                        _actionResult.value = "Error: ${result.message}"
                    }
                }
            }
        }
    }

    fun addNote(ticketId: String, content: String, isInternal: Boolean) {
        viewModelScope.launch {
            when (val result = repository.addNote(ticketId, content, isInternal)) {
                is Result.Success -> loadTicketDetail(ticketId)
                is Result.Error -> _actionResult.value = "Error: ${result.message}"
            }
        }
    }

    fun deleteTicket(id: String, hard: Boolean = false, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val result = repository.deleteTicket(id, hard)) {
                is Result.Success -> {
                    loadTickets()
                    onSuccess()
                }
                is Result.Error -> {
                    if (result.code == 403) {
                        _actionResult.value = "403 Forbidden: You don't have permission to delete tickets."
                    } else {
                        _actionResult.value = "Error: ${result.message}"
                    }
                }
            }
        }
    }

    fun clearActionResult() {
        _actionResult.value = null
    }
}
