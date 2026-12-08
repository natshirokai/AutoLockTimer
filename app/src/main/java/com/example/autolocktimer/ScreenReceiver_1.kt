package com.example.autolocktimer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ScreenReceiver(private val onScreenChanged: ((Boolean) -> Unit)? = null) : BroadcastReceiver() {

    // For system registration, we need no-arg constructor version
    constructor() : this(null)

    override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                onScreenChanged?.invoke(true)
                // If receiver registered via manifest, we need to handle via service
                if (onScreenChanged == null && context != null) {
                    // Trigger service to start timer - handled if service is running
                }
            }
            Intent.ACTION_SCREEN_OFF -> {
                onScreenChanged?.invoke(false)
            }
        }
    }
}
