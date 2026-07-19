package com.fin.support.ui.screen.ticket

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.fin.support.data.model.SupportTicket
import com.fin.support.ui.components.EmptyState
import com.fin.support.ui.components.ErrorState
import com.fin.support.ui.components.PriorityBadge
import com.fin.support.ui.components.SkeletonTicketCard
import com.fin.support.ui.components.TicketStatusBadge
import com.fin.support.ui.navigation.navigateToTicketDetail
import com.fin.support.viewmodel.AuthViewModel
import com.fin.support.viewmodel.TicketListState
import com.fin.support.viewmodel.TicketViewModel

private val STATUS_FILTERS = listOf(
    null to "All",
    "open" to "Open",
    "assigned" to "Assigned",
    "in_progress" to "In Progress",
    "pending_review" to "Pending Review",
    "resolved" to "Resolved",
    "closed" to "Closed",
    "cancelled" to "Cancelled"
)

private val PRIORITY_FILTERS = listOf(
    null to "All",
    "low" to "Low",
    "medium" to "Medium",
    "high" to "High",
    "critical" to "Critical"
)

@Composable
fun TicketListScreen(
    navController: NavController,
    viewModel: TicketViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.listState.collectAsState()
    val currentUser by authViewModel.currentUser.collectAsState()

    var selectedStatus by remember { mutableStateOf<String?>(null) }
    var selectedPriority by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedStatus, selectedPriority) {
        viewModel.loadTickets(status = selectedStatus, priority = selectedPriority)
    }

    Scaffold(
        floatingActionButton = {
            if (currentUser?.canCreateTicket == true) {
                FloatingActionButton(onClick = { navController.navigate("ticket_create") }) {
                    Icon(Icons.Default.Add, contentDescription = "New Ticket")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Header
            Text(
                text = "Tickets",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            // Status filter
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(STATUS_FILTERS) { (value, label) ->
                    FilterChip(
                        selected = selectedStatus == value,
                        onClick = { selectedStatus = if (selectedStatus == value) null else value },
                        label = { Text(label) }
                    )
                }
            }

            // Priority filter
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PRIORITY_FILTERS) { (value, label) ->
                    FilterChip(
                        selected = selectedPriority == value,
                        onClick = { selectedPriority = if (selectedPriority == value) null else value },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            when (val s = state) {
                is TicketListState.Loading -> {
                    LazyColumn {
                        items(3) { SkeletonTicketCard() }
                    }
                }
                is TicketListState.Error -> ErrorState(
                    message = "Couldn't load tickets.",
                    onRetry = { viewModel.loadTickets(selectedStatus, selectedPriority) }
                )
                is TicketListState.Success -> {
                    if (s.tickets.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.ConfirmationNumber,
                            title = "No tickets yet — tap + to submit one",
                            ctaText = if (currentUser?.canCreateTicket == true) "Submit a Ticket" else null,
                            onCta = if (currentUser?.canCreateTicket == true) {
                                { navController.navigate("ticket_create") }
                            } else null
                        )
                    } else {
                        LazyColumn {
                            items(s.tickets, key = { it.id }) { ticket ->
                                TicketCard(ticket = ticket) {
                                    navController.navigateToTicketDetail(ticket.id)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TicketCard(ticket: SupportTicket, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = ticket.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 2
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = ticket.id,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TicketStatusBadge(ticket.status)
                PriorityBadge(ticket.priority)
            }
        }
    }
}
