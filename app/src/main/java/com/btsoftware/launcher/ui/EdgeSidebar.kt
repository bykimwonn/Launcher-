package com.btsoftware.launcher.ui

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.provider.Settings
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
fun EdgeSidebar(
    modifier: Modifier = Modifier,
    onLock: () -> Unit,
    widthDp: Int = 220,
    leftEdge: Boolean = false,
    triggerWidthDp: Int = 4,
    triggerOpacity: Float = 0.4f
) {
    val context = LocalContext.current
    var torchOn by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    var calculatorOpen by remember { mutableStateOf(false) }
    var drag by remember { mutableFloatStateOf(0f) }
    val cameraPermission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) torchOn = setTorch(context, true)
    }
    val slide by animateFloatAsState(if (open) 1f else 0f, label = "sidebar-slide")
    val edge = if (leftEdge) Alignment.CenterStart else Alignment.CenterEnd
    val direction = if (leftEdge) -1f else 1f
    val corner = if (leftEdge) RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp) else RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
    Box(modifier.fillMaxSize()) {
        Column(Modifier.align(edge).width(widthDp.dp).graphicsLayer { translationX = direction * (1f - slide) * widthDp.dp.toPx() }
            .clip(corner).background(Color(0xE620212A)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { launchAssistant(context, false) }) { Text("✦  Gemini") }
            Text("Pinned apps", color = Color.LightGray)
            listOf("Phone", "Messages", "Camera", "BT Player").forEach { TextButton(onClick = { launchByLabel(context, it) }) { Text(it) } }
            HorizontalDivider()
            TextButton(onClick = {
                if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) torchOn = setTorch(context, !torchOn)
                else cameraPermission.launch(android.Manifest.permission.CAMERA)
            }) { Text(if (torchOn) "◉  Flashlight off" else "◉  Flashlight on") }
            TextButton(onClick = { runCatching { context.startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }) { Text("⌁  Internet") }
            TextButton(onClick = onLock) { Text("▣  Lock screen") }
            TextButton(onClick = { calculatorOpen = true }) { Text("⌗  Mini calculator") }
            TextButton(onClick = { launchAssistant(context, true) }) { Text("✧  Gemini Live") }
            TextButton(onClick = { open = false }) { Text("Close") }
        }
        Box(Modifier.align(edge).width(triggerWidthDp.dp).fillMaxHeight().pointerInput(leftEdge) {
            detectHorizontalDragGestures(onHorizontalDrag = { _, amount -> drag += amount }, onDragEnd = {
                if (if (leftEdge) drag > 20f else drag < -20f) open = true
                else if (if (leftEdge) drag < -20f else drag > 20f) open = false
                drag = 0f
            })
        }.background(Color(0xFF6188FF).copy(alpha = triggerOpacity.coerceIn(.1f, 1f)), RoundedCornerShape(8.dp)))
        if (calculatorOpen) QuickCalculatorDialog { calculatorOpen = false }
    }
}

fun launchAssistant(context: Context, voice: Boolean, query: String? = null) {
    val intent = Intent(if (voice) "android.intent.action.VOICE_ASSIST" else Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    query?.takeIf { it.isNotBlank() }?.let { intent.putExtra(android.app.SearchManager.QUERY, it).putExtra(Intent.EXTRA_TEXT, it) }
    if (runCatching { context.startActivity(intent); true }.getOrDefault(false)) return
    runCatching { context.startActivity(context.packageManager.getLaunchIntentForPackage("com.google.android.apps.bard")?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ?: return) }
}

private fun launchByLabel(context: Context, label: String) {
    @Suppress("DEPRECATION")
    val apps = context.packageManager.getInstalledApplications(0)
    val app = apps.firstOrNull { context.packageManager.getApplicationLabel(it).toString().contains(label, true) }
    app?.let { context.packageManager.getLaunchIntentForPackage(it.packageName)?.let { intent -> context.startActivity(intent) } }
}

private fun setTorch(context: Context, enabled: Boolean): Boolean {
    return runCatching {
        val camera = context.getSystemService(CameraManager::class.java)
        val id = camera.cameraIdList.firstOrNull { camera.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
            ?: return false
        camera.setTorchMode(id, enabled)
        true
    }.getOrDefault(false)
}

@Composable
private fun QuickCalculatorDialog(onDismiss: () -> Unit) {
    var expression by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("BT Calculator") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(expression, { expression = it }, label = { Text("Expression") }, singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                com.btsoftware.launcher.system.QuickMath.format(expression)?.let { Text("= $it", style = MaterialTheme.typography.headlineSmall) }
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } })
}
