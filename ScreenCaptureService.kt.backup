package com.abamitbala.abbot.capture

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder

/**
 * Service declaration only. A real capture session must be started with the
 * MediaProjection consent result returned by ActivityResultContracts.
 * Do not attempt silent screen capture.
 */
class ScreenCaptureService : Service() {
    override fun onCreate() {
        super.onCreate()
        val channelId = "ab_bot_capture"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channelId, "AB BOT screen analysis", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("AB BOT")
            .setContentText("Screen capture service is ready. User consent is required.")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
        startForeground(10, notification)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
}
