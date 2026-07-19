package com.fin.support.data.model

import com.google.gson.annotations.SerializedName

data class SupportTicket(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val priority: String,
    val status: String,
    @SerializedName("customer_id") val customerId: String,
    @SerializedName("assigned_agent_id") val assignedAgentId: String?,
    @SerializedName("linked_transaction_id") val linkedTransactionId: String?,
    @SerializedName("attachment_url") val attachmentUrl: String?,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String
)

data class CreateTicketRequest(
    val title: String,
    val description: String,
    val category: String,
    val priority: String,
    @SerializedName("linked_transaction_id") val linkedTransactionId: String? = null,
    @SerializedName("attachment_url") val attachmentUrl: String? = null
)

data class UpdateTicketRequest(
    val title: String? = null,
    val description: String? = null,
    val priority: String? = null,
    @SerializedName("assigned_agent_id") val assignedAgentId: String? = null,
    @SerializedName("attachment_url") val attachmentUrl: String? = null
)

data class AdvanceTicketStatusRequest(
    val status: String,
    val note: String? = null
)

val TICKET_CATEGORIES = listOf(
    "account_access" to "Account Access",
    "transaction_dispute" to "Transaction Dispute",
    "fraud_report" to "Fraud Report",
    "product_inquiry" to "Product Inquiry",
    "other" to "Other"
)

val TICKET_PRIORITIES = listOf(
    "low" to "Low",
    "medium" to "Medium",
    "high" to "High",
    "critical" to "Critical"
)

val TICKET_STATUSES = listOf(
    "open", "assigned", "in_progress", "pending_review", "resolved", "closed", "cancelled"
)

fun String.toTicketCategoryLabel(): String =
    TICKET_CATEGORIES.find { it.first == this }?.second ?: this

fun String.toTicketPriorityLabel(): String =
    TICKET_PRIORITIES.find { it.first == this }?.second ?: this

fun String.toTicketStatusLabel(): String = when (this) {
    "open" -> "Open"
    "assigned" -> "Assigned"
    "in_progress" -> "In Progress"
    "pending_review" -> "Pending Review"
    "resolved" -> "Resolved"
    "closed" -> "Closed"
    "cancelled" -> "Cancelled"
    else -> this
}

fun SupportTicket.nextStatuses(role: String): List<String> = when (status) {
    "open" -> when (role) {
        "customer" -> listOf("cancelled")
        "agent" -> listOf("assigned")
        "manager", "admin" -> listOf("assigned", "cancelled")
        else -> emptyList()
    }
    "assigned" -> when (role) {
        "customer" -> listOf("cancelled")
        "agent" -> listOf("in_progress")
        "manager", "admin" -> listOf("in_progress", "cancelled")
        else -> emptyList()
    }
    "in_progress" -> when (role) {
        "customer" -> listOf("cancelled")
        "agent" -> listOf("pending_review")
        "manager", "admin" -> listOf("pending_review", "cancelled")
        else -> emptyList()
    }
    "pending_review" -> when (role) {
        "manager", "admin" -> listOf("resolved", "in_progress")
        else -> emptyList()
    }
    "resolved" -> when (role) {
        "customer" -> listOf("in_progress")
        "manager", "admin" -> listOf("closed")
        else -> emptyList()
    }
    else -> emptyList()
}
