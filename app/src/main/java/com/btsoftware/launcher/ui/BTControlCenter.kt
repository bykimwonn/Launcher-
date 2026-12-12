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
import com.btsoftware.launcher.system.IconPackRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BTControlCenter(config: LauncherConfig, update: (LauncherConfig) -> Unit, onClose: () -> Unit, onWallpaper: () -> Unit) {
    val tabs = listOf("Modules", "Sidebar & Gestures", "Themes & Wallpaper", "BT Shield & Cleaner")
    var selected by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val phonePermission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    val iconPackRepository = remember { IconPackRepository(context) }
    var iconPacks by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    LaunchedEffect(selected) { if (selected == 2) iconPacks = withContext(Dispatchers.IO) { iconPackRepository.findInstalledPacks() } }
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
                        Text("Home grid", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(4 to 5, 4 to 6, 5 to 6).forEach { (columns, rows) ->
                                OutlinedButton(onClick = { update(config.copy(gridColumns = columns, gridRows = rows)) }) { Text("${columns}×$rows") }
                            }
                        }
                        Text("Battery indicator", style = MaterialTheme.typography.titleMedium)
                        listOf("Bold Numeric Pill", "Ring Gauge", "Minimalist Text", "Hidden").forEach { style ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(style, Modifier.padding(top = 12.dp)); RadioButton(config.batteryIndicatorStyle == style, { update(config.copy(batteryIndicatorStyle = style)) })
                            }
                        }
                        Text("App icon mask", style = MaterialTheme.typography.titleMedium)
                        listOf("Squircle", "Circle", "Rounded Square", "Teardrop").forEach { mask ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(mask, Modifier.padding(top = 12.dp)); RadioButton(config.iconMask == mask, { update(config.copy(iconMask = mask)) })
                            }
                        }
                        Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } }, modifier = Modifier.fillMaxWidth()) { Text("Choose default Home app") }
                    }
                    1 -> {
                        Text("Swipe inward from the right edge to open the sidebar.")
                        ToggleRow("Right-hand edge", !config.sidebarOnLeft) { update(config.copy(sidebarOnLeft = !it)) }
                        Text("Sidebar width: ${config.sidebarWidthDp} dp"); Slider(config.sidebarWidthDp.toFloat(), { update(config.copy(sidebarWidthDp = it.toInt())) }, valueRange = 180f..300f)
                        Text("Trigger width: ${config.triggerWidthDp} dp"); Slider(config.triggerWidthDp.toFloat(), { update(config.copy(triggerWidthDp = it.toInt())) }, valueRange = 2f..12f)
                        Text("Trigger opacity: ${(config.triggerOpacity * 100).toInt()}%"); Slider(config.triggerOpacity, { update(config.copy(triggerOpacity = it)) }, valueRange = .1f..1f)
                        ToggleRow("Double-tap to lock (requires Accessibility access)", config.doubleTapToLock) { update(config.copy(doubleTapToLock = it)) }
                        Text("App drawer swipe sensitivity: ${config.drawerSensitivity}"); Slider(config.drawerSensitivity.toFloat(), { update(config.copy(drawerSensitivity = it.toInt())) }, valueRange = 16f..120f)
                        ToggleRow("Show sidebar over other apps (requires overlay permission)", config.globalOverlayEnabled) { enabled ->
                            update(config.copy(globalOverlayEnabled = enabled))
                            if (enabled && !Settings.canDrawOverlays(context)) {
                                runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))) }
                            } else if (!enabled) com.btsoftware.launcher.service.EdgeOverlayService.stop(context)
                            else com.btsoftware.launcher.service.EdgeOverlayService.start(context)
                        }
                        Text("Pinned apps are discovered from installed launchable apps.")
                    }
                    2 -> {
                        val themes = listOf("Tactile Glass HUD", "AMOLED Stealth", "Cyber Dev Terminal", "Material You Dynamic", "Monochrome Study Focus")
                        themes.forEach { theme -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(theme); RadioButton(config.theme == theme, { update(config.copy(theme = theme)) }) } }
                        Text("Icon packs (appfilter.xml)", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("System icons"); RadioButton(config.iconPackPackage.isBlank(), { update(config.copy(iconPackPackage = "")) }) }
                        iconPacks.forEach { (packageName, label) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(label, Modifier.weight(1f).padding(top = 12.dp), maxLines = 1)
                                RadioButton(config.iconPackPackage == packageName, { update(config.copy(iconPackPackage = packageName)) })
                            }
                        }
                        ToggleRow("Auto-monochrome schedule (03:00–05:30)", config.autoMonochrome) { update(config.copy(autoMonochrome = it)) }
                        Button(onClick = onWallpaper, Modifier.fillMaxWidth()) { Text("Open Perfect-Fit Wallpaper Studio") }
                    }
                    else -> {
                        BTShieldPanel()
                        Button(onClick = {
                            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_PHONE_STATE) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                android.widget.Toast.makeText(context, "Call state monitoring enabled", android.widget.Toast.LENGTH_SHORT).show()
                            } else phonePermission.launch(android.Manifest.permission.READ_PHONE_STATE)
                        }, modifier = Modifier.fillMaxWidth()) { Text("Enable incoming-call status") }
                        Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) } }) { Text("App permissions & battery settings") }
                        Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }) { Text("Notification access") }
                        Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }) { Text("Accessibility shortcuts") }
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
