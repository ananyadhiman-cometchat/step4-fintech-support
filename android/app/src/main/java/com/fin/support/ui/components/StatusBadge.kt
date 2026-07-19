package com.fin.support.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class BadgeColors(val background: Color, val text: Color)

fun ticketStatusColors(status: String): BadgeColors = when (status) {
    "open" -> BadgeColors(Color(0xFFE3F2FD), Color(0xFF1565C0))
    "assigned" -> BadgeColors(Color(0xFFE8EAF6), Color(0xFF3949AB))
    "in_progress" -> BadgeColors(Color(0xFFFFF3E0), Color(0xFFE65100))
    "pending_review" -> BadgeColors(Color(0xFFFFF8E1), Color(0xFFF57F17))
    "resolved" -> BadgeColors(Color(0xFFE8F5E9), Color(0xFF2E7D32))
    "closed" -> BadgeColors(Color(0xFFEEEEEE), Color(0xFF616161))
    "cancelled" -> BadgeColors(Color(0xFFFFEBEE), Color(0xFFC62828))
    else -> BadgeColors(Color(0xFFEEEEEE), Color(0xFF616161))
}

fun priorityColors(priority: String): BadgeColors = when (priority) {
    "low" -> BadgeColors(Color(0xFFE8F5E9), Color(0xFF2E7D32))
    "medium" -> BadgeColors(Color(0xFFFFF3E0), Color(0xFFE65100))
    "high" -> BadgeColors(Color(0xFFFFEBEE), Color(0xFFC62828))
    "critical" -> BadgeColors(Color(0xFF880E4F).copy(alpha = 0.12f), Color(0xFF880E4F))
    else -> BadgeColors(Color(0xFFEEEEEE), Color(0xFF616161))
}

fun transactionStatusColors(status: String): BadgeColors = when (status) {
    "pending" -> BadgeColors(Color(0xFFFFF3E0), Color(0xFFE65100))
    "processing" -> BadgeColors(Color(0xFFE3F2FD), Color(0xFF1565C0))
    "completed" -> BadgeColors(Color(0xFFE8F5E9), Color(0xFF2E7D32))
    "refunded" -> BadgeColors(Color(0xFFE8EAF6), Color(0xFF3949AB))
    "failed" -> BadgeColors(Color(0xFFFFEBEE), Color(0xFFC62828))
    else -> BadgeColors(Color(0xFFEEEEEE), Color(0xFF616161))
}

fun transactionTypeColors(type: String): BadgeColors = when (type) {
    "credit" -> BadgeColors(Color(0xFFE8F5E9), Color(0xFF2E7D32))
    "debit" -> BadgeColors(Color(0xFFFFEBEE), Color(0xFFC62828))
    "refund" -> BadgeColors(Color(0xFFE8EAF6), Color(0xFF3949AB))
    "transfer" -> BadgeColors(Color(0xFFFFF3E0), Color(0xFFE65100))
    else -> BadgeColors(Color(0xFFEEEEEE), Color(0xFF616161))
}

@Composable
fun StatusBadge(
    text: String,
    colors: BadgeColors,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(colors.background)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        color = colors.text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
fun TicketStatusBadge(status: String) {
    StatusBadge(
        text = status.replace("_", " ").split(" ")
            .joinToString(" ") { it.replaceFirstChar(Char::uppercase) },
        colors = ticketStatusColors(status)
    )
}

@Composable
fun PriorityBadge(priority: String) {
    StatusBadge(
        text = priority.replaceFirstChar(Char::uppercase),
        colors = priorityColors(priority)
    )
}

@Composable
fun TransactionStatusBadge(status: String) {
    StatusBadge(
        text = status.replaceFirstChar(Char::uppercase),
        colors = transactionStatusColors(status)
    )
}

@Composable
fun TransactionTypeBadge(type: String) {
    StatusBadge(
        text = type.replaceFirstChar(Char::uppercase),
        colors = transactionTypeColors(type)
    )
}
