package com.btsoftware.launcher.data

import androidx.compose.runtime.Immutable

@Immutable
data class AppInfo(val packageName: String, val label: String, val componentName: String)

@Immutable
data class FolderItem(val id: Long, val name: String, val packageNames: List<String>)

@Immutable
data class BatteryTelemetry(val percent: Int = 0, val currentMa: Int = 0, val voltageMv: Int = 0, val temperatureC: Float = 0f, val charging: Boolean = false) {
    val watts: Float get() = kotlin.math.abs(currentMa * voltageMv) / 1_000_000f
}

@Immutable
data class NetworkTelemetry(val wifi: Boolean = false, val cellular: Boolean = false, val internet: Boolean = false)

@Immutable
data class MediaTelemetry(
    val title: String = "",
    val artist: String = "",
    val packageName: String = "",
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val artwork: android.graphics.Bitmap? = null
)

@Immutable
data class PerfMetrics(val usedMemoryMb: Long = 0, val totalMemoryMb: Long = 0, val batteryTempC: Float = 0f, val thermalTempC: Float = 0f, val cacheMb: Long = 0) {
    val memoryPercent: Int get() = if (totalMemoryMb == 0L) 0 else (usedMemoryMb * 100 / totalMemoryMb).toInt().coerceIn(0, 100)
}

@Immutable
data class LauncherConfig(
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val islandEnabled: Boolean = true,
    val sidebarEnabled: Boolean = true,
    val batteryBarEnabled: Boolean = true,
    val chargingAlarmEnabled: Boolean = false,
    val targetCharge: Int = 85,
    val monitorEnabled: Boolean = true,
    val commandBarEnabled: Boolean = true,
    val lockScreenIslandEnabled: Boolean = true,
    val theme: String = "Tactile Glass HUD",
    val batteryIndicatorStyle: String = "Bold Numeric Pill",
    val sidebarOnLeft: Boolean = false,
    val sidebarWidthDp: Int = 220,
    val triggerWidthDp: Int = 4,
    val triggerOpacity: Float = 0.4f,
    val doubleTapToLock: Boolean = false,
    val drawerSensitivity: Int = 48,
    val autoMonochrome: Boolean = false,
    val globalOverlayEnabled: Boolean = false,
    val iconMask: String = "Squircle",
    val iconPackPackage: String = ""
)

@Immutable
data class ThemeTokens(val background: Long = 0xCC101116, val accent: Long = 0xFF9B8CFF, val surface: Long = 0xAA20212A)

@Immutable
data class NativeWidgetModel(val id: String, val title: String, val subtitle: String = "")
