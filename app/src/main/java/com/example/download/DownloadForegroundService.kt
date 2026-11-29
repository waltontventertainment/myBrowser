package com.example.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.CineDriveApp
import com.example.MainActivity
import com.example.R
import com.example.data.db.DownloadStatus
import com.example.data.storage.UsbStorageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DownloadForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val initialNotification = buildNotification(activeCount = 1, summaryText = "Preparing download...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }
        observeDownloads()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_NOT_STICKY
    }

    private fun observeDownloads() {
        val app = application as CineDriveApp
        val notificationManager = getSystemService(NotificationManager::class.java)
        observerJob?.cancel()
        observerJob = serviceScope.launch {
            app.downloadEngine.allDownloads.collectLatest { tasks ->
                val active = tasks.filter {
                    it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.QUEUED.name
                }
                if (active.isEmpty()) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    val primary = active.first()
                    val downloadedStr = UsbStorageManager.formatBytes(primary.bytesDownloaded)
                    val speedStr = if (primary.speedBytesPerSec > 0) {
                        "${UsbStorageManager.formatBytes(primary.speedBytesPerSec)}/s"
                    } else {
                        "..."
                    }
                    val text = "${primary.fileName} • $downloadedStr ($speedStr)"
                    notificationManager.notify(
                        NOTIFICATION_ID,
                        buildNotification(active.size, text)
                    )
                }
            }
        }
    }

    private fun buildNotification(activeCount: Int, summaryText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("CineDrive TV ($activeCount active)")
            .setContentText(summaryText)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "USB Pendrive Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows active browser download progress to USB or internal storage"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "cinedrive_downloads_channel"
        private const val NOTIFICATION_ID = 4091
    }
}
