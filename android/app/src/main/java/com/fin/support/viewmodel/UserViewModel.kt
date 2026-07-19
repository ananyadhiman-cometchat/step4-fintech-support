package com.fin.support.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fin.support.data.model.CreateUserRequest
import com.fin.support.data.model.Result
import com.fin.support.data.model.UpdateUserRequest
import com.fin.support.data.model.User
import com.fin.support.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class UserListState {
    data object Loading : UserListState()
    data class Success(val users: List<User>) : UserListState()
    data class Error(val message: String) : UserListState()
}

@HiltViewModel
class UserViewModel @Inject constructor(
    private val repository: UserRepository
) : ViewModel() {

    private val _listState = MutableStateFlow<UserListState>(UserListState.Loading)
    val listState: StateFlow<UserListState> = _listState

    private val _actionResult = MutableStateFlow<String?>(null)
    val actionResult: StateFlow<String?> = _actionResult

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    fun loadUsers() {
        viewModelScope.launch {
            _listState.value = UserListState.Loading
            when (val result = repository.listUsers()) {
                is Result.Success -> _listState.value = UserListState.Success(result.data.data)
                is Result.Error -> _listState.value = UserListState.Error(result.message)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun createUser(request: CreateUserRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val result = repository.createUser(request)) {
                is Result.Success -> {
                    loadUsers()
                    onSuccess()
                }
                is Result.Error -> _actionResult.value = "Error: ${result.message}"
            }
        }
    }

    fun updateUser(uid: String, request: UpdateUserRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val result = repository.updateUser(uid, request)) {
                is Result.Success -> {
                    loadUsers()
                    onSuccess()
                }
                is Result.Error -> _actionResult.value = "Error: ${result.message}"
            }
        }
    }

    fun disableUser(uid: String) {
        viewModelScope.launch {
            when (val result = repository.deleteUser(uid)) {
                is Result.Success -> loadUsers()
                is Result.Error -> _actionResult.value = "Error: ${result.message}"
            }
        }
    }

    fun clearActionResult() {
        _actionResult.value = null
    }
}
