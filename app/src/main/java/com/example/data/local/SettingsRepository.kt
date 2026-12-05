package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.fieldSyncDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "fieldsync_settings",
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val SERVER_HOST = stringPreferencesKey("server_host")
        val SERVER_PORT = intPreferencesKey("server_port")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val USE_DEMO_MODE = booleanPreferencesKey("use_demo_mode")
        val COMPRESS_IMAGES = booleanPreferencesKey("compress_images")
        val COMPRESSION_QUALITY = intPreferencesKey("compression_quality")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val PARALLEL_UPLOADS = intPreferencesKey("parallel_uploads")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
    }

    val settingsFlow: Flow<AppSettings> = context.fieldSyncDataStore.data.map { prefs ->
        AppSettings(
            serverHost = prefs[Keys.SERVER_HOST] ?: "192.168.1.50",
            serverPort = prefs[Keys.SERVER_PORT] ?: 8080,
            accessToken = prefs[Keys.ACCESS_TOKEN] ?: "",
            useDemoMode = prefs[Keys.USE_DEMO_MODE] ?: true,
            compressImages = prefs[Keys.COMPRESS_IMAGES] ?: true,
            compressionQuality = prefs[Keys.COMPRESSION_QUALITY] ?: 85,
            wifiOnly = prefs[Keys.WIFI_ONLY] ?: false,
            parallelUploads = (prefs[Keys.PARALLEL_UPLOADS] ?: 2).coerceIn(1, 4),
            themePreference = prefs[Keys.THEME_PREFERENCE]
                ?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                ?: ThemePreference.LIGHT,
        )
    }

    suspend fun updateServerHost(host: String) {
        context.fieldSyncDataStore.edit { it[Keys.SERVER_HOST] = host.trim() }
    }

    suspend fun updateServerPort(port: Int) {
        context.fieldSyncDataStore.edit { it[Keys.SERVER_PORT] = port.coerceIn(1, 65535) }
    }

    suspend fun updateAccessToken(token: String) {
        context.fieldSyncDataStore.edit { it[Keys.ACCESS_TOKEN] = token }
    }

    suspend fun updateUseDemoMode(enabled: Boolean) {
        context.fieldSyncDataStore.edit { it[Keys.USE_DEMO_MODE] = enabled }
    }

    suspend fun updateCompressImages(enabled: Boolean) {
        context.fieldSyncDataStore.edit { it[Keys.COMPRESS_IMAGES] = enabled }
    }

    suspend fun updateCompressionQuality(quality: Int) {
        context.fieldSyncDataStore.edit { it[Keys.COMPRESSION_QUALITY] = quality.coerceIn(40, 100) }
    }

    suspend fun updateWifiOnly(enabled: Boolean) {
        context.fieldSyncDataStore.edit { it[Keys.WIFI_ONLY] = enabled }
    }

    suspend fun updateParallelUploads(count: Int) {
        context.fieldSyncDataStore.edit { it[Keys.PARALLEL_UPLOADS] = count.coerceIn(1, 4) }
    }

    suspend fun updateThemePreference(theme: ThemePreference) {
        context.fieldSyncDataStore.edit { it[Keys.THEME_PREFERENCE] = theme.name }
    }
}
