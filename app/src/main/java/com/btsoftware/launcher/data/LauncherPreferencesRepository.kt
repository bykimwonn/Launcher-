package com.btsoftware.launcher.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore by preferencesDataStore(name = "bt_launcher")

class LauncherPreferencesRepository(private val context: Context) {
    private object Keys {
        val columns = intPreferencesKey("grid_columns")
        val rows = intPreferencesKey("grid_rows")
        val island = booleanPreferencesKey("island_enabled")
        val sidebar = booleanPreferencesKey("sidebar_enabled")
        val battery = booleanPreferencesKey("battery_enabled")
        val alarm = booleanPreferencesKey("charging_alarm")
        val target = intPreferencesKey("charge_target")
        val monitor = booleanPreferencesKey("monitor_enabled")
        val command = booleanPreferencesKey("command_bar")
        val lockIsland = booleanPreferencesKey("lock_island")
        val theme = stringPreferencesKey("theme")
        val batteryStyle = stringPreferencesKey("battery_style")
        val sidebarLeft = booleanPreferencesKey("sidebar_left")
        val sidebarWidth = intPreferencesKey("sidebar_width")
        val triggerWidth = intPreferencesKey("trigger_width")
        val triggerOpacity = floatPreferencesKey("trigger_opacity")
        val doubleTapLock = booleanPreferencesKey("double_tap_lock")
        val drawerSensitivity = intPreferencesKey("drawer_sensitivity")
        val autoMonochrome = booleanPreferencesKey("auto_monochrome")
        val globalOverlay = booleanPreferencesKey("global_overlay")
        val iconMask = stringPreferencesKey("icon_mask")
        val iconPack = stringPreferencesKey("icon_pack")
    }
    val config: Flow<LauncherConfig> = context.launcherDataStore.data.map { p ->
        LauncherConfig(p[Keys.columns] ?: 4, p[Keys.rows] ?: 5, p[Keys.island] ?: true,
            p[Keys.sidebar] ?: true, p[Keys.battery] ?: true, p[Keys.alarm] ?: false,
            p[Keys.target] ?: 85, p[Keys.monitor] ?: true, p[Keys.command] ?: true,
            p[Keys.lockIsland] ?: true, p[Keys.theme] ?: "Tactile Glass HUD",
            p[Keys.batteryStyle] ?: "Bold Numeric Pill", p[Keys.sidebarLeft] ?: false,
            p[Keys.sidebarWidth] ?: 220, p[Keys.triggerWidth] ?: 4, p[Keys.triggerOpacity] ?: 0.4f,
            p[Keys.doubleTapLock] ?: false, p[Keys.drawerSensitivity] ?: 48, p[Keys.autoMonochrome] ?: false,
            p[Keys.globalOverlay] ?: false, p[Keys.iconMask] ?: "Squircle", p[Keys.iconPack] ?: "")
    }
    suspend fun update(transform: (LauncherConfig) -> LauncherConfig) {
        context.launcherDataStore.edit { p ->
            val old = LauncherConfig(p[Keys.columns] ?: 4, p[Keys.rows] ?: 5, p[Keys.island] ?: true,
                p[Keys.sidebar] ?: true, p[Keys.battery] ?: true, p[Keys.alarm] ?: false,
                p[Keys.target] ?: 85, p[Keys.monitor] ?: true, p[Keys.command] ?: true,
                p[Keys.lockIsland] ?: true, p[Keys.theme] ?: "Tactile Glass HUD",
                p[Keys.batteryStyle] ?: "Bold Numeric Pill", p[Keys.sidebarLeft] ?: false,
                p[Keys.sidebarWidth] ?: 220, p[Keys.triggerWidth] ?: 4, p[Keys.triggerOpacity] ?: 0.4f,
                p[Keys.doubleTapLock] ?: false, p[Keys.drawerSensitivity] ?: 48, p[Keys.autoMonochrome] ?: false,
                p[Keys.globalOverlay] ?: false, p[Keys.iconMask] ?: "Squircle", p[Keys.iconPack] ?: "")
            val n = transform(old)
            p[Keys.columns] = n.gridColumns.coerceIn(4, 5); p[Keys.rows] = n.gridRows.coerceIn(5, 6)
            p[Keys.island] = n.islandEnabled; p[Keys.sidebar] = n.sidebarEnabled
            p[Keys.battery] = n.batteryBarEnabled; p[Keys.alarm] = n.chargingAlarmEnabled
            p[Keys.target] = n.targetCharge.coerceIn(75, 100); p[Keys.monitor] = n.monitorEnabled
            p[Keys.command] = n.commandBarEnabled; p[Keys.lockIsland] = n.lockScreenIslandEnabled
            p[Keys.theme] = n.theme; p[Keys.batteryStyle] = n.batteryIndicatorStyle
            p[Keys.sidebarLeft] = n.sidebarOnLeft; p[Keys.sidebarWidth] = n.sidebarWidthDp.coerceIn(180, 300)
            p[Keys.triggerWidth] = n.triggerWidthDp.coerceIn(2, 12); p[Keys.triggerOpacity] = n.triggerOpacity.coerceIn(0.1f, 1f)
            p[Keys.doubleTapLock] = n.doubleTapToLock; p[Keys.drawerSensitivity] = n.drawerSensitivity.coerceIn(16, 120)
            p[Keys.autoMonochrome] = n.autoMonochrome; p[Keys.globalOverlay] = n.globalOverlayEnabled
            p[Keys.iconMask] = n.iconMask; p[Keys.iconPack] = n.iconPackPackage
        }
    }
}
