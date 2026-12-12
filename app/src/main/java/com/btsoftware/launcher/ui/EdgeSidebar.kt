package com.btsoftware.launcher.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.hardware.camera2.CameraManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun EdgeSidebar(modifier: Modifier = Modifier, onLock: () -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var drag by remember { mutableFloatStateOf(0f) }
    val slide by animateFloatAsState(if (open) 1f else 0f, label = "sidebar-slide")
    Box(modifier.fillMaxSize()) {
        Column(Modifier.align(Alignment.CenterEnd).width(220.dp).graphicsLayer { translationX = (1f - slide) * 220.dp.toPx() }
            .clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)).background(Color(0xE620212A)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { launchAssistant(context, false) }) { Text("✦  Gemini") }
            Text("Pinned apps", color = Color.LightGray)
            listOf("Phone", "Messages", "Camera", "BT Player").forEach { TextButton(onClick = { launchByLabel(context, it) }) { Text(it) } }
            HorizontalDivider()
            TextButton(onClick = { toggleTorch(context) }) { Text("◉  Flashlight") }
            TextButton(onClick = { runCatching { context.startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }) { Text("⌁  Internet") }
            TextButton(onClick = onLock) { Text("▣  Lock screen") }
            TextButton(onClick = { open = false }) { Text("Close") }
        }
        Box(Modifier.align(Alignment.CenterEnd).width(14.dp).fillMaxHeight().pointerInput(Unit) {
            detectHorizontalDragGestures(onHorizontalDrag = { _, amount -> drag += amount }, onDragEnd = {
                if (drag < -20f) open = true else if (drag > 20f) open = false
                drag = 0f
            })
        }.background(Color(0x663F8CFF), RoundedCornerShape(8.dp)))
    }
}

fun launchAssistant(context: Context, voice: Boolean) {
    val intent = Intent(if (voice) "android.intent.action.VOICE_ASSIST" else Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(intent); true }.getOrDefault(false)) return
    runCatching { context.startActivity(context.packageManager.getLaunchIntentForPackage("com.google.android.apps.bard")?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ?: return) }
}

private fun launchByLabel(context: Context, label: String) {
    @Suppress("DEPRECATION")
    val apps = context.packageManager.getInstalledApplications(0)
    val app = apps.firstOrNull { context.packageManager.getApplicationLabel(it).toString().contains(label, true) }
    app?.let { context.packageManager.getLaunchIntentForPackage(it.packageName)?.let { intent -> context.startActivity(intent) } }
}

private fun toggleTorch(context: Context) {
    runCatching {
        val camera = context.getSystemService(CameraManager::class.java)
        val id = camera.cameraIdList.firstOrNull { camera.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        id?.let { camera.setTorchMode(it, true) }
    }
}
