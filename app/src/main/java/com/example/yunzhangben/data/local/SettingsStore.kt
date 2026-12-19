package com.example.yunzhangben.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {

    private val lastSyncKey = longPreferencesKey("last_sync_at")

    val lastSyncAt: Flow<Long> = context.settingsDataStore.data.map { it[lastSyncKey] ?: 0L }

    suspend fun setLastSync(timestamp: Long) {
        context.settingsDataStore.edit { it[lastSyncKey] = timestamp }
    }
}
