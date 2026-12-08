package com.example.autolocktimer

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)
        val tvTimer = findViewById<TextView>(R.id.tvTimer)
        val seek = findViewById<SeekBar>(R.id.seekBar)
        val switchOn = findViewById<Switch>(R.id.switchOn)
        val btnAdmin = findViewById<Button>(R.id.btnAdmin)

        var minutes = prefs.getInt("minutes", 5)
        var isOn = prefs.getBoolean("isOn", false)

        tvTimer.text = "Timer: $minutes minute(s)"
        seek.progress = minutes
        switchOn.isChecked = isOn

        fun isAdmin(): Boolean {
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val comp = ComponentName(this, AdminReceiver::class.java)
            return dpm.isAdminActive(comp)
        }

        fun requestAdmin() {
            val comp = ComponentName(this, AdminReceiver::class.java)
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
                putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Needed to lock screen when timer ends.")
            }
            startActivity(intent)
        }

        fun updateAdminBtn() {
            btnAdmin.text = if (isAdmin()) "Admin Enabled ✓" else "Enable Lock Permission"
        }

        updateAdminBtn()

        seek.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) {
                val m = if (p < 1) 1 else p
                minutes = m
                tvTimer.text = "Timer: $m minute(s)"
                prefs.edit().putInt("minutes", m).apply()
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        btnAdmin.setOnClickListener { requestAdmin() }

        switchOn.setOnCheckedChangeListener { _, checked ->
            if (checked && !isAdmin()) {
                Toast.makeText(this, "Enable Device Admin first", Toast.LENGTH_SHORT).show()
                requestAdmin()
                switchOn.isChecked = false
                return@setOnCheckedChangeListener
            }
            isOn = checked
            prefs.edit().putBoolean("isOn", checked).apply()
            val serviceIntent = Intent(this, ScreenMonitorService::class.java)
            if (checked) {
                ContextCompat.startForegroundService(this, serviceIntent)
                Toast.makeText(this, "Auto lock ON", Toast.LENGTH_SHORT).show()
            } else {
                stopService(serviceIntent)
                Toast.makeText(this, "Auto lock OFF", Toast.LENGTH_SHORT).show()
            }
            updateAdminBtn()
        }
    }

    override fun onResume() {
        super.onResume()
        findViewById<Button>(R.id.btnAdmin)?.let {
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val comp = ComponentName(this, AdminReceiver::class.java)
            it.text = if (dpm.isAdminActive(comp)) "Admin Enabled ✓" else "Enable Lock Permission"
        }
    }
}
