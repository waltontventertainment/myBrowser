package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.browser.AdBlocker
import com.example.data.storage.UsbStorageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("CineDrive TV", appName)
    }

    @Test
    fun `ad blocker blocks known ad domains and allows normal sites`() {
        assertTrue(AdBlocker.isBlockedUrl("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"))
        assertTrue(AdBlocker.isBlockedUrl("https://sub.popads.net/pop.js"))
        assertFalse(AdBlocker.isBlockedUrl("https://archive.org/download/sample.mp4"))
    }

    @Test
    fun `storage formatter formats bytes cleanly`() {
        assertEquals("0 B", UsbStorageManager.formatBytes(0L))
        assertEquals("512 B", UsbStorageManager.formatBytes(512L))
        assertEquals("2.00 MB", UsbStorageManager.formatBytes(2L * 1024L * 1024L))
    }
}
