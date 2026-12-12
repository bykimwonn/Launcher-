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
import com.btsoftware.launcher.ui.HomeScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var appRepository: AppRepository
    private lateinit var monitor: BTSystemMonitor
    private lateinit var preferences: LauncherPreferencesRepository
    @Volatile private var monitorFeatureEnabled = true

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
        preferences = LauncherPreferencesRepository(this)
        setContent {
            val config by preferences.config.collectAsState(initial = com.btsoftware.launcher.data.LauncherConfig())
            LaunchedEffect(config.monitorEnabled) {
                monitorFeatureEnabled = config.monitorEnabled
                monitor.setEnabled(config.monitorEnabled && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
            }
            val apps by appRepository.apps.collectAsState()
            val battery by monitor.battery.collectAsState()
            val metrics by produceState(initialValue = monitor.memoryMetrics(), key1 = config.monitorEnabled) {
                if (config.monitorEnabled) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) { value = monitor.memoryMetrics(); delay(10_000) }
                }
            }
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFBDB2FF), secondary = Color(0xFF8CCBFF),
                background = Color(0xAA101116), surface = Color(0xDD20212A), onSurface = Color.White
            )) {
                HomeScreen(apps, battery, config, metrics, { transform ->
                    lifecycleScope.launch { preferences.update { transform } }
                }, onBoost = {
                    val freed = com.btsoftware.launcher.system.BTShieldManager(this).clearInternalCache() / (1024 * 1024)
                    android.widget.Toast.makeText(this, "Freed $freed MB • BT Apps Protected", android.widget.Toast.LENGTH_SHORT).show()
                }, onLock = { com.btsoftware.launcher.service.BTLauncherAccessibilityService.active?.lockScreen() })
            }
        }
    }

    override fun onStart() { super.onStart(); if (::monitor.isInitialized) monitor.setEnabled(monitorFeatureEnabled) }
    override fun onStop() { if (::monitor.isInitialized) monitor.setEnabled(false); super.onStop() }
    override fun onDestroy() { if (::appRepository.isInitialized) appRepository.close(); super.onDestroy() }
}
