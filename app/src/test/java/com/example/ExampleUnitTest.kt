package com.example

import com.example.data.storage.UsbStorageManager
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.stringsFor
import org.junit.Assert.assertEquals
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
        assertTrue(bn.navDownloads.isNotBlank())
        assertTrue(en.navDownloads.isNotBlank())
    }
}
