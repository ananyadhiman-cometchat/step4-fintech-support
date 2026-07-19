package com.fin.support.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fin.support.data.model.CreateTransactionRequest
import com.fin.support.data.model.Result
import com.fin.support.data.model.Transaction
import com.fin.support.data.model.UpdateTransactionRequest
import com.fin.support.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class TransactionListState {
    data object Loading : TransactionListState()
    data class Success(val transactions: List<Transaction>, val total: Int) : TransactionListState()
    data class Error(val message: String) : TransactionListState()
}

sealed class TransactionDetailState {
    data object Loading : TransactionDetailState()
    data class Success(val transaction: Transaction) : TransactionDetailState()
    data class Error(val message: String) : TransactionDetailState()
}

@HiltViewModel
class TransactionViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _listState = MutableStateFlow<TransactionListState>(TransactionListState.Loading)
    val listState: StateFlow<TransactionListState> = _listState

    private val _detailState = MutableStateFlow<TransactionDetailState>(TransactionDetailState.Loading)
    val detailState: StateFlow<TransactionDetailState> = _detailState

    private val _actionResult = MutableStateFlow<String?>(null)
    val actionResult: StateFlow<String?> = _actionResult

    fun loadTransactions(status: String? = null, type: String? = null) {
        viewModelScope.launch {
            _listState.value = TransactionListState.Loading
            when (val result = repository.listTransactions(status, type)) {
                is Result.Success -> _listState.value = TransactionListState.Success(
                    result.data.data, result.data.pagination.total
                )
                is Result.Error -> _listState.value = TransactionListState.Error(result.message)
            }
        }
    }

    fun loadTransactionDetail(id: String) {
        viewModelScope.launch {
            _detailState.value = TransactionDetailState.Loading
            when (val result = repository.getTransaction(id)) {
                is Result.Success -> _detailState.value = TransactionDetailState.Success(result.data)
                is Result.Error -> _detailState.value = TransactionDetailState.Error(result.message)
            }
        }
    }

    fun createTransaction(request: CreateTransactionRequest, onSuccess: (Transaction) -> Unit) {
        viewModelScope.launch {
            when (val result = repository.createTransaction(request)) {
                is Result.Success -> {
                    loadTransactions()
                    onSuccess(result.data)
                }
                is Result.Error -> _actionResult.value = "Error: ${result.message}"
            }
        }
    }

    fun advanceStatus(id: String, status: String) {
        viewModelScope.launch {
            when (val result = repository.advanceStatus(id, status)) {
                is Result.Success -> loadTransactionDetail(id)
                is Result.Error -> _actionResult.value = "Error: ${result.message}"
            }
        }
    }

    fun deleteTransaction(id: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val result = repository.deleteTransaction(id)) {
                is Result.Success -> {
                    loadTransactions()
                    onSuccess()
                }
                is Result.Error -> _actionResult.value = "Error: ${result.message}"
            }
        }
    }

    fun clearActionResult() {
        _actionResult.value = null
    }
}
