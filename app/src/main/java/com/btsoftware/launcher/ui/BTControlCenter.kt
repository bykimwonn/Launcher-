package com.btsoftware.launcher.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.btsoftware.launcher.data.LauncherConfig

@Composable
fun BTControlCenter(config: LauncherConfig, update: (LauncherConfig) -> Unit, onClose: () -> Unit, onWallpaper: () -> Unit) {
    val tabs = listOf("Modules", "Sidebar & Gestures", "Themes & Wallpaper", "BT Shield & Cleaner")
    var selected by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background.copy(alpha = .97f)) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("BT Control Center", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onClose) { Text("Close") }
            }
            ScrollableTabRow(selectedTabIndex = selected, edgePadding = 0.dp) { tabs.forEachIndexed { i, title -> Tab(i == selected, { selected = i }, text = { Text(title) }) } }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (selected) {
                    0 -> {
                        ToggleRow("BT Island", config.islandEnabled) { update(config.copy(islandEnabled = it)) }
                        ToggleRow("Edge Sidebar", config.sidebarEnabled) { update(config.copy(sidebarEnabled = it)) }
                        ToggleRow("Custom Battery Bar", config.batteryBarEnabled) { update(config.copy(batteryBarEnabled = it)) }
                        ToggleRow("Smart Charging Alarm", config.chargingAlarmEnabled) { update(config.copy(chargingAlarmEnabled = it)) }
                        Text("Target charge: ${config.targetCharge}%")
                        Slider(config.targetCharge.toFloat(), { update(config.copy(targetCharge = it.toInt().coerceIn(75, 100))) }, valueRange = 75f..100f)
                        ToggleRow("Thermal / Performance Monitor", config.monitorEnabled) { update(config.copy(monitorEnabled = it)) }
                        ToggleRow("Bottom Command Bar", config.commandBarEnabled) { update(config.copy(commandBarEnabled = it)) }
                        ToggleRow("Lock-screen Island", config.lockScreenIslandEnabled) { update(config.copy(lockScreenIslandEnabled = it)) }
                    }
                    1 -> {
                        Text("Swipe inward from the right edge to open the sidebar.")
                        ToggleRow("Right-hand edge", true) { }
                        Text("Trigger width: 4 dp"); Slider(4f, {}, valueRange = 2f..12f)
                        Text("Trigger opacity"); Slider(.4f, {}, valueRange = .1f..1f)
                        ToggleRow("Double-tap to lock (requires Accessibility access)", false) { }
                        Text("Pinned apps are discovered from installed launchable apps.")
                    }
                    2 -> {
                        val themes = listOf("Tactile Glass HUD", "AMOLED Stealth", "Cyber Dev Terminal", "Material You Dynamic", "Monochrome Study Focus")
                        themes.forEach { theme -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(theme); RadioButton(config.theme == theme, { update(config.copy(theme = theme)) }) } }
                        ToggleRow("Auto-monochrome schedule (03:00–05:30)", false) { }
                        Button(onClick = onWallpaper, Modifier.fillMaxWidth()) { Text("Open Perfect-Fit Wallpaper Studio") }
                    }
                    else -> {
                        Text("BT Shield automatically protects com.btsoftware packages and apps whose labels contain BT.")
                        Text("Protected BT packages are never included in the one-tap cleanup.")
                        Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) } }) { Text("App permissions & battery settings") }
                        Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }) { Text("Notification access") }
                        Text("Cleanup is limited to this launcher's own cache. Android restricts clearing other apps' data.")
                    }
                }
                if (selected == 0 || selected == 1) {
                    if (android.os.Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)) {
                        HorizontalDivider(); Text("HyperOS Optimization & Permissions", style = MaterialTheme.typography.titleMedium)
                        HyperButton("Default Home App") { Intent(Settings.ACTION_HOME_SETTINGS) }
                        HyperButton("Battery optimization") { Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")) }
                        HyperButton("Display over other apps") { Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")) }
                        HyperButton("Notification access") { Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }
                        HyperButton("Xiaomi other permissions") { Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("packageName", context.packageName) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(title, Modifier.weight(1f).padding(top = 12.dp)); Switch(checked, change) }
}

@Composable
private fun HyperButton(title: String, intent: () -> Intent) {
    val context = LocalContext.current
    OutlinedButton(onClick = { runCatching { context.startActivity(intent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }, Modifier.fillMaxWidth()) { Text(title) }
}
