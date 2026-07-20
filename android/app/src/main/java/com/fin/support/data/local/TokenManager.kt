package com.fin.support.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth")

@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val KEY_TOKEN = stringPreferencesKey("token")
        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_USER_NAME = stringPreferencesKey("user_name")
        private val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        private val KEY_USER_ROLE = stringPreferencesKey("user_role")
        private val KEY_USER_AVATAR = stringPreferencesKey("user_avatar")
        private val KEY_COMETCHAT_TOKEN = stringPreferencesKey("cometchat_auth_token")
    }

    fun getToken(): Flow<String?> = context.dataStore.data.map { it[KEY_TOKEN] }

    fun getUserId(): Flow<String?> = context.dataStore.data.map { it[KEY_USER_ID] }

    fun getUserName(): Flow<String?> = context.dataStore.data.map { it[KEY_USER_NAME] }

    fun getUserEmail(): Flow<String?> = context.dataStore.data.map { it[KEY_USER_EMAIL] }

    fun getUserRole(): Flow<String?> = context.dataStore.data.map { it[KEY_USER_ROLE] }

    fun getUserAvatar(): Flow<String?> = context.dataStore.data.map { it[KEY_USER_AVATAR] }

    fun getCometChatToken(): Flow<String?> = context.dataStore.data.map { it[KEY_COMETCHAT_TOKEN] }

    suspend fun saveAuth(
        token: String,
        userId: String,
        userName: String,
        email: String,
        role: String,
        avatarUrl: String?,
        cometchatToken: String? = null
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_USER_ID] = userId
            prefs[KEY_USER_NAME] = userName
            prefs[KEY_USER_EMAIL] = email
            prefs[KEY_USER_ROLE] = role
            if (avatarUrl != null) prefs[KEY_USER_AVATAR] = avatarUrl
            if (!cometchatToken.isNullOrBlank()) prefs[KEY_COMETCHAT_TOKEN] = cometchatToken
        }
    }

    suspend fun clearAuth() {
        context.dataStore.edit { it.clear() }
    }
}
