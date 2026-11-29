package com.example

import android.app.Application
import com.example.data.db.CineDriveDatabase
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.storage.UsbStorageManager
import com.example.download.DownloadEngine

class CineDriveApp : Application() {
    val database: CineDriveDatabase by lazy { CineDriveDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val usbStorageManager: UsbStorageManager by lazy { UsbStorageManager(this, preferencesRepository) }
    val downloadEngine: DownloadEngine by lazy {
        DownloadEngine(
            context = this,
            downloadDao = database.downloadDao(),
            usbStorageManager = usbStorageManager,
            preferencesRepository = preferencesRepository
        )
    }
}
