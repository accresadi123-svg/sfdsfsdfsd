package com.example.installer

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.TextView
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {

    private val apkName = "update.apk"
    private val installReqCode = 123

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Minimal UI: Just a black screen with text
        val view = TextView(this).apply {
            text = "Processing..."
            textSize = 20f
            setBackgroundColor(0xFF000000.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            gravity = android.view.Gravity.CENTER
        }
        setContentView(view)

        checkAndInstall()
    }

    private fun checkAndInstall() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!packageManager.canRequestPackageInstalls()) {
                // Request Permission
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivityForResult(intent, installReqCode)
            } else {
                prepareAndInstall()
            }
        } else {
            // For very old android versions (below 8), permission is handled differently
            prepareAndInstall()
        }
    }

    // Callback when user returns from Settings
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == installReqCode) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (packageManager.canRequestPackageInstalls()) {
                    prepareAndInstall()
                }
            }
        }
    }

    private fun prepareAndInstall() {
        // 1. Copy Asset to Cache Dir (IO operation on main thread kept for extreme code simplicity,
        // normally use a thread, but for minimal app size/complexity this works for small APKs)
        val cacheFile = File(cacheDir, apkName)

        try {
            assets.open(apkName).use { inputStream ->
                FileOutputStream(cacheFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            installApk(cacheFile)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun installApk(file: File) {
        val uri = FileProvider.getUriForFile(
            this,
            "${applicationContext.packageName}.provider",
            file
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }

        startActivity(intent)
        finish() // Close this app immediately
    }
}