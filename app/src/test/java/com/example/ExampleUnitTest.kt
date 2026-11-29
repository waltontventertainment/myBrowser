package com.example

import com.example.browser.AdBlocker
import com.example.browser.BlockCategory
import com.example.data.prefs.AdBlockStrictness
import com.example.data.prefs.SearchEngine
import com.example.data.prefs.UserPreferences
import com.example.data.storage.UsbStorageManager
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun storageFormatterFormatsBytesCleanly() {
        assertEquals("0 B", UsbStorageManager.formatBytes(0L))
        assertEquals("512 B", UsbStorageManager.formatBytes(512L))
        assertEquals("2.00 MB", UsbStorageManager.formatBytes(2L * 1024L * 1024L))
        assertEquals("1.50 GB", UsbStorageManager.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun bilingualStringsProvideBothBengaliAndEnglish() {
        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("CineDrive TV", bn.appTitle)
        assertEquals("CineDrive TV", en.appTitle)
        assertTrue(bn.testUsbWriteButton.isNotBlank())
        assertTrue(en.testUsbWriteButton.isNotBlank())
        assertTrue(bn.selectSearchEngineTitle.isNotBlank())
        assertTrue(en.detectPageMediaAction.isNotBlank())
    }

    @Test
    fun searchEnginesDefaultToGoogleAndSupportAllMajorProviders() {
        val defaults = UserPreferences()
        assertEquals(SearchEngine.GOOGLE, defaults.searchEngine)
        assertEquals("https://www.google.com", defaults.homepageUrl)
        assertEquals(11, SearchEngine.entries.size)
        SearchEngine.entries.forEach { engine ->
            assertTrue(engine.label.isNotBlank())
            assertTrue(engine.domain.contains('.'))
            assertTrue(engine.searchUrlPrefix.startsWith("https://"))
        }
    }

    @Test
    fun adBlockerHandlesStrictnessAndWhitelisting() {
        assertEquals(
            BlockCategory.AD,
            AdBlocker.classifyBlockedRequest(
                requestUrl = "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
                pageUrl = "https://example.com",
                strictness = AdBlockStrictness.STANDARD,
                whitelistedDomains = emptySet()
            )
        )
        assertNull(
            AdBlocker.classifyBlockedRequest(
                requestUrl = "https://static.hotjar.com/c/hotjar-123.js",
                pageUrl = "https://example.com",
                strictness = AdBlockStrictness.STANDARD,
                whitelistedDomains = emptySet()
            )
        )
        assertEquals(
            BlockCategory.TRACKER,
            AdBlocker.classifyBlockedRequest(
                requestUrl = "https://static.hotjar.com/c/hotjar-123.js",
                pageUrl = "https://example.com",
                strictness = AdBlockStrictness.AGGRESSIVE,
                whitelistedDomains = emptySet()
            )
        )
        assertNull(
            AdBlocker.classifyBlockedRequest(
                requestUrl = "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
                pageUrl = "https://www.example.com/videos",
                strictness = AdBlockStrictness.AGGRESSIVE,
                whitelistedDomains = setOf("example.com")
            )
        )
    }
}
