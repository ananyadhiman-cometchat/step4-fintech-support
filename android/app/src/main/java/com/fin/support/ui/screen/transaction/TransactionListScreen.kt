package com.fin.support.ui.screen.transaction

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import coil.compose.AsyncImage
import com.fin.support.data.model.Transaction
import com.fin.support.data.model.toTransactionTypeLabel
import com.fin.support.ui.components.EmptyState
import com.fin.support.ui.components.ErrorState
import com.fin.support.ui.components.SkeletonTransactionRow
import com.fin.support.ui.components.TransactionStatusBadge
import com.fin.support.ui.components.TransactionTypeBadge
import com.fin.support.ui.navigation.navigateToTransactionDetail
import com.fin.support.viewmodel.AuthViewModel
import com.fin.support.viewmodel.TransactionListState
import com.fin.support.viewmodel.TransactionViewModel

private val STATUS_FILTERS = listOf(
    null to "All",
    "pending" to "Pending",
    "processing" to "Processing",
    "completed" to "Completed",
    "refunded" to "Refunded",
    "failed" to "Failed"
)

private val TYPE_FILTERS = listOf(
    null to "All",
    "debit" to "Debit",
    "credit" to "Credit",
    "refund" to "Refund",
    "transfer" to "Transfer"
)

@Composable
fun TransactionListScreen(
    navController: NavController,
    viewModel: TransactionViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.listState.collectAsState()
    val currentUser by authViewModel.currentUser.collectAsState()

    var selectedStatus by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedStatus, selectedType) {
        viewModel.loadTransactions(status = selectedStatus, type = selectedType)
    }

    Scaffold(
        floatingActionButton = {
            if (currentUser?.canCreateTransaction == true) {
                FloatingActionButton(onClick = { navController.navigate("transaction_create") }) {
                    Icon(Icons.Default.Add, contentDescription = "New Transaction")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Text(
                text = "Transactions",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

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

            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TYPE_FILTERS) { (value, label) ->
                    FilterChip(
                        selected = selectedType == value,
                        onClick = { selectedType = if (selectedType == value) null else value },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            when (val s = state) {
                is TransactionListState.Loading -> {
                    LazyColumn {
                        items(3) { SkeletonTransactionRow() }
                    }
                }
                is TransactionListState.Error -> ErrorState(
                    message = "Couldn't load transactions.",
                    onRetry = { viewModel.loadTransactions(selectedStatus, selectedType) }
                )
                is TransactionListState.Success -> {
                    if (s.transactions.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.Receipt,
                            title = "No transactions found",
                            ctaText = "Contact Support",
                            onCta = { navController.navigate("ticket_create") }
                        )
                    } else {
                        LazyColumn {
                            items(s.transactions, key = { it.id }) { txn ->
                                TransactionRow(txn) {
                                    navController.navigateToTransactionDetail(txn.id)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionRow(txn: Transaction, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = txn.imageUrl,
            contentDescription = null,
            modifier = Modifier.size(44.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(txn.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TransactionStatusBadge(txn.status)
                TransactionTypeBadge(txn.type)
            }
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
        }
    }
}
