package com.whutsapp

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import android.text.TextUtils

object PermissionHelper {

    fun hasAllPermissions(context: Context): Boolean {
        // We require Accessibility AND SMS Role
        return isAccessibilityServiceEnabled(context) && isDefaultSmsApp(context)
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val serviceComponent = ComponentName(context, A::class.java)
        val enabledServicesSetting = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServicesSetting)
        while (colonSplitter.hasNext()) {
            if (ComponentName.unflattenFromString(colonSplitter.next()) == serviceComponent) return true
        }
        return false
    }

    fun isDefaultLauncher(context: Context): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    fun isDefaultSmsApp(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager.isRoleHeld(RoleManager.ROLE_SMS)
        } else {
            val defaultSms = Telephony.Sms.getDefaultSmsPackage(context)
            defaultSms == context.packageName
        }
    }
}