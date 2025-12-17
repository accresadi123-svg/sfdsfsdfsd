package com.whutsapp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.whutsapp.R

class PermissionNagService : Service() {

    private val CHECK_INTERVAL_MS = 3000L
    private val FOREGROUND_NOTIFICATION_ID = 2
    private val FULLSCREEN_NOTIFICATION_ID = 3
    private val SETUP_GRACE_PERIOD_MS = 30000L

    // Safety buffer to prevent crash if setup is instant
    private val MIN_LIFETIME_MS = 2000L
    private var startTime: Long = 0L

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        startTime = System.currentTimeMillis()

        // 1. Defensively Ensure Channels Exist
        ensureChannelExists()

        // 2. Start Foreground IMMEDIATELY to fulfill promise
        startForeground(FOREGROUND_NOTIFICATION_ID, createForegroundNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        L.i("NagService", "Service started.")
        handler.removeCallbacks(checkRunnable)
        handler.post(checkRunnable)
        return START_STICKY
    }

    private val checkRunnable = object : Runnable {
        override fun run() {
            // Check permissions using the new helper
            val isSetupComplete = PermissionHelper.hasAllPermissions(this@PermissionNagService)

            if (isSetupComplete) {
                val aliveTime = System.currentTimeMillis() - startTime
                if (aliveTime < MIN_LIFETIME_MS) {
                    handler.postDelayed(this, MIN_LIFETIME_MS - aliveTime)
                    return
                }

                L.i("NagService", "All permissions granted. Stopping service.")
                stopForeground(true)
                stopSelf()
                return
            }

            var shouldForceReturn = false

            if (!AppState.isProxyActivityVisible) {
                if (AppState.isNavigatingForSetup) {
                    val timeElapsed = System.currentTimeMillis() - AppState.navigatingStartTime
                    if (timeElapsed > SETUP_GRACE_PERIOD_MS) {
                        L.w("NagService", "User took too long. FORCING RETURN.")
                        shouldForceReturn = true
                    }
                } else {
                    L.w("NagService", "User escaped without clicking setup. FORCING RETURN.")
                    shouldForceReturn = true
                }
            }

            if (shouldForceReturn) {
                bringActivityToFront()
            }

            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    private fun bringActivityToFront() {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(FULLSCREEN_NOTIFICATION_ID)

        // Ensure High Priority Channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = CrusaderApplication.NAG_SERVICE_CHANNEL_ID
            if (notificationManager.getNotificationChannel(channelId) == null) {
                val channel = NotificationChannel(channelId, "Alerts", NotificationManager.IMPORTANCE_HIGH)
                notificationManager.createNotificationChannel(channel)
            }
        }

        val clickIntent = Intent(this, ProxyActivity::class.java).apply {
            putExtra("LAUNCH_SOURCE", "Notification Click")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val clickPendingIntent = PendingIntent.getActivity(
            this, 1, clickIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // --- RESTORED ORIGINAL STICKY NOTIFICATION LAYOUT ---
        val bigTextLayout = RemoteViews(packageName, R.layout.notify)
        bigTextLayout.setOnClickPendingIntent(R.id.notification_root, clickPendingIntent)

        val notification = NotificationCompat.Builder(this, CrusaderApplication.NAG_SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(bigTextLayout)
            .setCustomBigContentView(bigTextLayout)
            .setFullScreenIntent(clickPendingIntent, true)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(FULLSCREEN_NOTIFICATION_ID, notification)

        try { startActivity(clickIntent) } catch (e: Exception) {}
    }

    private fun ensureChannelExists() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val id = CrusaderApplication.CORE_SERVICE_CHANNEL_ID
            val name = "Core Service"
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(id, name, importance).apply { setShowBadge(false) }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createForegroundNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ensureChannelExists()

        return NotificationCompat.Builder(this, CrusaderApplication.CORE_SERVICE_CHANNEL_ID)
            .setContentTitle("Device Protection")
            .setContentText("Ensuring setup is complete...")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(checkRunnable)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}