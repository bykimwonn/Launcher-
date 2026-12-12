package com.btsoftware.launcher.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.btsoftware.launcher.data.BatteryTelemetry
import com.btsoftware.launcher.data.PerfMetrics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BTSystemMonitor(private val context: Context) {
    private val batteryMutable = MutableStateFlow(BatteryTelemetry())
    val battery: StateFlow<BatteryTelemetry> = batteryMutable.asStateFlow()
    private var receiver: BroadcastReceiver? = null
    fun setEnabled(enabled: Boolean) {
        if (!enabled) { receiver?.let { runCatching { context.unregisterReceiver(it) } }; receiver = null; return }
        if (receiver != null) return
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != Intent.ACTION_BATTERY_CHANGED) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
                val manager = context.getSystemService(BatteryManager::class.java)
                val currentUa = runCatching { manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) }.getOrDefault(0)
                batteryMutable.value = BatteryTelemetry(level * 100 / scale, currentUa / 1000,
                    intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0), intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f,
                    status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }
    fun memoryMetrics(): PerfMetrics {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val info = android.app.ActivityManager.MemoryInfo(); manager.getMemoryInfo(info)
        val total = info.totalMem / (1024 * 1024); val available = info.availMem / (1024 * 1024)
        return PerfMetrics((total - available).coerceAtLeast(0), total, batteryMutable.value.temperatureC)
    }
    fun release() { setEnabled(false) }
}
