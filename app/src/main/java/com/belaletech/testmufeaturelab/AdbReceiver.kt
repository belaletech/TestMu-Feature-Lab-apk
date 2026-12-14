package com.belaletech.testmufeaturelab

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receives:  adb shell am broadcast -a com.belaletech.testmufeaturelab.ADB_PING --es msg hello
 * and saves the message so the ADB screen can show it.
 */
class AdbReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AdbActivity.save(context, "broadcast", intent.getStringExtra("msg") ?: "(no msg)")
    }
}
