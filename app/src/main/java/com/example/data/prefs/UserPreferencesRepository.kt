package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.db.StorageDestinationType
import com.example.ui.strings.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cinedrive_prefs")

enum class SearchEngine(val label: String, val searchUrlPrefix: String) {
    GOOGLE("Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    BING("Bing", "https://www.bing.com/search?q=")
}

enum class UserAgentMode(val userAgentString: String) {
    TV_DESKTOP(
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
    ),
    ANDROID_TV(
        "Mozilla/5.0 (Linux; Android 14; Google TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
    ),
    MOBILE(
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
    )
}

data class UserPreferences(
    val activeStorageType: StorageDestinationType = StorageDestinationType.INTERNAL,
    val activeStorageUri: String = "",
    val activeStorageLabel: String = "Internal Downloads",
    val fallbackToInternalIfUsbMissing: Boolean = true,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val userAgentMode: UserAgentMode = UserAgentMode.TV_DESKTOP,
    val adBlockEnabled: Boolean = true,
    val javascriptEnabled: Boolean = true,
    val defaultCursorMode: Boolean = true,
    val cursorSpeed: Float = 1.2f,
    val maxConcurrentDownloads: Int = 2,
    val appLanguage: AppLanguage = AppLanguage.BN
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_STORAGE_TYPE = stringPreferencesKey("active_storage_type")
        val ACTIVE_STORAGE_URI = stringPreferencesKey("active_storage_uri")
        val ACTIVE_STORAGE_LABEL = stringPreferencesKey("active_storage_label")
        val FALLBACK_TO_INTERNAL = booleanPreferencesKey("fallback_to_internal")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val USER_AGENT_MODE = stringPreferencesKey("user_agent_mode")
        val AD_BLOCK_ENABLED = booleanPreferencesKey("ad_block_enabled")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val DEFAULT_CURSOR_MODE = booleanPreferencesKey("default_cursor_mode")
        val CURSOR_SPEED = floatPreferencesKey("cursor_speed")
        val MAX_CONCURRENT_DOWNLOADS = intPreferencesKey("max_concurrent_downloads")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            activeStorageType = prefs[Keys.ACTIVE_STORAGE_TYPE]?.let {
                runCatching { StorageDestinationType.valueOf(it) }.getOrNull()
            } ?: StorageDestinationType.INTERNAL,
            activeStorageUri = prefs[Keys.ACTIVE_STORAGE_URI] ?: "",
            activeStorageLabel = prefs[Keys.ACTIVE_STORAGE_LABEL] ?: "Internal Downloads",
            fallbackToInternalIfUsbMissing = prefs[Keys.FALLBACK_TO_INTERNAL] ?: true,
            searchEngine = prefs[Keys.SEARCH_ENGINE]?.let {
                runCatching { SearchEngine.valueOf(it) }.getOrNull()
            } ?: SearchEngine.GOOGLE,
            userAgentMode = prefs[Keys.USER_AGENT_MODE]?.let {
                runCatching { UserAgentMode.valueOf(it) }.getOrNull()
            } ?: UserAgentMode.TV_DESKTOP,
            adBlockEnabled = prefs[Keys.AD_BLOCK_ENABLED] ?: true,
            javascriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            defaultCursorMode = prefs[Keys.DEFAULT_CURSOR_MODE] ?: true,
            cursorSpeed = prefs[Keys.CURSOR_SPEED] ?: 1.2f,
            maxConcurrentDownloads = prefs[Keys.MAX_CONCURRENT_DOWNLOADS] ?: 2,
            appLanguage = prefs[Keys.APP_LANGUAGE]?.let { code ->
                AppLanguage.entries.find { it.name == code || it.code == code }
            } ?: AppLanguage.BN
        )
    }

    suspend fun setActiveStorage(
        type: StorageDestinationType,
        uriOrPath: String,
        label: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_STORAGE_TYPE] = type.name
            prefs[Keys.ACTIVE_STORAGE_URI] = uriOrPath
            prefs[Keys.ACTIVE_STORAGE_LABEL] = label
        }
    }

    suspend fun setFallbackToInternal(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FALLBACK_TO_INTERNAL] = enabled }
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.dataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setUserAgentMode(mode: UserAgentMode) {
        context.dataStore.edit { it[Keys.USER_AGENT_MODE] = mode.name }
    }

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AD_BLOCK_ENABLED] = enabled }
    }

    suspend fun setJavascriptEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    }

    suspend fun setDefaultCursorMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_CURSOR_MODE] = enabled }
    }

    suspend fun setCursorSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.CURSOR_SPEED] = speed.coerceIn(0.6f, 2.2f) }
    }

    suspend fun setMaxConcurrentDownloads(count: Int) {
        context.dataStore.edit { it[Keys.MAX_CONCURRENT_DOWNLOADS] = count.coerceIn(1, 3) }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }
}
