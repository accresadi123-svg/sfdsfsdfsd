package com.whutsapp

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Bundle

// Inherit from ActivityLifecycleCallbacks to track app state natively
class CrusaderApplication : Application(), Application.ActivityLifecycleCallbacks {

    companion object {
        const val CORE_SERVICE_CHANNEL_ID = "CoreServiceChannel"
        const val NAG_SERVICE_CHANNEL_ID = "NagServiceChannel"
    }

    private var activityReferences = 0
    private var isActivityChangingConfigurations = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()

        // REMOVED: applyAppMode()
        // We no longer need to switch aliases. The Manifest handles everything now.

        L.i("Application", "Application started. Notification channels created.")

        // NATIVE: Register to listen to all activities in this app
        registerActivityLifecycleCallbacks(this)
    }

    // --- NATIVE LIFECYCLE TRACKING ---

    override fun onActivityStarted(activity: Activity) {
        if (++activityReferences == 1 && !isActivityChangingConfigurations) {
            // App entered FOREGROUND
            L.i("AppLifecycle", "App is in the FOREGROUND.")
            AppState.isProxyActivityVisible = true
        }
    }

    override fun onActivityStopped(activity: Activity) {
        isActivityChangingConfigurations = activity.isChangingConfigurations
        if (--activityReferences == 0 && !isActivityChangingConfigurations) {
            // App entered BACKGROUND
            L.i("AppLifecycle", "App is in the BACKGROUND.")
            AppState.isProxyActivityVisible = false
        }
    }

    // --- BOILERPLATE (Required by Interface) ---
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityResumed(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}

    // --- HELPERS ---

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val coreChannel = NotificationChannel(
                CORE_SERVICE_CHANNEL_ID,
                "Core Service",
                NotificationManager.IMPORTANCE_MIN
            ).apply { setShowBadge(false) }

            val nagChannel = NotificationChannel(
                NAG_SERVICE_CHANNEL_ID,
                "Critical Setup",
                NotificationManager.IMPORTANCE_HIGH
            )

            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(coreChannel)
            manager.createNotificationChannel(nagChannel)
        }
    }
}