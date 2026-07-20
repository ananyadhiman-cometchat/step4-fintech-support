package com.fin.support

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.cometchat.chat.core.Call
import com.cometchat.chat.core.CometChat
import com.cometchat.uikit.compose.presentation.incomingcall.ui.CometChatIncomingCall
import com.cometchat.uikit.compose.theme.CometChatTheme
import com.fin.support.ui.navigation.AppNavigation
import com.fin.support.ui.theme.FinSupportTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FinSupportTheme {
                CometChatTheme {
                    // CometChatIncomingCall must sit OUTSIDE the NavHost so it survives
                    // screen transitions. Box lets it overlay the entire app surface.
                    // CometChatIncomingCall REQUIRES the Call to render — it is the first,
                    // non-defaulted parameter. (The cometchat-android-v6-calls skill documents it as
                    // `CometChatIncomingCall(modifier)` / `CometChatIncomingCall()`, which does not
                    // compile: "No value passed for parameter 'call'". Verified against
                    // chatuikit-compose-android 6.0.3.) So the app owns the incoming-call state and
                    // mounts the overlay only while a call is actually ringing.
                    var incomingCall by remember { mutableStateOf<Call?>(null) }
                    DisposableEffect(Unit) {
                        val listenerId = "fin-main-incoming-call"
                        CometChat.addCallListener(listenerId, object : CometChat.CallListener() {
                            override fun onIncomingCallReceived(call: Call) { incomingCall = call }
                            override fun onIncomingCallCancelled(call: Call) { incomingCall = null }
                            override fun onOutgoingCallAccepted(call: Call) {}
                            override fun onOutgoingCallRejected(call: Call) {}
                        })
                        onDispose { CometChat.removeCallListener(listenerId) }
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .semantics { testTagsAsResourceId = true }
                        ) {
                            AppNavigation()
                        }
                        incomingCall?.let { call ->
                            CometChatIncomingCall(call = call, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}
