package com.btsoftware.launcher.ui

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.layout.ContentScale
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
    var blur by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("Choose an image to preview and apply it as your wallpaper.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selected = it }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background.copy(alpha = .98f)) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Perfect-Fit Wallpaper", style = MaterialTheme.typography.headlineSmall); TextButton(onClick = onClose) { Text("Close") } }
            Button(onClick = { picker.launch("image/*") }) { Text("Choose image") }
            selected?.let { uri ->
                val preview by produceState<Bitmap?>(initialValue = null, key1 = uri) {
                    value = withContext(Dispatchers.IO) {
                        runCatching { context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
                    }
                }
                preview?.let { bitmap ->
                    Box(Modifier.fillMaxWidth().weight(1f).aspectRatio(context.resources.displayMetrics.widthPixels.toFloat() / context.resources.displayMetrics.heightPixels.toFloat())) {
                        Image(bitmap.asImageBitmap(), contentDescription = "Wallpaper preview", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        if (dim > 0f) Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = dim / 100f)))
                    }
                }
            }
            Text("Dim overlay: ${dim.toInt()}%"); Slider(dim, { dim = it }, valueRange = 0f..60f)
            Text("Blur: ${blur.toInt()} dp"); Slider(blur, { blur = it }, valueRange = 0f..20f)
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
                            val finalBitmap = if (blur > 0f) blurBitmap(crop, (blur * display.density).toInt()) else crop
                            if (dim > 0f) {
                                val canvas = android.graphics.Canvas(finalBitmap)
                                val paint = android.graphics.Paint().apply { color = AndroidColor.argb((dim / 60f * 160).toInt(), 0, 0, 0) }
                                canvas.drawRect(0f, 0f, finalBitmap.width.toFloat(), finalBitmap.height.toFloat(), paint)
                            }
                            manager.setBitmap(finalBitmap)
                            if (finalBitmap !== crop && !crop.isRecycled) crop.recycle()
                            if (scaled !== source && !scaled.isRecycled) scaled.recycle()
                            if (source !== finalBitmap && !source.isRecycled) source.recycle()
                            true
                        }.getOrDefault(false)
                    }
                    status = if (success) "Wallpaper applied." else "Couldn't apply wallpaper. Check wallpaper access and image format."
                }
            }) { Text("Apply wallpaper") }
        }
    }
}

private fun blurBitmap(source: Bitmap, radiusPx: Int): Bitmap {
    if (radiusPx <= 0) return source
    val scale = minOf(1f, 512f / max(source.width, source.height))
    val width = (source.width * scale).toInt().coerceAtLeast(1)
    val height = (source.height * scale).toInt().coerceAtLeast(1)
    val sample = Bitmap.createScaledBitmap(source, width, height, true)
    val pixels = IntArray(width * height)
    sample.getPixels(pixels, 0, width, 0, 0, width, height)
    val r = (radiusPx * scale).toInt().coerceIn(1, 8)
    val horizontal = boxBlur(pixels, width, height, r, true)
    val output = boxBlur(horizontal, width, height, r, false)
    sample.recycle()
    val blurred = Bitmap.createBitmap(output, width, height, Bitmap.Config.ARGB_8888)
    return if (width == source.width && height == source.height) blurred else Bitmap.createScaledBitmap(blurred, source.width, source.height, true).also { blurred.recycle() }
}

private fun boxBlur(input: IntArray, width: Int, height: Int, radius: Int, horizontal: Boolean): IntArray {
    val output = IntArray(input.size)
    for (y in 0 until height) for (x in 0 until width) {
        var red = 0; var green = 0; var blue = 0; var count = 0
        for (offset in -radius..radius) {
            val px = if (horizontal) x + offset else x
            val py = if (horizontal) y else y + offset
            if (px in 0 until width && py in 0 until height) {
                val color = input[py * width + px]
                red += AndroidColor.red(color); green += AndroidColor.green(color); blue += AndroidColor.blue(color); count++
            }
        }
        output[y * width + x] = AndroidColor.rgb(red / count, green / count, blue / count)
    }
    return output
}
