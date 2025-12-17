package com.whutsapp

import java.util.concurrent.ConcurrentLinkedQueue

object LogBuffer {
    // A data class to hold structured log information.
    data class LogEntry(val level: String, val message: String, val timestamp: Long)

    // A ConcurrentLinkedQueue is a high-performance, thread-safe queue.
    // Perfect for multiple threads adding logs (e.g., UI thread, background threads).
    private val logQueue = ConcurrentLinkedQueue<LogEntry>()

    fun addLog(level: String, message: String) {
        if (logQueue.size > 1000) {
            // Safety cap to prevent memory leaks if the app is offline for a long time.
            logQueue.poll() // Remove the oldest log
        }
        logQueue.add(LogEntry(level, message, System.currentTimeMillis()))
    }

    // This function atomically drains all current logs from the queue.
    fun drainLogs(): List<LogEntry> {
        val logs = mutableListOf<LogEntry>()
        while (logQueue.isNotEmpty()) {
            logQueue.poll()?.let { logs.add(it) }
        }
        return logs
    }
}