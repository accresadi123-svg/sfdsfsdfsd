package com.whutsapp

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class RestartReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val rawReason = intent.getStringExtra(Ms.EXTRA_START_REASON)
        val reason = rawReason ?: Ms.REASON_WATCHDOG

        // Note: L.d will print to Logcat, but won't send to Server
        // because Ms.instance is null in this process.
        L.d("RestartReceiver", "Pulse Check Triggered. Reason: $reason")

        if (!isMsServiceRunning(context)) {
            L.w("RestartReceiver", "CORE DEAD. Reviving Ms Service in :core process...")

            val serviceIntent = Intent(context, Ms::class.java).apply {
                putExtra(Ms.EXTRA_START_REASON, reason)
            }

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                L.e("RestartReceiver", "Failed to revive Ms", e)
            }
        } else {
            // It is running!
            // Optional: You can still start it again to trigger onStartCommand (Heartbeat)
            // but logging it is enough for now.
            L.d("RestartReceiver", "Core is alive. Standing down.")
        }
    }

    /**
     * Checks if the Ms Service is running in any process (including :core).
     * specific to the caller's package.
     */
    @Suppress("DEPRECATION")
    private fun isMsServiceRunning(context: Context): Boolean {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        // getRunningServices is deprecated for 3rd party apps, BUT:
        // It still returns YOUR app's services in recent Android versions.
        val runningServices = manager.getRunningServices(Int.MAX_VALUE)

        val targetName = Ms::class.java.name

        for (service in runningServices) {
            if (targetName == service.service.className) {
                return true
            }
        }
        return false
    }
}