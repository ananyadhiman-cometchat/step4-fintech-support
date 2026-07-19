package com.fin.support.ui.screen.ticket

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.fin.support.data.model.TicketNote
import com.fin.support.data.model.nextStatuses
import com.fin.support.data.model.toTicketCategoryLabel
import com.fin.support.data.model.toTicketPriorityLabel
import com.fin.support.data.model.toTicketStatusLabel
import com.fin.support.ui.components.ErrorState
import com.fin.support.ui.components.FullScreenLoading
import com.fin.support.ui.components.PriorityBadge
import com.fin.support.ui.components.TicketStatusBadge
import com.fin.support.ui.navigation.navigateToTransactionDetail
import com.fin.support.viewmodel.AuthViewModel
import com.fin.support.viewmodel.TicketDetailState
import com.fin.support.viewmodel.TicketViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketDetailScreen(
    navController: NavController,
    ticketId: String,
    viewModel: TicketViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.detailState.collectAsState()
    val currentUser by authViewModel.currentUser.collectAsState()
    val actionResult by viewModel.actionResult.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCancelDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showStatusMenu by remember { mutableStateOf(false) }
    var noteContent by rememberSaveable { mutableStateOf("") }
    var noteInternal by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(ticketId) { viewModel.loadTicketDetail(ticketId) }

    LaunchedEffect(actionResult) {
        actionResult?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionResult()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ticket Detail") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        when (val s = state) {
            is TicketDetailState.Loading -> FullScreenLoading(Modifier.padding(innerPadding))
            is TicketDetailState.Error -> ErrorState(
                message = "Couldn't load this ticket.",
                onRetry = { viewModel.loadTicketDetail(ticketId) },
                modifier = Modifier.padding(innerPadding)
            )
            is TicketDetailState.Success -> {
                val ticket = s.ticket
                val role = currentUser?.role ?: "guest"
                val nextStats = ticket.nextStatuses(role)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // Header
                    Text(ticket.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TicketStatusBadge(ticket.status)
                        PriorityBadge(ticket.priority)
                    }
                    Text(
                        ticket.id,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))

                    // Meta info
                    LabelValue("Category", ticket.category.toTicketCategoryLabel())
                    LabelValue("Priority", ticket.priority.toTicketPriorityLabel())
                    if (ticket.assignedAgentId != null)
                        LabelValue("Assigned Agent", ticket.assignedAgentId)
                    LabelValue("Created", ticket.createdAt.take(10))

                    Spacer(Modifier.height(16.dp))

                    // Description
                    Text("Description", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Spacer(Modifier.height(4.dp))
                    Text(ticket.description, style = MaterialTheme.typography.bodyMedium)

                    // Attachment
                    if (!ticket.attachmentUrl.isNullOrBlank()) {
                        Spacer(Modifier.height(16.dp))
                        Text("Attachment", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Spacer(Modifier.height(4.dp))
                        AsyncImage(
                            model = ticket.attachmentUrl,
                            contentDescription = "Attachment",
                            modifier = Modifier.fillMaxWidth().height(200.dp)
                        )
                    }

                    // Linked transaction
                    if (!ticket.linkedTransactionId.isNullOrBlank()) {
                        Spacer(Modifier.height(16.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { navController.navigateToTransactionDetail(ticket.linkedTransactionId) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Linked Transaction", style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                    Text(ticket.linkedTransactionId, style = MaterialTheme.typography.bodyMedium)
                                }
                                Icon(Icons.Default.ChevronRight, null,
                                    Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))

                    // Actions row
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Advance status
                        if (nextStats.isNotEmpty()) {
                            ExposedDropdownMenuBox(
                                expanded = showStatusMenu,
                                onExpandedChange = { showStatusMenu = it }
                            ) {
                                OutlinedButton(
                                    onClick = { showStatusMenu = true },
                                    modifier = Modifier.menuAnchor()
                                ) {
                                    Text("Advance Status")
                                    ExposedDropdownMenuDefaults.TrailingIcon(showStatusMenu)
                                }
                                ExposedDropdownMenu(
                                    expanded = showStatusMenu,
                                    onDismissRequest = { showStatusMenu = false }
                                ) {
                                    nextStats.forEach { nextStatus ->
                                        DropdownMenuItem(
                                            text = { Text(nextStatus.toTicketStatusLabel()) },
                                            onClick = {
                                                viewModel.advanceStatus(ticket.id, nextStatus)
                                                showStatusMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Cancel button (if allowed)
                        if ((role == "customer" && (ticket.status == "open" || ticket.status == "assigned"))
                            || role == "manager" || role == "admin") {
                            if (ticket.status != "cancelled" && ticket.status != "closed") {
                                OutlinedButton(
                                    onClick = { showCancelDialog = true },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) { Text("Cancel") }
                            }
                        }

                        // Delete (admin can hard-delete)
                        if (role == "admin") {
                            IconButton(onClick = { showDeleteDialog = true }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))

                    // Notes
                    Text("Notes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))

                    if (s.notes.isEmpty()) {
                        Text("No notes yet", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    } else {
                        s.notes.forEach { note -> NoteItem(note = note) }
                    }

                    // Add note (agents and above)
                    if (role != "customer" && role != "guest") {
                        Spacer(Modifier.height(16.dp))
                        Text("Add Note", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = noteContent,
                            onValueChange = { noteContent = it },
                            label = { Text("Note content") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Checkbox(
                                    checked = noteInternal,
                                    onCheckedChange = { noteInternal = it }
                                )
                                Text("Internal note", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = {
                                    if (noteContent.isNotBlank()) {
                                        viewModel.addNote(ticket.id, noteContent, noteInternal)
                                        noteContent = ""
                                    }
                                },
                                enabled = noteContent.isNotBlank()
                            ) { Text("Add") }
                        }
                    }
                }

                // Cancel dialog
                if (showCancelDialog) {
                    AlertDialog(
                        onDismissRequest = { showCancelDialog = false },
                        title = { Text("Cancel Ticket") },
                        text = { Text("Are you sure you want to cancel this ticket?") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.advanceStatus(ticket.id, "cancelled")
                                    showCancelDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) { Text("Cancel Ticket") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showCancelDialog = false }) { Text("Keep") }
                        }
                    )
                }

                // Delete dialog
                if (showDeleteDialog) {
                    AlertDialog(
                        onDismissRequest = { showDeleteDialog = false },
                        title = { Text("Delete Ticket") },
                        text = { Text("Permanently delete this ticket? This cannot be undone.") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.deleteTicket(ticket.id, hard = true) {
                                        navController.popBackStack()
                                    }
                                    showDeleteDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) { Text("Delete") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LabelValue(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            "$label: ",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun NoteItem(note: TicketNote) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (note.isInternal)
                MaterialTheme.colorScheme.surfaceVariant
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    note.authorName ?: "Agent",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (note.isInternal) {
                        Icon(Icons.Default.Lock, contentDescription = "Internal",
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text("Internal", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                    Text(note.createdAt.take(10), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(note.content, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
