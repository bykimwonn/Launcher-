package com.btsoftware.launcher.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import com.btsoftware.launcher.data.BatteryTelemetry
import com.btsoftware.launcher.data.PerfMetrics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BTSystemMonitor(context: Context) {
    private val context = context.applicationContext
    private val batteryMutable = MutableStateFlow(BatteryTelemetry())
    val battery: StateFlow<BatteryTelemetry> = batteryMutable.asStateFlow()
    private var receiver: BroadcastReceiver? = null
    @Volatile private var alarmEnabled = false
    @Volatile private var targetPercent = 85
    @Volatile private var targetAlertSent = false

    fun configureChargingAlarm(enabled: Boolean, target: Int) {
        alarmEnabled = enabled
        targetPercent = target.coerceIn(75, 100)
        if (!enabled) targetAlertSent = false
        else if (batteryMutable.value.charging && batteryMutable.value.percent >= targetPercent && !targetAlertSent) {
            targetAlertSent = true
            playChargeAlert(context)
        }
    }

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
                val telemetry = BatteryTelemetry(level * 100 / scale, currentUa / 1000,
                    intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0), intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f,
                    status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)
                batteryMutable.value = telemetry
                if (!telemetry.charging || telemetry.percent < targetPercent) targetAlertSent = false
                if (alarmEnabled && telemetry.charging && telemetry.percent >= targetPercent && !targetAlertSent) {
                    targetAlertSent = true
                    playChargeAlert(context)
                }
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }
    fun memoryMetrics(): PerfMetrics {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val info = android.app.ActivityManager.MemoryInfo(); manager.getMemoryInfo(info)
        val total = info.totalMem / (1024 * 1024); val available = info.availMem / (1024 * 1024)
        val thermal = runCatching {
            val raw = java.io.File("/sys/class/thermal/thermal_zone0/temp").readText().trim().toFloat()
            if (raw > 1000f) raw / 1000f else raw
        }.getOrDefault(batteryMutable.value.temperatureC)
        val cacheBytes = runCatching {
            (context.cacheDir.listFiles()?.sumOf { file -> if (file.isFile) file.length() else file.walkTopDown().filter { it.isFile }.sumOf { it.length() } } ?: 0L) +
                (context.externalCacheDir?.listFiles()?.sumOf { file -> if (file.isFile) file.length() else file.walkTopDown().filter { it.isFile }.sumOf { it.length() } } ?: 0L)
        }.getOrDefault(0L)
        return PerfMetrics((total - available).coerceAtLeast(0), total, batteryMutable.value.temperatureC, thermal, cacheBytes / (1024 * 1024))
    }
    fun release() { setEnabled(false) }

    @Suppress("DEPRECATION")
    private fun playChargeAlert(context: Context) {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) ringtone.streamType = AudioManager.STREAM_ALARM
            ringtone.play()
            Handler(Looper.getMainLooper()).postDelayed({ runCatching { ringtone.stop() } }, 5_000L)
        }
        runCatching {
            val vibrator = context.getSystemService(Vibrator::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 120, 250), -1))
            else vibrator.vibrate(longArrayOf(0, 250, 120, 250), -1)
        }
    }
}
