package com.fin.support.ui.screen.transaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.fin.support.data.model.nextStatuses
import com.fin.support.data.model.toTransactionStatusLabel
import com.fin.support.ui.components.ErrorState
import com.fin.support.ui.components.FullScreenLoading
import com.fin.support.ui.components.TransactionStatusBadge
import com.fin.support.ui.components.TransactionTypeBadge
import com.fin.support.viewmodel.AuthViewModel
import com.fin.support.viewmodel.TransactionDetailState
import com.fin.support.viewmodel.TransactionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    navController: NavController,
    transactionId: String,
    viewModel: TransactionViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.detailState.collectAsState()
    val currentUser by authViewModel.currentUser.collectAsState()
    val actionResult by viewModel.actionResult.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showStatusMenu by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(transactionId) { viewModel.loadTransactionDetail(transactionId) }
    LaunchedEffect(actionResult) {
        actionResult?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionResult()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaction Detail") },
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
            is TransactionDetailState.Loading -> FullScreenLoading(Modifier.padding(innerPadding))
            is TransactionDetailState.Error -> ErrorState(
                message = "Couldn't load this transaction.",
                onRetry = { viewModel.loadTransactionDetail(transactionId) },
                modifier = Modifier.padding(innerPadding)
            )
            is TransactionDetailState.Success -> {
                val txn = s.transaction
                val role = currentUser?.role ?: "guest"
                val nextStats = txn.nextStatuses(role)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // Amount card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val prefix = when (txn.type) {
                                "credit", "refund" -> "+"
                                "debit", "transfer" -> "-"
                                else -> ""
                            }
                            Text(
                                "$prefix${txn.currency} ${txn.amount}",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TransactionStatusBadge(txn.status)
                                TransactionTypeBadge(txn.type)
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Details
                    Text("Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    DetailRow("ID", txn.id)
                    DetailRow("Description", txn.description)
                    DetailRow("Reference", txn.referenceCode)
                    DetailRow("Date", txn.createdAt.take(10))

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))

                    // Actions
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
                                        text = { Text(nextStatus.toTransactionStatusLabel()) },
                                        onClick = {
                                            viewModel.advanceStatus(txn.id, nextStatus)
                                            showStatusMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (role == "manager" || role == "admin") {
                        OutlinedButton(
                            onClick = { showArchiveDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) { Text("Archive Transaction") }
                    }
                }

                if (showArchiveDialog) {
                    AlertDialog(
                        onDismissRequest = { showArchiveDialog = false },
                        title = { Text("Archive Transaction") },
                        text = { Text("Archive this transaction record?") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.deleteTransaction(txn.id) { navController.popBackStack() }
                                    showArchiveDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) { Text("Archive") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showArchiveDialog = false }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
