package com.fin.support.data.model

import com.google.gson.annotations.SerializedName

data class User(
    val uid: String,
    val name: String,
    val email: String,
    val role: String,
    @SerializedName("avatar_url") val avatarUrl: String?,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("created_at") val createdAt: String? = null
)

data class CreateUserRequest(
    val name: String,
    val email: String,
    val role: String,
    val password: String,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)

data class UpdateUserRequest(
    val name: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    val role: String? = null
)

val USER_ROLES = listOf(
    "customer" to "Customer",
    "agent" to "Agent",
    "manager" to "Manager",
    "admin" to "Admin",
    "guest" to "Guest"
)

fun String.toRoleLabel(): String =
    USER_ROLES.find { it.first == this }?.second ?: this
