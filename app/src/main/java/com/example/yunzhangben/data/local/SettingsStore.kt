package com.example.yunzhangben.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {

    private val lastSyncKey = longPreferencesKey("last_sync_at")
    private val serverUrlKey = stringPreferencesKey("server_url")

    val lastSyncAt: Flow<Long> = context.settingsDataStore.data.map { it[lastSyncKey] ?: 0L }

    val serverUrl: Flow<String> = context.settingsDataStore.data.map {
        it[serverUrlKey] ?: DEFAULT_SERVER_URL
    }

    suspend fun setLastSync(timestamp: Long) {
        context.settingsDataStore.edit { it[lastSyncKey] = timestamp }
    }

    suspend fun setServerUrl(raw: String) {
        context.settingsDataStore.edit { it[serverUrlKey] = normalizeServerUrl(raw) }
    }

    fun serverUrlBlocking(): String = runBlocking { serverUrl.first() }

    companion object {
        /** 模拟器访问宿主机回环地址；真机改成电脑局域网 IP，云服务器改成域名 */
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:3000/"

        fun normalizeServerUrl(raw: String): String {
            var url = raw.trim()
            if (url.isEmpty()) return DEFAULT_SERVER_URL
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                url = "http://" + url
            }
            if (!url.endsWith("/")) url = url + "/"
            return url
        }
    }
}
