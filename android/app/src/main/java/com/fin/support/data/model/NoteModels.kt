package com.fin.support.data.model

import com.google.gson.annotations.SerializedName

data class TicketNote(
    val id: String,
    @SerializedName("ticket_id") val ticketId: String,
    val content: String,
    @SerializedName("is_internal") val isInternal: Boolean,
    @SerializedName("author_id") val authorId: String?,
    @SerializedName("author_name") val authorName: String?,
    @SerializedName("created_at") val createdAt: String
)

data class CreateNoteRequest(
    val content: String,
    @SerializedName("is_internal") val isInternal: Boolean = false
)
