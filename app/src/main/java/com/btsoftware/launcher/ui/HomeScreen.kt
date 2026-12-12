package com.btsoftware.launcher.ui

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.btsoftware.launcher.IconMemoryCache
import com.btsoftware.launcher.data.*
import com.btsoftware.launcher.data.AppPlacement
import com.btsoftware.launcher.system.AppSearch
import com.btsoftware.launcher.system.IconPackRepository
import com.btsoftware.launcher.system.QuickMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    apps: List<AppInfo>, battery: BatteryTelemetry, media: MediaTelemetry,
    widgetHost: com.btsoftware.launcher.system.BTAppWidgetHost, unreadCount: Int, network: NetworkTelemetry, callState: Int,
    config: LauncherConfig, metrics: PerfMetrics, onUpdate: (LauncherConfig) -> Unit,
    onBoost: () -> Unit, onLock: () -> Unit, onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit, onMediaPrevious: () -> Unit, onMediaSeek: (Long) -> Unit
) {
    var drawer by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var wallpaper by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var arranging by remember { mutableStateOf<AppInfo?>(null) }
    var placements by remember { mutableStateOf(emptyList<AppPlacement>()) }
    var drag by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val launcherDao = remember { BTLauncherDatabase.get(context).launcherDao() }
    val iconPackRepository = remember { IconPackRepository(context) }
    LaunchedEffect(apps) { placements = withContext(Dispatchers.IO) { launcherDao.placements() } }
    val placementMap = remember(placements) { placements.associateBy { it.packageName } }
    val homeApps = remember(apps, placements) {
        apps.sortedWith(compareBy<AppInfo>(
            { placementMap[it.packageName]?.page ?: Int.MAX_VALUE },
            { placementMap[it.packageName]?.cellY ?: Int.MAX_VALUE },
            { placementMap[it.packageName]?.cellX ?: Int.MAX_VALUE },
            { it.label.lowercase() }
        )).filterNot { placementMap[it.packageName]?.hidden == true }
            .map { app -> app.copy(label = placementMap[app.packageName]?.customLabel?.takeIf { it.isNotBlank() } ?: app.label) }
    }
    val filtered = remember(homeApps, search) { homeApps.filter { AppSearch.matches(it, search) } }
    val pageCapacity = (config.gridColumns * config.gridRows).coerceAtLeast(1)
    val pages = ((filtered.size + pageCapacity - 1) / pageCapacity).coerceAtLeast(1)
    val pager = rememberPagerState(pageCount = { pages + 2 })
    val clock by produceState(initialValue = "--:--") {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                kotlinx.coroutines.delay(15_000)
            }
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Transparent)
        .pointerInput(drawer, settings, wallpaper, config.drawerSensitivity) {
            detectVerticalDragGestures(onVerticalDrag = { _, amount -> drag += amount }, onDragEnd = {
                if (drag < -config.drawerSensitivity) drawer = true
                drag = 0f
            })
        }
        .pointerInput(config.doubleTapToLock) {
            if (config.doubleTapToLock) detectTapGestures(onDoubleTap = { onLock() })
        }) {
        Column(Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(clock, color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.width(8.dp))
                    repeat(minOf(4, unreadCount)) { Box(Modifier.padding(2.dp).size(5.dp).background(Color(0xFFBDB2FF), CircleShape)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(when {
                        !network.internet -> "○ Offline"
                        network.wifi -> "◉ Wi‑Fi"
                        network.cellular -> "▮ LTE"
                        else -> "● Online"
                    }, color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(8.dp))
                    if (config.batteryBarEnabled && config.batteryIndicatorStyle != "Hidden") {
                        when (config.batteryIndicatorStyle) {
                            "Ring Gauge" -> Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(progress = { battery.percent.coerceIn(0, 100) / 100f }, modifier = Modifier.fillMaxSize(), strokeWidth = 2.dp)
                                Text("${battery.percent}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                            "Minimalist Text" -> Text("${battery.percent}%${if (battery.charging) "⚡" else ""}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            else -> Surface(color = Color(0xAA24252C), shape = RoundedCornerShape(16.dp)) {
                                Text("${battery.percent}%${if (battery.charging) " ⚡" else ""}", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    TextButton(onClick = { settings = true }) { Text("⚙") }
                }
            }
            if (config.islandEnabled) BTIsland(activeMessage = when {
                callState == android.telephony.TelephonyManager.CALL_STATE_RINGING -> "Incoming call • open BT Phone to answer"
                callState == android.telephony.TelephonyManager.CALL_STATE_OFFHOOK -> "Call in progress"
                media.playing && media.title.isNotBlank() -> "♫ ${media.title} — ${media.artist}"
                config.chargingAlarmEnabled && battery.charging && battery.percent >= config.targetCharge -> "Target charge reached — unplug charger"
                battery.charging -> "Charging ${battery.percent}% • ${"%.1f".format(battery.watts)} W"
                battery.temperatureC >= 42f || metrics.thermalTempC >= 42f -> "Device warm • ${maxOf(battery.temperatureC, metrics.thermalTempC)}°C"
                metrics.cacheMb >= 100 -> "Launcher cache is ${metrics.cacheMb} MB • clean up"
                else -> null
            })
            HorizontalPager(state = pager, modifier = Modifier.weight(1f), beyondViewportPageCount = 1) { page ->
                if (page < pages) {
                    val pageApps = filtered.drop(page * pageCapacity).take(pageCapacity)
                    LazyVerticalGrid(columns = GridCells.Fixed(config.gridColumns), modifier = Modifier.fillMaxSize().padding(top = 14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(18.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(pageApps, key = { it.packageName }) { app ->
                            AppTile(app, config.iconMask, config.iconPackPackage, iconPackRepository,
                                onClick = { launchApp(context, app) }, onLongClick = { arranging = app })
                        }
                    }
                } else if (page == pages) {
                    Column(Modifier.fillMaxSize().padding(vertical = 12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FolderManager(apps, launcherDao) { app -> launchApp(context, app) }
                        BatteryWidget(battery, config.targetCharge)
                        PerformanceWidget(metrics, onBoost)
                        PlayerWidget(media, onMediaPlayPause, onMediaPrevious, onMediaNext, onMediaSeek)
                        PhoneSpeedDialWidget()
                        StudyWidget()
                    }
                } else AndroidWidgetShelf(widgetHost)
            }
            if (config.commandBarEnabled) {
                Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        placeholder = { Text("> Search apps, math, or ask Gemini…", maxLines = 1) }, singleLine = true,
                        shape = RoundedCornerShape(28.dp), trailingIcon = {
                            if (search.isNotBlank()) TextButton(onClick = {
                                val result = QuickMath.format(search)
                                if (result != null) {
                                    (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                                        .setPrimaryClip(android.content.ClipData.newPlainText("Result", result))
                                } else launchAssistant(context, false, search)
                            }) { Text(QuickMath.format(search)?.let { "= $it" } ?: "Ask") }
                        })
                    Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        listOf("Phone", "Messages", "WhatsApp", "Camera").forEach { label -> TextButton(onClick = { launchByLabel(context, label) }) { Text(label, color = Color.White, maxLines = 1) } }
                    }
                }
            }
        }
        if (config.sidebarEnabled) EdgeSidebar(Modifier.fillMaxSize(), onLock, config.sidebarWidthDp, config.sidebarOnLeft, config.triggerWidthDp, config.triggerOpacity)
        if (drawer) AppVaultDrawer(apps, { launchApp(context, it); drawer = false }, { drawer = false })
        if (settings) BTControlCenter(config, onUpdate, { settings = false }, { wallpaper = true; settings = false })
        if (wallpaper) WallpaperStudio { wallpaper = false }
        arranging?.let { app ->
            AppPlacementEditor(app, placementMap[app.packageName], onDismiss = { arranging = null }) { placement ->
                scope.launch {
                    placements = withContext(Dispatchers.IO) { launcherDao.removePlacement(placement.packageName); launcherDao.savePlacement(placement); launcherDao.placements() }
                    arranging = null
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(app: AppInfo, iconMask: String, iconPackPackage: String, iconPacks: IconPackRepository, onClick: () -> Unit, onLongClick: () -> Unit) {
    val context = LocalContext.current
    val iconShape = when (iconMask) {
        "Circle" -> CircleShape
        "Rounded Square" -> RoundedCornerShape(15.dp)
        "Teardrop" -> TeardropShape
        else -> RoundedCornerShape(26.dp)
    }
    val cacheKey = "$iconPackPackage:${app.packageName}"
    val iconSizePx = (52 * context.resources.displayMetrics.density).toInt().coerceAtLeast(48)
    val bitmap by produceState<Bitmap?>(initialValue = IconMemoryCache.get(cacheKey), key1 = cacheKey) {
        if (value == null) value = withContext(Dispatchers.IO) {
            val packed = iconPacks.iconBitmap(iconPackPackage, app, iconSizePx)
            (packed ?: runCatching { context.packageManager.getApplicationIcon(app.packageName).toBitmap(iconSizePx, iconSizePx) }.getOrNull())
                ?.also { IconMemoryCache.put(cacheKey, it) }
        }
    }
    Column(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (bitmap != null) Image(bitmap!!.asImageBitmap(), contentDescription = app.label, modifier = Modifier.size(52.dp).clip(iconShape))
        else Box(Modifier.size(52.dp).clip(iconShape).background(Color(0xAA353640)), contentAlignment = Alignment.Center) { Text(app.label.take(1).uppercase(), color = Color.White, style = MaterialTheme.typography.titleLarge) }
        Spacer(Modifier.height(4.dp))
        Text(app.label, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

private fun launchApp(context: android.content.Context, app: AppInfo) {
    runCatching { launchAfterUnlock(context, Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(app.packageName, android.content.ComponentName.unflattenFromString(app.componentName)!!.className)) }
}

private fun launchAfterUnlock(context: android.content.Context, intent: Intent) {
    val keyguard = context.getSystemService(android.app.KeyguardManager::class.java)
    if (context is android.app.Activity && keyguard.isKeyguardLocked) {
        keyguard.requestDismissKeyguard(context, object : android.app.KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() { runCatching { context.startActivity(intent) } }
        })
    } else context.startActivity(intent)
}

private fun launchByLabel(context: android.content.Context, label: String) {
    @Suppress("DEPRECATION")
    context.packageManager.getInstalledApplications(0).firstOrNull { context.packageManager.getApplicationLabel(it).toString().contains(label, true) }
        ?.let { context.packageManager.getLaunchIntentForPackage(it.packageName)?.let { launchAfterUnlock(context, it) } }
}

private val TeardropShape = GenericShape { size, _ ->
    moveTo(size.width * .5f, 0f)
    cubicTo(size.width * .82f, 0f, size.width, size.height * .18f, size.width, size.height * .5f)
    cubicTo(size.width, size.height * .82f, size.width * .78f, size.height, size.width * .5f, size.height)
    cubicTo(size.width * .22f, size.height, 0f, size.height * .82f, 0f, size.height * .5f)
    cubicTo(0f, size.height * .18f, size.width * .18f, 0f, size.width * .5f, 0f)
    close()
}
