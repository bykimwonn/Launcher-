package com.btsoftware.launcher.ui

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.btsoftware.launcher.IconMemoryCache
import com.btsoftware.launcher.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    apps: List<AppInfo>, battery: BatteryTelemetry, config: LauncherConfig,
    metrics: PerfMetrics, onUpdate: (LauncherConfig) -> Unit, onBoost: () -> Unit, onLock: () -> Unit
) {
    var drawer by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var wallpaper by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var drag by remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val filtered = remember(apps, search) { if (search.isBlank()) apps else apps.filter { it.label.contains(search, true) || it.packageName.contains(search, true) } }
    val pages = ((filtered.size + 19) / 20).coerceAtLeast(1)
    val pager = rememberPagerState(pageCount = { pages + 1 })
    val clock by produceState(initialValue = "--:--") {
        while (true) { value = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")); kotlinx.coroutines.delay(15_000) }
    }
    Box(Modifier.fillMaxSize().background(Color.Transparent).pointerInput(drawer, settings, wallpaper) {
        detectVerticalDragGestures(onVerticalDrag = { _, amount -> drag += amount }, onDragEnd = { if (drag < -48f) drawer = true; drag = 0f })
    }) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing.only(androidx.compose.foundation.layout.WindowInsetsSides.Top)).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(clock, color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.width(8.dp)); repeat(minOf(3, apps.size % 4)) { Box(Modifier.padding(2.dp).size(5.dp).background(Color(0xFFBDB2FF), CircleShape)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("●  ▰", color = Color.White)
                    if (config.batteryBarEnabled) Text("  ${battery.percent}%${if (battery.charging) " ⚡" else ""}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { settings = true }) { Text("⚙") }
                }
            }
            if (config.islandEnabled) BTIsland(activeMessage = when {
                battery.charging && battery.percent >= config.targetCharge -> "Target charge reached — unplug charger"
                battery.charging -> "Charging ${battery.percent}% • ${"%.1f".format(battery.watts)} W"
                battery.temperatureC >= 42f -> "Battery warm • ${battery.temperatureC}°C"
                else -> null
            })
            HorizontalPager(state = pager, modifier = Modifier.weight(1f), beyondViewportPageCount = 1) { page ->
                if (page < pages) {
                    val pageApps = filtered.drop(page * 20).take(20)
                    LazyVerticalGrid(columns = GridCells.Fixed(config.gridColumns), modifier = Modifier.fillMaxSize().padding(top = 14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(18.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(pageApps, key = { it.packageName }) { app ->
                            AppTile(app) { launchApp(context, app) }
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BatteryWidget(battery, config.targetCharge)
                        PerformanceWidget(metrics, onBoost)
                        PlayerWidget()
                        StudyWidget()
                    }
                }
            }
            if (config.commandBarEnabled) {
                Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        placeholder = { Text("> Search apps, math, or ask Gemini…", maxLines = 1) }, singleLine = true,
                        shape = RoundedCornerShape(28.dp), trailingIcon = {
                            if (search.isNotBlank()) TextButton(onClick = { evaluateMath(search)?.let { android.content.ClipData.newPlainText("Result", it).also { clip -> (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(clip) } } }) { Text(evaluateMath(search)?.let { "= $it" } ?: "Search") }
                        })
                    Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        listOf("Phone", "Messages", "WhatsApp", "Camera").forEach { label -> TextButton(onClick = { launchByLabel(context, label) }) { Text(label, color = Color.White, maxLines = 1) } }
                    }
                }
            }
        }
        if (config.sidebarEnabled) EdgeSidebar(Modifier.fillMaxSize(), onLock)
        if (drawer) AppVaultDrawer(apps, { launchApp(context, it); drawer = false }, { drawer = false })
        if (settings) BTControlCenter(config, onUpdate, { settings = false }, { wallpaper = true; settings = false })
        if (wallpaper) WallpaperStudio { wallpaper = false }
    }
}

@Composable
private fun AppTile(app: AppInfo, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = IconMemoryCache.get(app.packageName), key1 = app.packageName) {
        if (value == null) value = withContext(Dispatchers.IO) {
            runCatching {
                val icon = context.packageManager.getApplicationIcon(app.packageName)
                val decoded = icon.toBitmap(112, 112)
                IconMemoryCache.put(app.packageName, decoded)
                decoded
            }.getOrNull()
        }
    }
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (bitmap != null) Image(bitmap!!.asImageBitmap(), contentDescription = app.label, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(15.dp)))
        else Box(Modifier.size(52.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xAA353640)), contentAlignment = Alignment.Center) { Text(app.label.take(1).uppercase(), color = Color.White, style = MaterialTheme.typography.titleLarge) }
        Spacer(Modifier.height(4.dp)); Text(app.label, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

private fun launchApp(context: android.content.Context, app: AppInfo) {
    runCatching { context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(app.packageName, android.content.ComponentName.unflattenFromString(app.componentName)!!.className)) }
}

private fun launchByLabel(context: android.content.Context, label: String) {
    @Suppress("DEPRECATION")
    context.packageManager.getInstalledApplications(0).firstOrNull { context.packageManager.getApplicationLabel(it).toString().contains(label, true) }
        ?.let { context.packageManager.getLaunchIntentForPackage(it.packageName)?.let(context::startActivity) }
}

private fun evaluateMath(input: String): String? {
    val match = Regex("^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([+*/-])\\s*(-?\\d+(?:\\.\\d+)?)\\s*$").matchEntire(input) ?: return null
    val a = match.groupValues[1].toDoubleOrNull() ?: return null; val b = match.groupValues[3].toDoubleOrNull() ?: return null
    val result = when (match.groupValues[2]) { "+" -> a + b; "-" -> a - b; "*" -> a * b; "/" -> if (b == 0.0) return null else a / b; else -> return null }
    return if (result.isFinite()) result.toString().removeSuffix(".0") else null
}
