package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "maemi_settings")

data class MaemiSettings(
    val highAudioQuality: Boolean = true,
    val autoScanLocal: Boolean = true,
    val lastQuery: String = ""
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val HIGH_AUDIO_QUALITY = booleanPreferencesKey("high_audio_quality")
        val AUTO_SCAN_LOCAL = booleanPreferencesKey("auto_scan_local")
        val LAST_QUERY = stringPreferencesKey("last_query")
    }

    val settingsFlow: Flow<MaemiSettings> = context.dataStore.data.map { prefs ->
        MaemiSettings(
            highAudioQuality = prefs[Keys.HIGH_AUDIO_QUALITY] ?: true,
            autoScanLocal = prefs[Keys.AUTO_SCAN_LOCAL] ?: true,
            lastQuery = prefs[Keys.LAST_QUERY] ?: ""
        )
    }

    suspend fun setHighAudioQuality(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIGH_AUDIO_QUALITY] = enabled }
    }

    suspend fun setAutoScanLocal(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SCAN_LOCAL] = enabled }
    }

    suspend fun setLastQuery(query: String) {
        context.dataStore.edit { it[Keys.LAST_QUERY] = query }
    }
}
