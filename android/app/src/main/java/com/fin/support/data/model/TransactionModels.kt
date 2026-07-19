package com.fin.support.data.model

import com.google.gson.annotations.SerializedName

data class Transaction(
    val id: String,
    @SerializedName("customer_id") val customerId: String,
    val amount: String,
    val currency: String,
    val type: String,
    val status: String,
    val description: String,
    @SerializedName("reference_code") val referenceCode: String,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String
)

data class CreateTransactionRequest(
    @SerializedName("customer_id") val customerId: String,
    val amount: String,
    val currency: String,
    val type: String,
    val description: String,
    @SerializedName("reference_code") val referenceCode: String,
    @SerializedName("image_url") val imageUrl: String? = null
)

data class UpdateTransactionRequest(
    val amount: String? = null,
    val currency: String? = null,
    val type: String? = null,
    val description: String? = null,
    @SerializedName("reference_code") val referenceCode: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null
)

data class AdvanceTransactionStatusRequest(
    val status: String
)

val TRANSACTION_TYPES = listOf(
    "debit" to "Debit",
    "credit" to "Credit",
    "refund" to "Refund",
    "transfer" to "Transfer"
)

val TRANSACTION_STATUSES = listOf(
    "pending", "processing", "completed", "refunded", "failed"
)

fun String.toTransactionTypeLabel(): String =
    TRANSACTION_TYPES.find { it.first == this }?.second ?: this

fun String.toTransactionStatusLabel(): String = when (this) {
    "pending" -> "Pending"
    "processing" -> "Processing"
    "completed" -> "Completed"
    "refunded" -> "Refunded"
    "failed" -> "Failed"
    else -> this
}

fun Transaction.nextStatuses(role: String): List<String> = when (status) {
    "pending" -> when (role) {
        "manager", "admin" -> listOf("processing", "failed")
        else -> emptyList()
    }
    "processing" -> when (role) {
        "manager", "admin" -> listOf("completed", "failed")
        else -> emptyList()
    }
    "completed" -> when (role) {
        "manager", "admin" -> listOf("refunded")
        else -> emptyList()
    }
    else -> emptyList()
}
