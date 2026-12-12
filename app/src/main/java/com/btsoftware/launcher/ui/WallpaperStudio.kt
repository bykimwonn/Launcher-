package com.btsoftware.launcher.ui

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

@Composable
fun WallpaperStudio(onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<android.net.Uri?>(null) }
    var dim by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("Choose an image to preview and apply it as your wallpaper.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selected = it }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background.copy(alpha = .98f)) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Perfect-Fit Wallpaper", style = MaterialTheme.typography.headlineSmall); TextButton(onClick = onClose) { Text("Close") } }
            Button(onClick = { picker.launch("image/*") }) { Text("Choose image") }
            selected?.let { uri ->
                val preview = remember(uri) {
                    runCatching { context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
                }
                preview?.let { Image(it.asImageBitmap(), contentDescription = "Wallpaper preview", modifier = Modifier.fillMaxWidth().weight(1f)) }
            }
            Text("Dim overlay: ${dim.toInt()}%"); Slider(dim, { dim = it }, valueRange = 0f..60f)
            Text("Blur preview: Android wallpaper service handles the system wallpaper effect.")
            Text(status)
            Button(enabled = selected != null, onClick = {
                val uri = selected ?: return@Button
                scope.launch {
                    status = "Applying wallpaper…"
                    val success = withContext(Dispatchers.IO) {
                        runCatching {
                            val source = context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it)!! }
                            val manager = WallpaperManager.getInstance(context)
                            val display = context.resources.displayMetrics
                            val targetW = display.widthPixels.coerceAtLeast(1); val targetH = display.heightPixels.coerceAtLeast(1)
                            val scale = max(targetW.toFloat() / source.width, targetH.toFloat() / source.height)
                            val scaled = Bitmap.createScaledBitmap(source, (source.width * scale).toInt(), (source.height * scale).toInt(), true)
                            val x = ((scaled.width - targetW) / 2).coerceAtLeast(0); val y = ((scaled.height - targetH) / 2).coerceAtLeast(0)
                            val crop = Bitmap.createBitmap(scaled, x, y, targetW.coerceAtMost(scaled.width - x), targetH.coerceAtMost(scaled.height - y))
                            if (dim > 0f) {
                                val canvas = android.graphics.Canvas(crop)
                                val paint = android.graphics.Paint().apply { color = AndroidColor.argb((dim / 60f * 160).toInt(), 0, 0, 0) }
                                canvas.drawRect(0f, 0f, crop.width.toFloat(), crop.height.toFloat(), paint)
                            }
                            manager.setBitmap(crop)
                            if (source !== crop && !source.isRecycled) source.recycle()
                            true
                        }.getOrDefault(false)
                    }
                    status = if (success) "Wallpaper applied." else "Couldn't apply wallpaper. Check wallpaper access and image format."
                }
            }) { Text("Apply wallpaper") }
        }
    }
}
