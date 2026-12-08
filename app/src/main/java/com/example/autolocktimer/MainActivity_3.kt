package com.example.autolocktimer

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AppScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)

    var minutes by remember { mutableStateOf(prefs.getInt("minutes", 5)) }
    var isOn by remember { mutableStateOf(prefs.getBoolean("isOn", false)) }
    var sliderValue by remember { mutableStateOf(minutes.toFloat()) }

    // Device admin check
    fun isAdmin(): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val comp = ComponentName(context, AdminReceiver::class.java)
        return dpm.isAdminActive(comp)
    }

    fun requestAdmin() {
        val comp = ComponentName(context, AdminReceiver::class.java)
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Needed to lock screen automatically when timer ends.")
        }
        context.startActivity(intent)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Auto Lock Timer", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        Text("When you open phone, timer starts. Close before time ends = reset. If not, phone locks itself.")
        Spacer(Modifier.height(32.dp))

        Text("Timer: ${minutes} minute(s)")
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = {
                minutes = sliderValue.toInt().coerceAtLeast(1)
                prefs.edit().putInt("minutes", minutes).apply()
            },
            valueRange = 1f..60f,
            steps = 58
        )

        Spacer(Modifier.height(32.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (isOn) "ON" else "OFF", modifier = Modifier.padding(end = 16.dp))
            Switch(checked = isOn, onCheckedChange = { checked ->
                if (checked && !isAdmin()) {
                    Toast.makeText(context, "Enable Device Admin first", Toast.LENGTH_SHORT).show()
                    requestAdmin()
                    return@Switch
                }
                if (Build.VERSION.SDK_INT >= 33) {
                    // Notification permission should be requested in real app, for simplicity we proceed
                }
                isOn = checked
                prefs.edit().putBoolean("isOn", checked).apply()

                val serviceIntent = Intent(context, ScreenMonitorService::class.java)
                if (checked) {
                    ContextCompat.startForegroundService(context, serviceIntent)
                } else {
                    context.stopService(serviceIntent)
                }
            })
        }

        Spacer(Modifier.height(16.dp))

        Button(onClick = { requestAdmin() }) {
            Text(if (isAdmin()) "Admin Enabled ✓" else "Enable Lock Permission")
        }

        Spacer(Modifier.height(24.dp))
        Text("How it works on Android 14:", style = MaterialTheme.typography.titleSmall)
        Text("• Uses Foreground Service with notification so it survives even if app is closed/sleeping
• Listens for SCREEN_ON / SCREEN_OFF
• ON: When you unlock, countdown starts
• If you lock before 0, timer resets
• If you don't, it calls DevicePolicyManager.lockNow()", style = MaterialTheme.typography.bodySmall)
    }
}
