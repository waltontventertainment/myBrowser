package com.example.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.prefs.AdBlockStrictness
import com.example.data.prefs.RemoteNavMode
import com.example.data.prefs.UserPreferences
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

class WebViewController {
    val tabWebViews = mutableStateMapOf<String, WebView>()
    var activeTabId: String? = null

    fun currentWebView(): WebView? = activeTabId?.let { tabWebViews[it] }

    fun goBack(): Boolean {
        val wv = currentWebView() ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun goForward() {
        currentWebView()?.takeIf { it.canGoForward() }?.goForward()
    }

    fun reload() {
        currentWebView()?.reload()
    }

    fun stopLoading() {
        currentWebView()?.stopLoading()
    }

    fun loadUrl(tabId: String, url: String, extraHeaders: Map<String, String> = emptyMap()) {
        if (extraHeaders.isEmpty()) {
            tabWebViews[tabId]?.loadUrl(url)
        } else {
            tabWebViews[tabId]?.loadUrl(url, extraHeaders)
        }
    }

    fun findAll(query: String, onMatches: (active: Int, total: Int) -> Unit) {
        val wv = currentWebView() ?: return
        wv.setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting) {
                onMatches(if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0, numberOfMatches)
            }
        }
        if (query.isBlank()) {
            wv.clearMatches()
            onMatches(0, 0)
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(forward: Boolean) {
        currentWebView()?.findNext(forward)
    }

    fun clearFindMatches() {
        currentWebView()?.clearMatches()
    }

    fun scrollPageBy(dx: Int, dy: Int) {
        currentWebView()?.scrollBy(dx, dy)
    }

    fun destroyTab(tabId: String) {
        tabWebViews.remove(tabId)?.apply {
            stopLoading()
            destroy()
        }
    }

    fun clearSelectedData(
        clearCache: Boolean,
        clearCookies: Boolean,
        clearFormData: Boolean
    ) {
        tabWebViews.values.forEach { wv ->
            if (clearCache) wv.clearCache(true)
            if (clearFormData) wv.clearFormData()
        }
        if (clearCookies) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
    }

    fun extractPageMediaUrls(onResult: (List<String>) -> Unit) {
        val wv = currentWebView()
        if (wv == null) {
            onResult(emptyList())
            return
        }
        val js = """
            (function() {
                var urls = [];
                var nodes = document.querySelectorAll('video, audio, source');
                for (var i = 0; i < nodes.length; i++) {
                    var el = nodes[i];
                    var candidates = [el.currentSrc, el.src];
                    for (var j = 0; j < candidates.length; j++) {
                        var u = candidates[j];
                        if (u && (u.indexOf('http://') === 0 || u.indexOf('https://') === 0) && urls.indexOf(u) === -1) {
                            urls.push(u);
                        }
                    }
                }
                return urls;
            })();
        """.trimIndent()
        wv.evaluateJavascript(js) { raw ->
            val parsed = parseJsUrlArray(raw)
            onResult(parsed)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TvWebViewContainer(
    tab: BrowserTab,
    controller: WebViewController,
    preferences: UserPreferences,
    remoteNavMode: RemoteNavMode,
    pageZoomOverride: Int?,
    remoteHintText: String,
    onPageUpdated: (tabId: String, title: String?, url: String?, isLoading: Boolean, progress: Int, canBack: Boolean, canForward: Boolean) -> Unit,
    onVisitRecorded: (title: String, url: String) -> Unit,
    onRequestBlocked: (BlockedRequestLog) -> Unit,
    onPopupBlocked: (String) -> Unit,
    onDownloadRequested: (PendingDownloadInfo) -> Unit,
    onContextLinkDetected: (ContextLinkTarget) -> Unit,
    onOpenQuickHud: () -> Unit,
    onSwitchAdjacentTab: (next: Boolean) -> Unit,
    onEnterFullscreenVideo: (View, WebChromeClient.CustomViewCallback) -> Unit = { _, cb -> cb.onCustomViewHidden() },
    onExitFullscreenVideo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var viewportSize by remember { mutableStateOf(IntSize(1280, 720)) }
    var cursorX by remember { mutableFloatStateOf(640f) }
    var cursorY by remember { mutableFloatStateOf(360f) }
    var cursorInitialized by remember { mutableStateOf(false) }
    var cursorHoldCount by remember { mutableIntStateOf(0) }
    var showHint by remember { mutableStateOf(false) }
    var okPressStartMs by remember { mutableLongStateOf(0L) }
    var okLongPressHandled by remember { mutableStateOf(false) }
    var clickRippleTrigger by remember { mutableIntStateOf(0) }
    var clickRipplePos by remember { mutableStateOf(Offset.Zero) }
    val clickRippleProgress = remember { Animatable(0f) }

    LaunchedEffect(clickRippleTrigger) {
        if (clickRippleTrigger > 0) {
            clickRippleProgress.snapTo(0f)
            clickRippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360)
            )
        }
    }

    val effectiveZoom = pageZoomOverride ?: preferences.defaultPageZoom
    val cursorModeActive = remoteNavMode == RemoteNavMode.CURSOR
    val fastScrollActive = remoteNavMode == RemoteNavMode.FAST_SCROLL

    LaunchedEffect(remoteNavMode) {
        if (remoteNavMode != RemoteNavMode.DPAD_FOCUS) {
            showHint = true
            delay(3200)
            showHint = false
        } else {
            showHint = false
        }
    }

    LaunchedEffect(tab.id) {
        controller.activeTabId = tab.id
    }

    LaunchedEffect(
        preferences.userAgentMode,
        preferences.javascriptEnabled,
        preferences.cookiesEnabled,
        preferences.thirdPartyCookiesEnabled,
        preferences.safeBrowsingEnabled,
        preferences.forceDarkWeb,
        effectiveZoom,
        tab.id
    ) {
        val wv = controller.tabWebViews[tab.id] ?: return@LaunchedEffect
        applyWebViewSettings(wv, tab.isIncognito, preferences, effectiveZoom)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { newSize ->
                viewportSize = newSize
                if (!cursorInitialized && newSize.width > 0 && newSize.height > 0) {
                    cursorX = newSize.width / 2f
                    cursorY = newSize.height / 2f
                    cursorInitialized = true
                }
            }
            .onPreviewKeyEvent { event ->
                val wv = controller.tabWebViews[tab.id] ?: return@onPreviewKeyEvent false

                // Global TV Remote shortcuts
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.Menu -> {
                            onOpenQuickHud()
                            return@onPreviewKeyEvent true
                        }
                        Key.ChannelUp, Key.PageUp -> {
                            if (preferences.channelKeysScrollEnabled) {
                                wv.scrollBy(0, -(viewportSize.height * 0.55f).toInt().coerceAtLeast(220))
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.ChannelDown, Key.PageDown -> {
                            if (preferences.channelKeysScrollEnabled) {
                                wv.scrollBy(0, (viewportSize.height * 0.55f).toInt().coerceAtLeast(220))
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.MediaRewind -> {
                            if (preferences.mediaKeysSwitchTabsEnabled) {
                                onSwitchAdjacentTab(false)
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.MediaFastForward -> {
                            if (preferences.mediaKeysSwitchTabsEnabled) {
                                onSwitchAdjacentTab(true)
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                }

                // Fast Scroll Mode
                if (fastScrollActive && event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionUp -> {
                            wv.scrollBy(0, -260)
                            return@onPreviewKeyEvent true
                        }
                        Key.DirectionDown -> {
                            wv.scrollBy(0, 260)
                            return@onPreviewKeyEvent true
                        }
                        Key.DirectionLeft -> {
                            wv.scrollBy(-180, 0)
                            return@onPreviewKeyEvent true
                        }
                        Key.DirectionRight -> {
                            wv.scrollBy(180, 0)
                            return@onPreviewKeyEvent true
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            onOpenQuickHud()
                            return@onPreviewKeyEvent true
                        }
                    }
                }

                // Virtual Mouse Cursor Mode (velocity-ramped acceleration + ripple feedback)
                if (!cursorModeActive) return@onPreviewKeyEvent false
                val step = (18f + (cursorHoldCount.coerceAtMost(8) * 6.25f)) * preferences.cursorSpeed
                val maxW = (viewportSize.width - 12f).coerceAtLeast(100f)
                val maxH = (viewportSize.height - 12f).coerceAtLeast(100f)

                when (event.type) {
                    KeyEventType.KeyDown -> {
                        when (event.key) {
                            Key.DirectionUp -> {
                                if (cursorY <= 52f) wv.scrollBy(0, -150)
                                cursorY = (cursorY - step).coerceIn(8f, maxH)
                                cursorHoldCount++
                                return@onPreviewKeyEvent true
                            }
                            Key.DirectionDown -> {
                                if (cursorY >= maxH - 52f) wv.scrollBy(0, 150)
                                cursorY = (cursorY + step).coerceIn(8f, maxH)
                                cursorHoldCount++
                                return@onPreviewKeyEvent true
                            }
                            Key.DirectionLeft -> {
                                cursorX = (cursorX - step).coerceIn(8f, maxW)
                                cursorHoldCount++
                                return@onPreviewKeyEvent true
                            }
                            Key.DirectionRight -> {
                                cursorX = (cursorX + step).coerceIn(8f, maxW)
                                cursorHoldCount++
                                return@onPreviewKeyEvent true
                            }
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                if (okPressStartMs == 0L) {
                                    okPressStartMs = SystemClock.uptimeMillis()
                                    okLongPressHandled = false
                                } else if (!okLongPressHandled &&
                                    SystemClock.uptimeMillis() - okPressStartMs >= 450L
                                ) {
                                    okLongPressHandled = true
                                    inspectElementAtCursor(wv, cursorX, cursorY) { target ->
                                        if (target.linkUrl != null || target.mediaUrl != null) {
                                            onContextLinkDetected(target)
                                        } else {
                                            onOpenQuickHud()
                                        }
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                    KeyEventType.KeyUp -> {
                        when (event.key) {
                            Key.DirectionUp,
                            Key.DirectionDown,
                            Key.DirectionLeft,
                            Key.DirectionRight -> {
                                cursorHoldCount = 0
                                return@onPreviewKeyEvent true
                            }
                            Key.DirectionCenter,
                            Key.Enter,
                            Key.NumPadEnter -> {
                                val wasLongPress = okLongPressHandled ||
                                    (okPressStartMs > 0L && SystemClock.uptimeMillis() - okPressStartMs >= 450L)
                                okPressStartMs = 0L
                                if (wasLongPress) {
                                    if (!okLongPressHandled) {
                                        inspectElementAtCursor(wv, cursorX, cursorY) { target ->
                                            if (target.linkUrl != null || target.mediaUrl != null) {
                                                onContextLinkDetected(target)
                                            } else {
                                                onOpenQuickHud()
                                            }
                                        }
                                    }
                                } else {
                                    clickRipplePos = Offset(cursorX, cursorY)
                                    clickRippleTrigger++
                                    dispatchSyntheticClick(wv, cursorX, cursorY)
                                }
                                okLongPressHandled = false
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                }
                false
            }
            .focusable(enabled = cursorModeActive || fastScrollActive)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                controller.tabWebViews[tab.id] ?: WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.parseColor("#0B0E14"))
                    applyWebViewSettings(this, tab.isIncognito, preferences, effectiveZoom)

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val reqUrl = request?.url?.toString()
                            val currentPageUrl = tab.url
                            val category = AdBlocker.classifyBlockedRequest(
                                requestUrl = reqUrl,
                                pageUrl = currentPageUrl,
                                strictness = preferences.adBlockStrictness,
                                whitelistedDomains = preferences.whitelistedDomains
                            )
                            if (category != null && reqUrl != null) {
                                val host = AdBlocker.extractNormalizedHost(reqUrl)
                                onRequestBlocked(
                                    BlockedRequestLog(
                                        host = host.ifBlank { "ad-network" },
                                        url = reqUrl,
                                        category = category
                                    )
                                )
                                return AdBlocker.emptyResponse()
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val targetUrl = request?.url?.toString() ?: return false
                            val category = AdBlocker.classifyBlockedRequest(
                                requestUrl = targetUrl,
                                pageUrl = tab.url,
                                strictness = preferences.adBlockStrictness,
                                whitelistedDomains = preferences.whitelistedDomains
                            )
                            if (category != null) {
                                onRequestBlocked(
                                    BlockedRequestLog(
                                        host = AdBlocker.extractNormalizedHost(targetUrl),
                                        url = targetUrl,
                                        category = BlockCategory.POPUP
                                    )
                                )
                                return true
                            }
                            if (preferences.httpsOnlyMode && targetUrl.startsWith("http://", ignoreCase = true)) {
                                val upgraded = "https://" + targetUrl.removePrefix("http://")
                                view?.loadUrl(upgraded)
                                return true
                            }
                            return !(targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            onPageUpdated(
                                tab.id,
                                view?.title,
                                url,
                                true,
                                10,
                                view?.canGoBack() ?: false,
                                view?.canGoForward() ?: false
                            )
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            val pageTitle = view?.title ?: url ?: "Web Page"
                            onPageUpdated(
                                tab.id,
                                pageTitle,
                                url,
                                false,
                                100,
                                view?.canGoBack() ?: false,
                                view?.canGoForward() ?: false
                            )
                            if (preferences.adBlockStrictness != AdBlockStrictness.OFF &&
                                preferences.cosmeticFilteringEnabled &&
                                !AdBlocker.isSiteWhitelisted(url, preferences.whitelistedDomains)
                            ) {
                                view?.evaluateJavascript(AdBlocker.COSMETIC_AD_HIDE_JS, null)
                            }
                            if (preferences.forceDarkWeb && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                view?.evaluateJavascript(AdBlocker.FORCE_DARK_WEB_CSS_JS, null)
                            }
                            if (!tab.isIncognito && !url.isNullOrBlank() && url.startsWith("http")) {
                                onVisitRecorded(pageTitle, url)
                            }
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            onPageUpdated(
                                tab.id,
                                view?.title,
                                view?.url,
                                newProgress < 100,
                                newProgress,
                                view?.canGoBack() ?: false,
                                view?.canGoForward() ?: false
                            )
                        }

                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: android.os.Message?
                        ): Boolean {
                            val hitUrl = view?.hitTestResult?.extra
                            val whitelisted = AdBlocker.isSiteWhitelisted(
                                view?.url,
                                preferences.whitelistedDomains
                            )
                            if (preferences.blockPopupsEnabled && !whitelisted) {
                                val blockedTarget = hitUrl ?: (view?.url ?: "popup://blocked")
                                onPopupBlocked(blockedTarget)
                                onRequestBlocked(
                                    BlockedRequestLog(
                                        host = AdBlocker.extractNormalizedHost(blockedTarget).ifBlank { "popup" },
                                        url = blockedTarget,
                                        category = BlockCategory.POPUP
                                    )
                                )
                                return false
                            }
                            if (!hitUrl.isNullOrBlank() && hitUrl.startsWith("http")) {
                                view.loadUrl(hitUrl)
                            }
                            return false
                        }

                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            if (view != null && callback != null) {
                                onEnterFullscreenVideo(view, callback)
                            } else {
                                callback?.onCustomViewHidden()
                            }
                        }

                        override fun onHideCustomView() {
                            onExitFullscreenVideo()
                        }
                    }

                    setDownloadListener { downloadUrl, ua, contentDisposition, mimeType, contentLength ->
                        val guessedName = URLUtil.guessFileName(downloadUrl, contentDisposition, mimeType)
                        onDownloadRequested(
                            PendingDownloadInfo(
                                url = downloadUrl,
                                suggestedFileName = guessedName,
                                mimeType = mimeType ?: "application/octet-stream",
                                contentLength = contentLength,
                                userAgent = ua
                            )
                        )
                    }

                    val headers = if (preferences.doNotTrackEnabled) mapOf("DNT" to "1") else emptyMap()
                    loadUrl(tab.url, headers)
                    controller.tabWebViews[tab.id] = this
                }
            },
            update = { webView ->
                val allowNativeFocus = remoteNavMode == RemoteNavMode.DPAD_FOCUS
                webView.isFocusable = allowNativeFocus
                webView.isFocusableInTouchMode = allowNativeFocus
                if (webView.url == null && tab.url.isNotBlank()) {
                    val headers = if (preferences.doNotTrackEnabled) mapOf("DNT" to "1") else emptyMap()
                    webView.loadUrl(tab.url, headers)
                }
            }
        )

        if (cursorModeActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rippleT = clickRippleProgress.value
                if (clickRippleTrigger > 0 && rippleT in 0.01f..0.99f) {
                    drawCircle(
                        color = AmberGold.copy(alpha = (1f - rippleT) * 0.72f),
                        radius = 16f + rippleT * 42f,
                        center = clickRipplePos,
                        style = Stroke(width = 3.5f * (1f - rippleT) + 1f)
                    )
                }

                val tip = Offset(cursorX, cursorY)
                drawCircle(
                    color = AmberGold.copy(alpha = 0.25f),
                    radius = 22f,
                    center = tip
                )
                drawCircle(
                    color = AmberGold.copy(alpha = 0.78f),
                    radius = 16f,
                    center = tip,
                    style = Stroke(width = 2.5f)
                )
                val pointerPath = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(tip.x + 20f, tip.y + 14f)
                    lineTo(tip.x + 9f, tip.y + 16f)
                    lineTo(tip.x + 4f, tip.y + 26f)
                    close()
                }
                drawPath(path = pointerPath, color = AmberGold)
                drawPath(path = pointerPath, color = ObsidianBg, style = Stroke(width = 2f))
            }
        }

        AnimatedVisibility(
            visible = showHint && remoteNavMode != RemoteNavMode.DPAD_FOCUS,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(Color(0xD90B0E14), RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = remoteHintText,
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberGold
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun applyWebViewSettings(
    webView: WebView,
    isIncognito: Boolean,
    preferences: UserPreferences,
    pageZoom: Int
) {
    webView.settings.apply {
        javaScriptEnabled = preferences.javascriptEnabled
        domStorageEnabled = !isIncognito
        databaseEnabled = !isIncognito
        loadWithOverviewMode = true
        useWideViewPort = true
        builtInZoomControls = true
        displayZoomControls = false
        setSupportZoom(true)
        textZoom = pageZoom.coerceIn(50, 200)
        setSupportMultipleWindows(true)
        javaScriptCanOpenWindowsAutomatically = !preferences.blockPopupsEnabled
        mediaPlaybackRequiresUserGesture = false
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        userAgentString = preferences.userAgentMode.userAgentString
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            safeBrowsingEnabled = preferences.safeBrowsingEnabled
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isAlgorithmicDarkeningAllowed = preferences.forceDarkWeb
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            forceDark = if (preferences.forceDarkWeb) WebSettings.FORCE_DARK_ON else WebSettings.FORCE_DARK_OFF
        }
    }

    val cookieManager = CookieManager.getInstance()
    if (isIncognito || !preferences.cookiesEnabled) {
        cookieManager.setAcceptCookie(false)
        cookieManager.setAcceptThirdPartyCookies(webView, false)
    } else {
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, preferences.thirdPartyCookiesEnabled)
    }
}

private fun inspectElementAtCursor(
    webView: WebView,
    cursorPxX: Float,
    cursorPxY: Float,
    onResult: (ContextLinkTarget) -> Unit
) {
    val density = webView.resources.displayMetrics.density.coerceAtLeast(1f)
    val cssX = (cursorPxX / density).toInt()
    val cssY = (cursorPxY / density).toInt()
    val js = """
        (function() {
            var el = document.elementFromPoint($cssX, $cssY);
            if (!el) return JSON.stringify({});
            var anchor = el.closest ? el.closest('a') : null;
            var linkUrl = anchor && anchor.href ? anchor.href : null;
            var mediaUrl = null;
            if (el.tagName === 'IMG' || el.tagName === 'VIDEO' || el.tagName === 'SOURCE') {
                mediaUrl = el.currentSrc || el.src || null;
            }
            var label = (anchor && anchor.innerText ? anchor.innerText : (el.alt || el.innerText || '')).trim().substring(0, 80);
            return JSON.stringify({ linkUrl: linkUrl, mediaUrl: mediaUrl, label: label });
        })();
    """.trimIndent()

    webView.evaluateJavascript(js) { raw ->
        val cleaned = raw?.trim()?.removeSurrounding("\"")
            ?.replace("\\\"", "\"")
            ?.replace("\\\\", "\\")
        val target = runCatching {
            if (cleaned.isNullOrBlank() || cleaned == "null") {
                ContextLinkTarget()
            } else {
                val obj = JSONObject(cleaned)
                ContextLinkTarget(
                    linkUrl = obj.optString("linkUrl").takeIf { it.isNotBlank() && it != "null" },
                    mediaUrl = obj.optString("mediaUrl").takeIf { it.isNotBlank() && it != "null" },
                    label = obj.optString("label").takeIf { it.isNotBlank() && it != "null" }
                )
            }
        }.getOrDefault(ContextLinkTarget())
        onResult(target)
    }
}

private fun dispatchSyntheticClick(webView: WebView, x: Float, y: Float) {
    val downTime = SystemClock.uptimeMillis()
    val downEvent = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
    val upEvent = MotionEvent.obtain(downTime, downTime + 45, MotionEvent.ACTION_UP, x, y, 0)
    webView.dispatchTouchEvent(downEvent)
    webView.dispatchTouchEvent(upEvent)
    downEvent.recycle()
    upEvent.recycle()
}

private fun parseJsUrlArray(raw: String?): List<String> {
    if (raw.isNullOrBlank() || raw == "null") return emptyList()
    return runCatching {
        val token = JSONTokener(raw).nextValue()
        val array = when (token) {
            is JSONArray -> token
            is String -> JSONArray(token)
            else -> return emptyList()
        }
        buildList {
            for (i in 0 until array.length()) {
                val u = array.optString(i).trim()
                if (u.startsWith("http://") || u.startsWith("https://")) {
                    add(u)
                }
            }
        }.distinct()
    }.getOrDefault(emptyList())
}
