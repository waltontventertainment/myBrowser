package com.example.browser

import android.webkit.WebResourceResponse
import com.example.data.prefs.AdBlockStrictness
import java.io.ByteArrayInputStream
import java.net.URI
import java.util.Locale

object AdBlocker {

    private val adDomains = hashSetOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "adnxs.com",
        "adsrvr.org",
        "taboola.com",
        "outbrain.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "mgid.com",
        "exoclick.com",
        "trafficjunky.net",
        "juicyads.com",
        "revcontent.com",
        "criteo.com",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "smartadserver.com",
        "zedo.com",
        "onclickads.net",
        "hilltopads.net",
        "admaven.com",
        "amazon-adsystem.com",
        "ads.yahoo.com",
        "ads.twitter.com",
        "an.facebook.com",
        "bidswitch.net",
        "casalemedia.com",
        "spotxchange.com",
        "yieldmo.com",
        "media.net",
        "adform.net",
        "richaudience.com",
        "teads.tv",
        "monetag.com",
        "galaksion.com",
        "evadav.com",
        "ad-maven.com",
        "acscdn.com",
        "onclkds.com",
        "tsyndicate.com",
        "clickadu.com"
    )

    private val trackerDomains = hashSetOf(
        "scorecardresearch.com",
        "quantserve.com",
        "hotjar.com",
        "segment.io",
        "mixpanel.com",
        "amplitude.com",
        "chartbeat.com",
        "omtrdc.net",
        "krxd.net",
        "bluekai.com",
        "demdex.net",
        "rlcdn.com",
        "clarity.ms",
        "newrelic.com"
    )

    private val aggressivePathKeywords = listOf(
        "/pagead/",
        "/popunder",
        "/adserver",
        "/ad_banner",
        "/ad-banner",
        "/ads/vast",
        "googlesyndication.com/pagead",
        "/doubleclick/",
        "/prebid/",
        "popads.",
        "onclick."
    )

    private fun extractRawHost(url: String?): String {
        if (url.isNullOrBlank()) return ""
        return runCatching {
            URI(url).host?.lowercase(Locale.US)
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: run {
                val afterScheme = url.substringAfter("://", url)
                afterScheme.substringBefore('/').substringBefore('?').substringBefore(':').lowercase(Locale.US)
            }
    }

    fun extractNormalizedHost(url: String?): String {
        return extractRawHost(url).removePrefix("www.")
    }

    fun isSiteWhitelisted(pageUrl: String?, whitelistedDomains: Set<String>): Boolean {
        val host = extractNormalizedHost(pageUrl)
        if (host.isBlank() || whitelistedDomains.isEmpty()) return false
        return whitelistedDomains.any { white ->
            host == white || host.endsWith(".$white")
        }
    }

    fun classifyBlockedRequest(
        requestUrl: String?,
        pageUrl: String?,
        strictness: AdBlockStrictness,
        whitelistedDomains: Set<String>
    ): BlockCategory? {
        if (strictness == AdBlockStrictness.OFF || requestUrl.isNullOrBlank()) return null
        if (isSiteWhitelisted(pageUrl, whitelistedDomains)) return null

        val host = extractRawHost(requestUrl)
        if (host.isBlank()) return null
        var current = host
        while (current.isNotEmpty()) {
            if (adDomains.contains(current)) return BlockCategory.AD
            if (strictness == AdBlockStrictness.AGGRESSIVE && trackerDomains.contains(current)) {
                return BlockCategory.TRACKER
            }
            val dot = current.indexOf('.')
            if (dot < 0) break
            current = current.substring(dot + 1)
        }

        if (strictness == AdBlockStrictness.AGGRESSIVE) {
            val lower = requestUrl.lowercase(Locale.US)
            if (aggressivePathKeywords.any { lower.contains(it) }) {
                return BlockCategory.AD
            }
        }
        return null
    }

    fun isBlockedUrl(url: String?): Boolean {
        return classifyBlockedRequest(
            requestUrl = url,
            pageUrl = null,
            strictness = AdBlockStrictness.STANDARD,
            whitelistedDomains = emptySet()
        ) != null
    }

    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }

    const val COSMETIC_AD_HIDE_JS: String = """
        (function() {
            if (document.getElementById('cinedrive-ad-shield')) return;
            var style = document.createElement('style');
            style.id = 'cinedrive-ad-shield';
            style.textContent = [
                'ins.adsbygoogle',
                '[id^="google_ads_"]',
                '[id^="div-gpt-ad"]',
                'iframe[src*="doubleclick.net"]',
                'iframe[src*="googlesyndication"]',
                'iframe[src*="adsterra"]',
                'iframe[src*="exoclick"]',
                '.ad-banner, .ads-banner, .advertisement, .ad-container, .ad-slot',
                '[class*="popunder"], [id*="popunder"], .sticky-ad, .floating-ad'
            ].join(',') + ' { display: none !important; visibility: hidden !important; height: 0 !important; min-height: 0 !important; pointer-events: none !important; }';
            (document.head || document.documentElement).appendChild(style);
        })();
    """

    const val FORCE_DARK_WEB_CSS_JS: String = """
        (function() {
            if (document.getElementById('cinedrive-force-dark')) return;
            var style = document.createElement('style');
            style.id = 'cinedrive-force-dark';
            style.textContent = 'html { filter: invert(0.92) hue-rotate(180deg); background: #0B0E14 !important; } img, video, picture, canvas, iframe { filter: invert(1) hue-rotate(180deg) !important; }';
            (document.head || document.documentElement).appendChild(style);
        })();
    """
}
