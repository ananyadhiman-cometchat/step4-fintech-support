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
            CircularProgressIndicator()
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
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
