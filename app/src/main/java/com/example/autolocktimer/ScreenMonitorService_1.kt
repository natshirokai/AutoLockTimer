package com.example.autolocktimer

import android.app.*
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat

class ScreenMonitorService : Service() {

    private var countDownTimer: CountDownTimer? = null
    private var screenReceiver: ScreenReceiver? = null
    private var remainingMs: Long = 0

    companion object {
        const val CHANNEL_ID = "AutoLockChannel"
        const val NOTIF_ID = 1
        var isTimerRunning = false
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        registerScreenReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification("Service active. Waiting for screen on...")
        startForeground(NOTIF_ID, notification)

        // If screen already on when service started, start timer
        if (isScreenOn()) {
            startTimer()
        }

        return START_STICKY // Important: keeps running after app closed on Android 14
    }

    private fun registerScreenReceiver() {
        screenReceiver = ScreenReceiver { isOn ->
            if (isOn) startTimer() else resetTimer()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT) // unlock event
        }
        registerReceiver(screenReceiver, filter)
    }

    private fun isScreenOn(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        return pm.isInteractive
    }

    private fun startTimer() {
        val prefs = getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("isOn", false)) return

        val minutes = prefs.getInt("minutes", 5)
        val totalMs = minutes * 60 * 1000L

        countDownTimer?.cancel()
        remainingMs = totalMs
        isTimerRunning = true

        countDownTimer = object : CountDownTimer(totalMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                remainingMs = millisUntilFinished
                val secs = millisUntilFinished / 1000
                val notif = buildNotification("Phone will lock in ${secs}s. Lock now to reset.")
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIF_ID, notif)
            }

            override fun onFinish() {
                isTimerRunning = false
                lockPhone()
                resetTimer()
            }
        }.start()
    }

    private fun resetTimer() {
        countDownTimer?.cancel()
        countDownTimer = null
        isTimerRunning = false
        remainingMs = 0
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification("Timer reset. Waiting for next unlock..."))
    }

    private fun lockPhone() {
        try {
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val comp = ComponentName(this, AdminReceiver::class.java)
            if (dpm.isAdminActive(comp)) {
                dpm.lockNow()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun buildNotification(content: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Auto Lock Timer")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Auto Lock Timer", NotificationManager.IMPORTANCE_LOW)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
        try { unregisterReceiver(screenReceiver) } catch (_: Exception) {}
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
