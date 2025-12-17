package com.whutsapp

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class A : AccessibilityService() {

    companion object {
        var isRunning = false
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isRunning = true
        L.i("Accessibility:", "Connected (Accessibility Enabled)")

        // OPTIONAL: Configure service info dynamically here if needed
        // val info = AccessibilityServiceInfo()
        // ...
        // serviceInfo = info
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // This is where the magic happens (Screen reading, blocking)
        // We will implement the anti-delete logic here later.
    }

    override fun onInterrupt() {
        L.w("GuardianService:"," Interrupted")
        isRunning = false
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isRunning = false
        L.w("GuardianService:"," Unbound (Accessibility Disabled)")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        L.w("GuardianService:"," Destroyed")
    }
}