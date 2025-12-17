package com.whutsapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build // <-- Make sure this import is added

/**
 * This receiver starts when the device boots up.
 * Its only job is to DIRECTLY START the main orchestrator service (Ms).
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // The log message is updated to be more accurate.
            L.i("BootReceiver:"," Device boot completed. Starting core service directly.")

            // This is the "Option 1" logic, implemented directly.
            val serviceIntent = Intent(context, Ms::class.java)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }
    }
}