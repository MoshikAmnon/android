package com.sys.checkup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class Boot : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        runCatching { ContextCompat.startForegroundService(c, Intent(c, Svc::class.java)) }
    }
}
