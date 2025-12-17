package com.whutsapp

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * A helper object to manage scheduling the service restart alarm.
 */
object AlarmScheduler {

    private const val ALARM_INTERVAL_MS = 15 * 60 * 1000L // 15 minutes

    fun scheduleRestartAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, RestartReceiver::class.java)

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Use setInexactRepeating for battery efficiency.
        // It will fire approximately every 15 minutes.
        alarmManager.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + ALARM_INTERVAL_MS,
            ALARM_INTERVAL_MS,
            pendingIntent
        )
        L.i("AlarmScheduler:"," Service restart alarm has been scheduled.")
    }
}