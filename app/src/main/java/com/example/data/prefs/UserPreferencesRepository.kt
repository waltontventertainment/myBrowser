package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.db.StorageDestinationType
import com.example.ui.strings.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cinedrive_prefs")

enum class SearchEngine(
    val label: String,
    val badge: String,
    val domain: String,
    val searchUrlPrefix: String
) {
    GOOGLE("Google", "G", "google.com", "https://www.google.com/search?q="),
    BING("Bing", "B", "bing.com", "https://www.bing.com/search?q="),
    DUCKDUCKGO("DuckDuckGo", "D", "duckduckgo.com", "https://duckduckgo.com/?q="),
    BRAVE("Brave", "Br", "search.brave.com", "https://search.brave.com/search?q="),
    YAHOO("Yahoo", "Y", "search.yahoo.com", "https://search.yahoo.com/search?p="),
    YANDEX("Yandex", "Ya", "yandex.com", "https://yandex.com/search/?text="),
    STARTPAGE("Startpage", "Sp", "startpage.com", "https://www.startpage.com/do/search?query="),
    ECOSIA("Ecosia", "Ec", "ecosia.org", "https://www.ecosia.org/search?q="),
    QWANT("Qwant", "Qw", "qwant.com", "https://www.qwant.com/?q="),
    YOUTUBE("YouTube", "YT", "youtube.com", "https://www.youtube.com/results?search_query="),
    WIKIPEDIA("Wikipedia", "W", "wikipedia.org", "https://en.wikipedia.org/wiki/Special:Search?search=")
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

enum class AdBlockStrictness {
    OFF,
    STANDARD,
    AGGRESSIVE
}

enum class RemoteNavMode {
    CURSOR,
    FAST_SCROLL,
    DPAD_FOCUS
}

data class UserPreferences(
    val activeStorageType: StorageDestinationType = StorageDestinationType.INTERNAL,
    val activeStorageUri: String = "",
    val activeStorageLabel: String = "Internal Downloads",
    val fallbackToInternalIfUsbMissing: Boolean = true,
    val autoSortUsbSubfolders: Boolean = false,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val userAgentMode: UserAgentMode = UserAgentMode.TV_DESKTOP,
    val homepageUrl: String = "https://www.google.com",
    val defaultPageZoom: Int = 100,
    val forceDarkWeb: Boolean = false,
    val httpsOnlyMode: Boolean = false,
    val cookiesEnabled: Boolean = true,
    val thirdPartyCookiesEnabled: Boolean = true,
    val doNotTrackEnabled: Boolean = true,
    val safeBrowsingEnabled: Boolean = true,
    val adBlockEnabled: Boolean = true,
    val adBlockStrictness: AdBlockStrictness = AdBlockStrictness.STANDARD,
    val cosmeticFilteringEnabled: Boolean = true,
    val blockPopupsEnabled: Boolean = true,
    val whitelistedDomains: Set<String> = emptySet(),
    val javascriptEnabled: Boolean = true,
    val defaultCursorMode: Boolean = true,
    val remoteNavMode: RemoteNavMode = RemoteNavMode.CURSOR,
    val channelKeysScrollEnabled: Boolean = true,
    val mediaKeysSwitchTabsEnabled: Boolean = true,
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
        val AUTO_SORT_SUBFOLDERS = booleanPreferencesKey("auto_sort_subfolders")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val USER_AGENT_MODE = stringPreferencesKey("user_agent_mode")
        val HOMEPAGE_URL = stringPreferencesKey("homepage_url")
        val DEFAULT_PAGE_ZOOM = intPreferencesKey("default_page_zoom")
        val FORCE_DARK_WEB = booleanPreferencesKey("force_dark_web")
        val HTTPS_ONLY_MODE = booleanPreferencesKey("https_only_mode")
        val COOKIES_ENABLED = booleanPreferencesKey("cookies_enabled")
        val THIRD_PARTY_COOKIES = booleanPreferencesKey("third_party_cookies")
        val DO_NOT_TRACK = booleanPreferencesKey("do_not_track")
        val SAFE_BROWSING = booleanPreferencesKey("safe_browsing")
        val AD_BLOCK_ENABLED = booleanPreferencesKey("ad_block_enabled")
        val AD_BLOCK_STRICTNESS = stringPreferencesKey("ad_block_strictness")
        val COSMETIC_FILTERING = booleanPreferencesKey("cosmetic_filtering")
        val BLOCK_POPUPS = booleanPreferencesKey("block_popups")
        val WHITELISTED_DOMAINS = stringSetPreferencesKey("whitelisted_domains")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val DEFAULT_CURSOR_MODE = booleanPreferencesKey("default_cursor_mode")
        val REMOTE_NAV_MODE = stringPreferencesKey("remote_nav_mode")
        val CHANNEL_KEYS_SCROLL = booleanPreferencesKey("channel_keys_scroll")
        val MEDIA_KEYS_TABS = booleanPreferencesKey("media_keys_tabs")
        val CURSOR_SPEED = floatPreferencesKey("cursor_speed")
        val MAX_CONCURRENT_DOWNLOADS = intPreferencesKey("max_concurrent_downloads")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val strictness = prefs[Keys.AD_BLOCK_STRICTNESS]?.let {
            runCatching { AdBlockStrictness.valueOf(it) }.getOrNull()
        } ?: if (prefs[Keys.AD_BLOCK_ENABLED] == false) AdBlockStrictness.OFF else AdBlockStrictness.STANDARD

        val remoteMode = prefs[Keys.REMOTE_NAV_MODE]?.let {
            runCatching { RemoteNavMode.valueOf(it) }.getOrNull()
        } ?: if (prefs[Keys.DEFAULT_CURSOR_MODE] == false) RemoteNavMode.DPAD_FOCUS else RemoteNavMode.CURSOR

        UserPreferences(
            activeStorageType = prefs[Keys.ACTIVE_STORAGE_TYPE]?.let {
                runCatching { StorageDestinationType.valueOf(it) }.getOrNull()
            } ?: StorageDestinationType.INTERNAL,
            activeStorageUri = prefs[Keys.ACTIVE_STORAGE_URI] ?: "",
            activeStorageLabel = prefs[Keys.ACTIVE_STORAGE_LABEL] ?: "Internal Downloads",
            fallbackToInternalIfUsbMissing = prefs[Keys.FALLBACK_TO_INTERNAL] ?: true,
            autoSortUsbSubfolders = prefs[Keys.AUTO_SORT_SUBFOLDERS] ?: false,
            searchEngine = prefs[Keys.SEARCH_ENGINE]?.let {
                runCatching { SearchEngine.valueOf(it) }.getOrNull()
            } ?: SearchEngine.GOOGLE,
            userAgentMode = prefs[Keys.USER_AGENT_MODE]?.let {
                runCatching { UserAgentMode.valueOf(it) }.getOrNull()
            } ?: UserAgentMode.TV_DESKTOP,
            homepageUrl = prefs[Keys.HOMEPAGE_URL] ?: "https://www.google.com",
            defaultPageZoom = (prefs[Keys.DEFAULT_PAGE_ZOOM] ?: 100).coerceIn(50, 200),
            forceDarkWeb = prefs[Keys.FORCE_DARK_WEB] ?: false,
            httpsOnlyMode = prefs[Keys.HTTPS_ONLY_MODE] ?: false,
            cookiesEnabled = prefs[Keys.COOKIES_ENABLED] ?: true,
            thirdPartyCookiesEnabled = prefs[Keys.THIRD_PARTY_COOKIES] ?: true,
            doNotTrackEnabled = prefs[Keys.DO_NOT_TRACK] ?: true,
            safeBrowsingEnabled = prefs[Keys.SAFE_BROWSING] ?: true,
            adBlockEnabled = strictness != AdBlockStrictness.OFF,
            adBlockStrictness = strictness,
            cosmeticFilteringEnabled = prefs[Keys.COSMETIC_FILTERING] ?: true,
            blockPopupsEnabled = prefs[Keys.BLOCK_POPUPS] ?: true,
            whitelistedDomains = prefs[Keys.WHITELISTED_DOMAINS] ?: emptySet(),
            javascriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            defaultCursorMode = remoteMode == RemoteNavMode.CURSOR,
            remoteNavMode = remoteMode,
            channelKeysScrollEnabled = prefs[Keys.CHANNEL_KEYS_SCROLL] ?: true,
            mediaKeysSwitchTabsEnabled = prefs[Keys.MEDIA_KEYS_TABS] ?: true,
            cursorSpeed = prefs[Keys.CURSOR_SPEED] ?: 1.2f,
            maxConcurrentDownloads = prefs[Keys.MAX_CONCURRENT_DOWNLOADS] ?: 2,
            appLanguage = prefs[Keys.APP_LANGUAGE]?.let { code ->
                AppLanguage.entries.find { it.name == code || it.code == code }
            } ?: AppLanguage.BN
        )
    }

    suspend fun setActiveStorage(type: StorageDestinationType, uriOrPath: String, label: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_STORAGE_TYPE] = type.name
            prefs[Keys.ACTIVE_STORAGE_URI] = uriOrPath
            prefs[Keys.ACTIVE_STORAGE_LABEL] = label
        }
    }

    suspend fun setFallbackToInternal(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FALLBACK_TO_INTERNAL] = enabled }
    }

    suspend fun setAutoSortUsbSubfolders(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SORT_SUBFOLDERS] = enabled }
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.dataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setUserAgentMode(mode: UserAgentMode) {
        context.dataStore.edit { it[Keys.USER_AGENT_MODE] = mode.name }
    }

    suspend fun setHomepageUrl(url: String) {
        context.dataStore.edit { it[Keys.HOMEPAGE_URL] = url.trim().ifBlank { "https://www.google.com" } }
    }

    suspend fun setDefaultPageZoom(zoom: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_PAGE_ZOOM] = zoom.coerceIn(50, 200) }
    }

    suspend fun setForceDarkWeb(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FORCE_DARK_WEB] = enabled }
    }

    suspend fun setHttpsOnlyMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HTTPS_ONLY_MODE] = enabled }
    }

    suspend fun setCookiesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COOKIES_ENABLED] = enabled }
    }

    suspend fun setThirdPartyCookiesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.THIRD_PARTY_COOKIES] = enabled }
    }

    suspend fun setDoNotTrackEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DO_NOT_TRACK] = enabled }
    }

    suspend fun setSafeBrowsingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SAFE_BROWSING] = enabled }
    }

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.AD_BLOCK_ENABLED] = enabled
            it[Keys.AD_BLOCK_STRICTNESS] = if (enabled) AdBlockStrictness.STANDARD.name else AdBlockStrictness.OFF.name
        }
    }

    suspend fun setAdBlockStrictness(strictness: AdBlockStrictness) {
        context.dataStore.edit {
            it[Keys.AD_BLOCK_STRICTNESS] = strictness.name
            it[Keys.AD_BLOCK_ENABLED] = strictness != AdBlockStrictness.OFF
        }
    }

    suspend fun setCosmeticFilteringEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COSMETIC_FILTERING] = enabled }
    }

    suspend fun setBlockPopupsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BLOCK_POPUPS] = enabled }
    }

    suspend fun toggleWhitelistedDomain(domain: String) {
        val clean = domain.lowercase().removePrefix("www.").trim()
        if (clean.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.WHITELISTED_DOMAINS]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(clean)) current.remove(clean) else current.add(clean)
            prefs[Keys.WHITELISTED_DOMAINS] = current
        }
    }

    suspend fun removeWhitelistedDomain(domain: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.WHITELISTED_DOMAINS]?.toMutableSet() ?: mutableSetOf()
            current.remove(domain)
            prefs[Keys.WHITELISTED_DOMAINS] = current
        }
    }

    suspend fun setJavascriptEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    }

    suspend fun setDefaultCursorMode(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.DEFAULT_CURSOR_MODE] = enabled
            it[Keys.REMOTE_NAV_MODE] = if (enabled) RemoteNavMode.CURSOR.name else RemoteNavMode.DPAD_FOCUS.name
        }
    }

    suspend fun setRemoteNavMode(mode: RemoteNavMode) {
        context.dataStore.edit {
            it[Keys.REMOTE_NAV_MODE] = mode.name
            it[Keys.DEFAULT_CURSOR_MODE] = mode == RemoteNavMode.CURSOR
        }
    }

    suspend fun setChannelKeysScrollEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CHANNEL_KEYS_SCROLL] = enabled }
    }

    suspend fun setMediaKeysSwitchTabsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MEDIA_KEYS_TABS] = enabled }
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
