package com.fin.support.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fin.support.ui.screen.auth.LoginScreen
import com.fin.support.ui.screen.chat.ChatScreen
import com.fin.support.ui.screen.chat.MessagesScreen
import com.fin.support.ui.screen.dashboard.DashboardScreen
import com.fin.support.ui.screen.profile.ProfileScreen
import com.fin.support.ui.screen.ticket.TicketCreateScreen
import com.fin.support.ui.screen.ticket.TicketDetailScreen
import com.fin.support.ui.screen.ticket.TicketListScreen
import com.fin.support.ui.screen.transaction.TransactionCreateScreen
import com.fin.support.ui.screen.transaction.TransactionDetailScreen
import com.fin.support.ui.screen.transaction.TransactionListScreen
import com.fin.support.ui.screen.user.UserListScreen
import com.fin.support.viewmodel.AuthViewModel

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem("home", "Home", Icons.Default.Home),
    BottomNavItem("ticket_list", "Tickets", Icons.Default.ConfirmationNumber),
    BottomNavItem("transaction_list", "Transactions", Icons.Default.Receipt),
    BottomNavItem("conversations", "Chat", Icons.Default.Chat),
    BottomNavItem("profile", "Profile", Icons.Default.Person)
)

private val bottomNavRoutes = bottomNavItems.map { it.route }.toSet()

@Composable
fun AppNavigation() {
    val authViewModel: AuthViewModel = hiltViewModel()
    val isLoggedIn by authViewModel.isLoggedIn.collectAsState()

    // Wait for auth state to resolve (null = loading)
    if (isLoggedIn == null) return

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in bottomNavRoutes

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (isLoggedIn == true) "home" else "login",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("login") {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate("home") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }
            composable("home") {
                DashboardScreen(navController = navController)
            }
            composable("ticket_list") {
                TicketListScreen(navController = navController)
            }
            composable("ticket_create") {
                TicketCreateScreen(navController = navController)
            }
            composable("ticket_detail/{ticketId}") { back ->
                val ticketId = back.arguments?.getString("ticketId") ?: return@composable
                TicketDetailScreen(navController = navController, ticketId = ticketId)
            }
            composable("transaction_list") {
                TransactionListScreen(navController = navController)
            }
            composable("transaction_create") {
                TransactionCreateScreen(navController = navController)
            }
            composable("transaction_detail/{transactionId}") { back ->
                val id = back.arguments?.getString("transactionId") ?: return@composable
                TransactionDetailScreen(navController = navController, transactionId = id)
            }
            // Chat tab — E2E harness expects route "conversations" → CometChatConversations
            composable("conversations") {
                ChatScreen(navController = navController)
            }
            // 1:1 / group message thread — navigated to from conversations list
            composable(
                route = "chat_thread?userId={userId}&groupId={groupId}",
                arguments = listOf(
                    navArgument("userId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("groupId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { back ->
                val userId = back.arguments?.getString("userId")
                val groupId = back.arguments?.getString("groupId")
                MessagesScreen(
                    userId = userId,
                    groupId = groupId,
                    onBackPress = { navController.popBackStack() }
                )
            }
            composable("profile") {
                ProfileScreen(
                    navController = navController,
                    onLogout = {
                        // popUpTo(0) pops destination id 0 — which is not a real destination, so it
                        // unwinds the WHOLE stack including the graph host and finishes the
                        // activity instead of landing on "login". Pop to the graph's start
                        // destination inclusively: that clears every app screen but leaves the
                        // NavHost intact for the login destination to render into.
                        navController.navigate("login") {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable("user_list") {
                UserListScreen(navController = navController)
            }
        }
    }
}

fun NavController.navigateToTicketDetail(ticketId: String) =
    navigate("ticket_detail/$ticketId")

fun NavController.navigateToTransactionDetail(transactionId: String) =
    navigate("transaction_detail/$transactionId")
