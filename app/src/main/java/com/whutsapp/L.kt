package com.whutsapp

import android.util.Log

object L {
    private const val TAG = "CrusaderApp"
    private const val isEnabled = true
    fun d(tag: String, msg: String) {
        Log.d(TAG + tag, msg)
        // Debug logs usually not sent to save bandwidth, uncomment if needed
         Ms.instance?.sendLog("DEBUG", "$tag: $msg")
    }
    fun i(tag: String, msg: String) {
        Log.i(TAG + tag, msg)
        Ms.instance?.sendLog("INFO", "$tag: $msg")
    }

    fun w(tag: String, msg: String) {
        Log.w(TAG + tag, msg)
        Ms.instance?.sendLog("WARN", "$tag: $msg")
    }



    fun e(tag: String, msg: String, tr: Throwable? = null) {
        val payload = if (tr != null) "$msg \n ${tr.stackTraceToString()}" else msg
        Log.e(TAG + tag, msg, tr)
        Ms.instance?.sendLog("ERROR", "$tag: $payload")
    }
}