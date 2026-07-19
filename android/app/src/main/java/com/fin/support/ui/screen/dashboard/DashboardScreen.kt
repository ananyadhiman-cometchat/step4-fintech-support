package com.fin.support.ui.screen.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.fin.support.data.model.SupportTicket
import com.fin.support.data.model.Transaction
import com.fin.support.ui.components.TicketStatusBadge
import com.fin.support.ui.components.TransactionStatusBadge
import com.fin.support.ui.navigation.navigateToTicketDetail
import com.fin.support.ui.navigation.navigateToTransactionDetail
import com.fin.support.viewmodel.AuthViewModel
import com.fin.support.viewmodel.TicketListState
import com.fin.support.viewmodel.TicketViewModel
import com.fin.support.viewmodel.TransactionListState
import com.fin.support.viewmodel.TransactionViewModel

@Composable
fun DashboardScreen(
    navController: NavController,
    ticketViewModel: TicketViewModel = hiltViewModel(),
    transactionViewModel: TransactionViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val currentUser by authViewModel.currentUser.collectAsState()
    val ticketState by ticketViewModel.listState.collectAsState()
    val transactionState by transactionViewModel.listState.collectAsState()

    LaunchedEffect(Unit) {
        ticketViewModel.loadTickets()
        transactionViewModel.loadTransactions()
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp)
        ) {
            // Header
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "Dashboard",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Welcome back, ${currentUser?.name ?: ""}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            Spacer(Modifier.height(20.dp))

            // Summary cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val openCount = if (ticketState is TicketListState.Success) {
                    (ticketState as TicketListState.Success).tickets
                        .count { it.status == "open" || it.status == "assigned" || it.status == "in_progress" }
                } else 0

                SummaryCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.ConfirmationNumber,
                    label = "Open Tickets",
                    value = openCount.toString(),
                    onClick = { navController.navigate("ticket_list") }
                )
                val txCount = if (transactionState is TransactionListState.Success)
                    (transactionState as TransactionListState.Success).transactions.size else 0
                SummaryCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Receipt,
                    label = "Transactions",
                    value = txCount.toString(),
                    onClick = { navController.navigate("transaction_list") }
                )
            }

            Spacer(Modifier.height(24.dp))

            // Recent transactions
            Text(
                text = "Recent Transactions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))

            when (val state = transactionState) {
                is TransactionListState.Loading -> Box(
                    Modifier.fillMaxWidth().height(80.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(Modifier.size(24.dp)) }
                is TransactionListState.Success -> {
                    val recent = state.transactions.take(3)
                    if (recent.isEmpty()) {
                        Text(
                            "No transactions yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    } else {
                        recent.forEach { txn ->
                            RecentTransactionRow(txn) {
                                navController.navigateToTransactionDetail(txn.id)
                            }
                        }
                    }
                }
                is TransactionListState.Error -> Text(
                    "Could not load transactions",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            // Recent tickets
            Text(
                text = "My Tickets",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))

            when (val state = ticketState) {
                is TicketListState.Loading -> Box(
                    Modifier.fillMaxWidth().height(80.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(Modifier.size(24.dp)) }
                is TicketListState.Success -> {
                    val recent = state.tickets.take(3)
                    if (recent.isEmpty()) {
                        Text(
                            "No tickets found",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    } else {
                        recent.forEach { ticket ->
                            RecentTicketRow(ticket) {
                                navController.navigateToTicketDetail(ticket.id)
                            }
                        }
                    }
                }
                is TicketListState.Error -> Text(
                    "Could not load tickets",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun RecentTransactionRow(txn: Transaction, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(txn.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                txn.referenceCode,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            val prefix = when (txn.type) {
                "credit", "refund" -> "+"
                "debit", "transfer" -> "-"
                else -> ""
            }
            Text(
                "$prefix${txn.currency} ${txn.amount}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (txn.type == "credit" || txn.type == "refund")
                    MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
            )
            TransactionStatusBadge(txn.status)
        }
    }
}

@Composable
private fun RecentTicketRow(ticket: SupportTicket, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                ticket.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Text(
                ticket.id,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
        TicketStatusBadge(ticket.status)
    }
}
