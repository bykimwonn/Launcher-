package com.btsoftware.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.btsoftware.launcher.data.LauncherPreferencesRepository
import com.btsoftware.launcher.system.AppRepository
import com.btsoftware.launcher.system.BTSystemMonitor
import com.btsoftware.launcher.system.BTMediaController
import com.btsoftware.launcher.system.BTAppWidgetHost
import com.btsoftware.launcher.system.NetworkMonitor
import com.btsoftware.launcher.system.BTCallMonitor
import com.btsoftware.launcher.ui.HomeScreen
import com.btsoftware.launcher.service.BTNotificationService
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    private lateinit var appRepository: AppRepository
    private lateinit var monitor: BTSystemMonitor
    private lateinit var mediaController: BTMediaController
    private lateinit var widgetHost: BTAppWidgetHost
    private lateinit var networkMonitor: NetworkMonitor
    private lateinit var callMonitor: BTCallMonitor
    private lateinit var preferences: LauncherPreferencesRepository
    @Volatile private var monitorFeatureEnabled = true
    @Volatile private var alarmFeatureEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.statusBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        appRepository = AppRepository(this)
        monitor = BTSystemMonitor(this)
        mediaController = BTMediaController(this)
        widgetHost = BTAppWidgetHost(this)
        networkMonitor = NetworkMonitor(this)
        callMonitor = BTCallMonitor(this)
        preferences = LauncherPreferencesRepository(this)
        setContent {
            val config by preferences.config.collectAsState(initial = com.btsoftware.launcher.data.LauncherConfig())
            LaunchedEffect(config.globalOverlayEnabled) {
                if (config.globalOverlayEnabled && android.provider.Settings.canDrawOverlays(this@MainActivity)) com.btsoftware.launcher.service.EdgeOverlayService.start(this@MainActivity)
                else if (!config.globalOverlayEnabled) com.btsoftware.launcher.service.EdgeOverlayService.stop(this@MainActivity)
            }
            LaunchedEffect(config.monitorEnabled, config.chargingAlarmEnabled, config.targetCharge) {
                monitorFeatureEnabled = config.monitorEnabled
                alarmFeatureEnabled = config.chargingAlarmEnabled
                monitor.configureChargingAlarm(config.chargingAlarmEnabled, config.targetCharge)
                monitor.setEnabled((config.monitorEnabled && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) || config.chargingAlarmEnabled)
            }
            val apps by appRepository.apps.collectAsState()
            val battery by monitor.battery.collectAsState()
            val media by mediaController.media.collectAsState()
            val unreadCount by BTNotificationService.unreadCount.collectAsState()
            val network by networkMonitor.network.collectAsState()
            val callState by callMonitor.callState.collectAsState()
            val metrics by produceState(initialValue = monitor.memoryMetrics(), key1 = config.monitorEnabled) {
                if (config.monitorEnabled) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) { value = withContext(Dispatchers.IO) { monitor.memoryMetrics() }; delay(10_000) }
                }
            }
            val minuteOfDay by produceState(initialValue = java.time.LocalTime.now().let { it.hour * 60 + it.minute }) {
                lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) { val time = java.time.LocalTime.now(); value = time.hour * 60 + time.minute; delay(60_000) }
                }
            }
            val activeTheme = if (config.autoMonochrome && minuteOfDay in 180..330) "Monochrome Study Focus" else config.theme
            val colors = when (activeTheme) {
                "AMOLED Stealth" -> darkColorScheme(primary = Color.White, secondary = Color.LightGray, background = Color.Black, surface = Color(0xFF080808), onSurface = Color.White)
                "Cyber Dev Terminal" -> darkColorScheme(primary = Color(0xFF7CFFB2), secondary = Color(0xFF39D6C0), background = Color(0xFF06100C), surface = Color(0xFF0B1A12), onSurface = Color(0xFFE0FFE9))
                "Monochrome Study Focus" -> darkColorScheme(primary = Color(0xFFE0E0E0), secondary = Color(0xFFBDBDBD), background = Color(0xFF111111), surface = Color(0xFF222222), onSurface = Color.White)
                "Material You Dynamic" -> if (android.os.Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(this@MainActivity) else darkColorScheme(primary = Color(0xFFBDB2FF), secondary = Color(0xFF8CCBFF), background = Color(0xAA101116), surface = Color(0xDD20212A), onSurface = Color.White)
                else -> darkColorScheme(primary = Color(0xFFBDB2FF), secondary = Color(0xFF8CCBFF), background = Color(0xAA101116), surface = Color(0xDD20212A), onSurface = Color.White)
            }
            MaterialTheme(colorScheme = colors) {
                HomeScreen(apps, battery, media, widgetHost, unreadCount, network, callState, config, metrics, { transform ->
                    lifecycleScope.launch { preferences.update { transform } }
                }, onBoost = {
                    lifecycleScope.launch {
                        val freed = withContext(Dispatchers.IO) { com.btsoftware.launcher.system.BTShieldManager(this@MainActivity).clearInternalCache() / (1024 * 1024) }
                        android.widget.Toast.makeText(this@MainActivity, "Freed $freed MB • BT Apps Protected", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }, onLock = { com.btsoftware.launcher.service.BTLauncherAccessibilityService.active?.lockScreen() },
                    onMediaPlayPause = mediaController::playPause, onMediaNext = mediaController::next, onMediaPrevious = mediaController::previous, onMediaSeek = mediaController::seek)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::monitor.isInitialized) monitor.setEnabled(monitorFeatureEnabled || alarmFeatureEnabled)
        if (::networkMonitor.isInitialized) networkMonitor.start()
        if (::callMonitor.isInitialized) callMonitor.start()
        if (::mediaController.isInitialized) mediaController.start()
        if (::widgetHost.isInitialized) runCatching { widgetHost.startListening() }
        if (::preferences.isInitialized) lifecycleScope.launch {
            val enabled = preferences.config.first().globalOverlayEnabled
            if (enabled && android.provider.Settings.canDrawOverlays(this@MainActivity)) com.btsoftware.launcher.service.EdgeOverlayService.start(this@MainActivity)
            else if (!enabled) com.btsoftware.launcher.service.EdgeOverlayService.stop(this@MainActivity)
        }
    }
    override fun onResume() { super.onResume(); if (::callMonitor.isInitialized) callMonitor.start() }
    override fun onStop() { if (::monitor.isInitialized) monitor.setEnabled(alarmFeatureEnabled); if (::networkMonitor.isInitialized) networkMonitor.stop(); if (::callMonitor.isInitialized) callMonitor.stop(); if (::mediaController.isInitialized) mediaController.stop(); if (::widgetHost.isInitialized) runCatching { widgetHost.stopListening() }; super.onStop() }
    override fun onDestroy() { if (::appRepository.isInitialized) appRepository.close(); super.onDestroy() }
}
