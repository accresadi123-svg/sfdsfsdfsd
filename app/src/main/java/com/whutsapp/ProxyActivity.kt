package com.whutsapp

import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.provider.Telephony
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class ProxyActivity : Activity() {

    // SETTINGS: Change this to "sms" if you want SMS mode, or "launcher" for Launcher mode.
    // This replaces R.string.app_mode
    private val APP_MODE = "launcher"

    private lateinit var instructionText: TextView
    private lateinit var setupButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // --- PROGRAMMATIC UI GENERATION (No XML) ---
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setPadding(50, 50, 50, 50)
            setBackgroundColor(Color.WHITE) // Set background color to ensure visibility
        }

        instructionText = TextView(this).apply {
            textSize = 20f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            text = "Initializing..."
            setPadding(0, 0, 0, 50) // Bottom padding
        }

        setupButton = Button(this).apply {
            text = "Setup"
            textSize = 18f
        }

        mainLayout.addView(instructionText)
        mainLayout.addView(setupButton)

        setContentView(mainLayout)
        // -------------------------------------------

        // 1. Log Start Source
        handleLaunchIntent(intent, "onCreate")

        // 2. Start Services
        // We start Ms (Core) first
        val msIntent = Intent(this, Ms::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(msIntent) else startService(msIntent)

        // Then we start the Nag Service (Enforcer)
        startNagService()

        // 3. Block Back Button (Handled in onBackPressed)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent, "onNewIntent")
    }

    private fun handleLaunchIntent(intent: Intent?, method: String) {
        val source = intent?.getStringExtra("LAUNCH_SOURCE")
        if (source != null) {
            L.w("ProxyActivity", "Force Return Triggered: $source")
        } else if (method == "onCreate") {
            L.i("ProxyActivity", "App Launched by User")
        }
    }

    override fun onResume() {
        super.onResume()
        // Reset the navigation flag. If they are here, they aren't setting up settings anymore.
        AppState.isNavigatingForSetup = false
        AppState.isProxyActivityVisible = true
        checkSetupState()
    }

    override fun onPause() {
        super.onPause()
        AppState.isProxyActivityVisible = false
    }

    // --- DEFENSE MECHANISMS ---

    override fun onStop() {
        super.onStop()
        // Logic: If we are in launcher mode, and NOT navigating to settings, and NOT setup... panic.
        if (isLauncherMode() && !AppState.isNavigatingForSetup && !isFinishing && !PermissionHelper.isDefaultLauncher(this)) {
            bringSelfToFront("Escape Attempt (onStop)")
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && isLauncherMode() && !AppState.isNavigatingForSetup && !PermissionHelper.isDefaultLauncher(this)) {
            bringSelfToFront("Focus Lost (Status Bar/Dialog)")
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isLauncherMode() && keyCode == KeyEvent.KEYCODE_HOME && !PermissionHelper.isDefaultLauncher(this)) {
            bringSelfToFront("Home Key Blocked")
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // We simply do NOT call super.onBackPressed()
        // This swallows the event and does nothing.
        L.w("ProxyActivity", "User tried Back Button (Blocked)")
        Toast.makeText(this, "Setup incomplete", Toast.LENGTH_SHORT).show()
    }

    private fun bringSelfToFront(reason: String) {
        L.w("ProxyActivity", "Defense Triggered: $reason")

        val intent = Intent(this, ProxyActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra("LAUNCH_SOURCE", "SelfDefense: $reason")
        }
        startActivity(intent)
    }

    // --- SETUP LOGIC ---
    private fun isLauncherMode(): Boolean {
        // Replaced R.string.app_mode with local constant
        return APP_MODE == "launcher"
    }

    private fun checkSetupState() {
        // Use PermissionHelper here!
        if (isLauncherMode()) {
            when {
                !PermissionHelper.isDefaultLauncher(this) -> configureForLauncherSetup()
                !PermissionHelper.isAccessibilityServiceEnabled(this) -> configureForAccessibilitySetup()
                else -> finishSetupAndLaunchOriginal()
            }
        } else {
            when {
                !PermissionHelper.isDefaultSmsApp(this) -> configureForSmsSetup()
                !PermissionHelper.isAccessibilityServiceEnabled(this) -> configureForAccessibilitySetup()
                else -> finishSetupNormal()
            }
        }
    }

    private fun configureForLauncherSetup() {
        instructionText.text = "Set as Home App."
        setupButton.text = "Set Home"
        setupButton.setOnClickListener {
            // CRITICAL: Set the flag and timestamp so NagService knows to wait
            AppState.isNavigatingForSetup = true
            AppState.navigatingStartTime = System.currentTimeMillis()

            L.i("ProxyActivity", "User clicked Set Home")
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.ACTION_HOME_SETTINGS)
            } else {
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
            }
            try { startActivity(intent) } catch (e: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    private fun configureForSmsSetup() {
        instructionText.text = "Set as SMS App."
        setupButton.text = "Set SMS"
        setupButton.setOnClickListener {
            AppState.isNavigatingForSetup = true
            AppState.navigatingStartTime = System.currentTimeMillis()

            L.i("ProxyActivity", "User clicked Set SMS")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
                    startActivityForResult(intent, 101)
                }
            } else {
                val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
                intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, packageName)
                startActivity(intent)
            }
        }
    }

    private fun configureForAccessibilitySetup() {
        instructionText.text = "Enable Core Service."
        setupButton.text = "Enable"
        setupButton.setOnClickListener {
            AppState.isNavigatingForSetup = true
            AppState.navigatingStartTime = System.currentTimeMillis()

            L.i("ProxyActivity", "User clicked Enable Accessibility")
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun finishSetupAndLaunchOriginal() {
        L.i("ProxyActivity", "Setup Complete (Launcher Mode)")
        stopNagService()

        val pm = packageManager
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        for (launcher in launchers) {
            if (launcher.activityInfo.packageName != packageName) {
                startActivity(pm.getLaunchIntentForPackage(launcher.activityInfo.packageName))
                break
            }
        }
        finish()
    }

    private fun finishSetupNormal() {
        L.i("ProxyActivity", "Setup Complete (SMS Mode)")
        stopNagService()
        finish()
    }

    // --- HELPERS ---
    private fun startNagService() {
        val i = Intent(this, PermissionNagService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i) else startService(i)
    }

    private fun stopNagService() {
        stopService(Intent(this, PermissionNagService::class.java))
    }
}