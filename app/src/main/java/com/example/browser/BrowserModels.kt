package com.example.browser

import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "https://www.google.com",
    val isIncognito: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val pageBlockedAds: Int = 0,
    val pageBlockedPopups: Int = 0
)

data class PendingDownloadInfo(
    val url: String,
    val suggestedFileName: String,
    val mimeType: String,
    val contentLength: Long,
    val userAgent: String? = null
)

enum class BlockCategory {
    AD,
    TRACKER,
    POPUP
}

data class BlockedRequestLog(
    val id: String = UUID.randomUUID().toString(),
    val host: String,
    val url: String,
    val category: BlockCategory,
    val timestamp: Long = System.currentTimeMillis()
)

data class ContextLinkTarget(
    val linkUrl: String? = null,
    val mediaUrl: String? = null,
    val label: String? = null
)
