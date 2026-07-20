package com.fin.support

import android.app.Application
import android.util.Log
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.uikit.core.CometChatUIKit
import com.cometchat.uikit.core.UIKitSettings
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FinApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initCometChat()
    }

    private fun initCometChat() {
        if (BuildConfig.COMETCHAT_APP_ID.isBlank()) {
            Log.w("FinApplication", "CometChat credentials not configured — chat disabled")
            return
        }

        val settings = UIKitSettings.UIKitSettingsBuilder()
            .setAppId(BuildConfig.COMETCHAT_APP_ID)
            .setRegion(BuildConfig.COMETCHAT_REGION)
            .setAuthKey(BuildConfig.COMETCHAT_AUTH_KEY)
            .subscribePresenceForAllUsers()
            .setEnableCalling(true)
            .build()

        CometChatUIKit.init(this, settings, object : CometChat.CallbackListener<String>() {
            override fun onSuccess(result: String) {
                Log.d("FinApplication", "CometChat SDK initialized")
            }

            override fun onError(e: CometChatException) {
                Log.e("FinApplication", "CometChat SDK init failed: ${e.message}")
            }
        })
    }
}
