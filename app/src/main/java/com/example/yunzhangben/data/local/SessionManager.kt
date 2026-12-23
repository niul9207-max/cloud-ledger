package com.example.yunzhangben.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

private val Context.sessionDataStore by preferencesDataStore(name = "session")

data class Session(
    val token: String,
    val refreshToken: String,
    val userId: String,
    val expireAt: Long
) {
    fun isExpired(now: Long = System.currentTimeMillis()) = expireAt <= now
}

class SessionManager(private val context: Context) {

    private object Keys {
        val TOKEN: Preferences.Key<String> = stringPreferencesKey("token")
        val REFRESH: Preferences.Key<String> = stringPreferencesKey("refresh_token")
        val USER_ID: Preferences.Key<String> = stringPreferencesKey("user_id")
        val EXPIRE_AT: Preferences.Key<Long> = longPreferencesKey("expire_at")
    }

    val sessionFlow: Flow<Session?> = context.sessionDataStore.data.map { p ->
        val token = p[Keys.TOKEN] ?: return@map null
        Session(
            token = token,
            refreshToken = p[Keys.REFRESH] ?: "",
            userId = p[Keys.USER_ID] ?: "",
            expireAt = p[Keys.EXPIRE_AT] ?: 0L
        )
    }

    val isLoggedInFlow: Flow<Boolean> = sessionFlow.map { it != null && !it.isExpired() }

    suspend fun save(session: Session) {
        context.sessionDataStore.edit { p ->
            p[Keys.TOKEN] = session.token
            p[Keys.REFRESH] = session.refreshToken
            p[Keys.USER_ID] = session.userId
            p[Keys.EXPIRE_AT] = session.expireAt
        }
    }

    suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }

    suspend fun current(): Session? = sessionFlow.first()

    suspend fun currentToken(): String? = current()?.token

    fun currentTokenBlocking(): String? = runBlocking { currentToken() }

    fun currentBlocking(): Session? = runBlocking { current() }

    fun saveBlocking(session: Session) = runBlocking { save(session) }

    fun clearBlocking() = runBlocking { clear() }

    fun hasValidSessionBlocking(): Boolean = runBlocking {
        val s = current()
        s != null && !s.isExpired()
    }
}
