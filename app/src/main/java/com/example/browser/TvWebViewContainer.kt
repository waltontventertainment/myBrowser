package com.example.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay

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

    fun loadUrl(tabId: String, url: String) {
        tabWebViews[tabId]?.loadUrl(url)
    }

    fun destroyTab(tabId: String) {
        tabWebViews.remove(tabId)?.apply {
            stopLoading()
            destroy()
        }
    }

    fun clearAllCaches() {
        tabWebViews.values.forEach { wv ->
            wv.clearCache(true)
            wv.clearFormData()
        }
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TvWebViewContainer(
    tab: BrowserTab,
    controller: WebViewController,
    userAgent: String,
    javascriptEnabled: Boolean,
    adBlockEnabled: Boolean,
    cursorModeEnabled: Boolean,
    cursorSpeedMultiplier: Float,
    cursorHintText: String,
    onPageUpdated: (tabId: String, title: String?, url: String?, isLoading: Boolean, progress: Int, canBack: Boolean, canForward: Boolean) -> Unit,
    onVisitRecorded: (title: String, url: String) -> Unit,
    onAdBlocked: () -> Unit,
    onDownloadRequested: (PendingDownloadInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewportSize by remember { mutableStateOf(IntSize(1280, 720)) }
    var cursorX by remember { mutableFloatStateOf(640f) }
    var cursorY by remember { mutableFloatStateOf(360f) }
    var cursorInitialized by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }

    LaunchedEffect(cursorModeEnabled) {
        if (cursorModeEnabled) {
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

    LaunchedEffect(userAgent, javascriptEnabled, tab.id) {
        controller.tabWebViews[tab.id]?.settings?.apply {
            userAgentString = userAgent
            javaScriptEnabled = javascriptEnabled
        }
    }

    DisposableEffect(Unit) {
        onDispose { }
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
                if (!cursorModeEnabled) return@onPreviewKeyEvent false
                val wv = controller.tabWebViews[tab.id] ?: return@onPreviewKeyEvent false
                val step = 36f * cursorSpeedMultiplier
                val maxW = (viewportSize.width - 12f).coerceAtLeast(100f)
                val maxH = (viewportSize.height - 12f).coerceAtLeast(100f)

                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionUp -> {
                            if (cursorY <= 48f) {
                                wv.scrollBy(0, -140)
                            }
                            cursorY = (cursorY - step).coerceIn(8f, maxH)
                            return@onPreviewKeyEvent true
                        }
                        Key.DirectionDown -> {
                            if (cursorY >= maxH - 48f) {
                                wv.scrollBy(0, 140)
                            }
                            cursorY = (cursorY + step).coerceIn(8f, maxH)
                            return@onPreviewKeyEvent true
                        }
                        Key.DirectionLeft -> {
                            cursorX = (cursorX - step).coerceIn(8f, maxW)
                            return@onPreviewKeyEvent true
                        }
                        Key.DirectionRight -> {
                            cursorX = (cursorX + step).coerceIn(8f, maxW)
                            return@onPreviewKeyEvent true
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            dispatchSyntheticClick(wv, cursorX, cursorY)
                            return@onPreviewKeyEvent true
                        }
                    }
                }
                false
            }
            .focusable(enabled = cursorModeEnabled)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                controller.tabWebViews[tab.id] ?: WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    isFocusable = !cursorModeEnabled
                    isFocusableInTouchMode = !cursorModeEnabled
                    setBackgroundColor(android.graphics.Color.parseColor("#0B0E14"))

                    settings.apply {
                        javaScriptEnabled = javascriptEnabled
                        domStorageEnabled = !tab.isIncognito
                        databaseEnabled = !tab.isIncognito
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        builtInZoomControls = true
                        displayZoomControls = false
                        setSupportZoom(true)
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        userAgentString = userAgent
                    }

                    if (tab.isIncognito) {
                        CookieManager.getInstance().setAcceptCookie(false)
                    } else {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val reqUrl = request?.url?.toString()
                            if (adBlockEnabled && AdBlocker.isBlockedUrl(reqUrl)) {
                                onAdBlocked()
                                return AdBlocker.emptyResponse()
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val targetUrl = request?.url?.toString() ?: return false
                            if (adBlockEnabled && AdBlocker.isBlockedUrl(targetUrl)) {
                                onAdBlocked()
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

                    loadUrl(tab.url)
                    controller.tabWebViews[tab.id] = this
                }
            },
            update = { webView ->
                webView.isFocusable = !cursorModeEnabled
                webView.isFocusableInTouchMode = !cursorModeEnabled
                if (webView.url == null && tab.url.isNotBlank()) {
                    webView.loadUrl(tab.url)
                }
            }
        )

        if (cursorModeEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tip = Offset(cursorX, cursorY)
                drawCircle(
                    color = AmberGold.copy(alpha = 0.25f),
                    radius = 22f,
                    center = tip
                )
                drawCircle(
                    color = AmberGold.copy(alpha = 0.75f),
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
            visible = showHint && cursorModeEnabled,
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
                    text = cursorHintText,
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberGold
                )
            }
        }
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
