package com.fin.support.data.model

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    val email: String,
    val password: String
)

data class AuthResponse(
    val token: String,
    @SerializedName("cometchat_auth_token") val cometchatAuthToken: String?,
    val user: UserSummary
)

data class UserSummary(
    val uid: String,
    val name: String,
    val role: String,
    @SerializedName("avatar_url") val avatarUrl: String?
)

data class CurrentUser(
    val uid: String,
    val name: String,
    val email: String,
    val role: String,
    val avatarUrl: String?,
    val token: String
) {
    val isAdmin get() = role == "admin"
    val isManager get() = role == "manager"
    val isAgent get() = role == "agent"
    val isCustomer get() = role == "customer"
    val isGuest get() = role == "guest"
    val canCreateTicket get() = isCustomer || isManager || isAdmin
    val canCreateTransaction get() = isManager || isAdmin
    val canManageUsers get() = isAdmin
    val canViewAllTickets get() = isManager || isAdmin
    val canViewAllTransactions get() = isAgent || isManager || isAdmin
}
