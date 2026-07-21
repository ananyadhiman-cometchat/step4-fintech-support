package com.fin.support.ui.screen.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.cometchat.chat.models.Conversation
import com.cometchat.chat.models.Group
import com.cometchat.chat.models.User
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cometchat.uikit.compose.presentation.users.ui.CometChatUsers
import com.cometchat.uikit.compose.presentation.conversations.ui.CometChatConversations
import com.fin.support.viewmodel.AuthViewModel

/**
 * Conversations list screen — maps to the "/conversations" route required by the E2E harness.
 * Renders CometChatConversations; tapping a conversation navigates to MessagesScreen.
 */
@Composable
fun ChatScreen(
    navController: NavController,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val isReady by viewModel.cometChatReady.collectAsState()
    val isChecked by viewModel.cometChatChecked.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.ensureCometChatLogin()
    }

    if (!isReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            // A connect attempt that has FINISHED without producing a session is not "loading" — it
            // is a failure, and a permanent spinner is what made this read as "chat doesn't open or
            // show anything". Say what happened instead.
            if (isChecked) {
                Text(
                    text = "Chat is unavailable — could not connect to the messaging service.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(32.dp)
                        .testTag("chat-unavailable")
                )
            } else {
                CircularProgressIndicator()
            }
        }
        return
    }

    // Chats = existing threads. Contacts = the directory you need to START one.
    // Without the Contacts pane a user with no prior conversation sees an empty list and has NO WAY
    // to open a chat — and therefore no way to place a call either, since calls are initiated from
    // inside a conversation. Chat only ever looked working because the harness seeded a thread.
    var showContacts by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        TabRow(selectedTabIndex = if (showContacts) 1 else 0) {
            Tab(
                selected = !showContacts,
                onClick = { showContacts = false },
                text = { Text("Chats") },
                modifier = Modifier.testTag("chat-tab-chats")
            )
            Tab(
                selected = showContacts,
                onClick = { showContacts = true },
                text = { Text("Contacts") },
                modifier = Modifier.testTag("chat-tab-contacts")
            )
        }
        Box(modifier = Modifier.fillMaxSize()) {
            if (showContacts) {
                CometChatUsers(
                    onItemClick = { user: User ->
                        navController.navigate("chat_thread?userId=${user.uid}")
                    }
                )
            } else {
                CometChatConversations(
                    onItemClick = { conversation: Conversation ->
                        when (val entity = conversation.conversationWith) {
                            is User -> navController.navigate("chat_thread?userId=${entity.uid}")
                            is Group -> navController.navigate("chat_thread?groupId=${entity.guid}")
                            else -> {}
                        }
                    }
                )
            }
        }
    }
}
