package com.btsoftware.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.btsoftware.launcher.data.BatteryTelemetry
import com.btsoftware.launcher.data.MediaTelemetry
import com.btsoftware.launcher.data.PerfMetrics
import com.btsoftware.launcher.system.QuickMath
import kotlinx.coroutines.delay

@Composable
fun BatteryWidget(data: BatteryTelemetry, target: Int, modifier: Modifier = Modifier) = WidgetCard("Battery & charging", modifier) {
    Text("${data.percent}%  •  ${"%.1f".format(data.watts)} W", color = Color.White)
    Text("${data.voltageMv} mV  •  ${data.temperatureC}°C  •  alarm ${target}%", color = Color.LightGray)
}

@Composable
fun PerformanceWidget(metrics: PerfMetrics, onBoost: () -> Unit, modifier: Modifier = Modifier) = WidgetCard("System performance", modifier) {
    Text("Memory ${metrics.memoryPercent}%  •  thermal ${metrics.thermalTempC}°C  •  cache ${metrics.cacheMb} MB", color = Color.White)
    LinearProgressIndicator(progress = { metrics.memoryPercent / 100f }, modifier = Modifier.fillMaxWidth())
    Button(onClick = onBoost, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) { Text("Save & refresh") }
}

@Composable
fun PlayerWidget(
    media: MediaTelemetry,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) = WidgetCard("BT Player", modifier) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        media.artwork?.let { Image(it.asImageBitmap(), contentDescription = "Album art", modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))) }
        Column(Modifier.padding(start = 8.dp)) {
            Text(media.title.ifBlank { "No active playback" }, color = Color.White, maxLines = 1)
            Text(media.artist.ifBlank { if (media.packageName.isBlank()) "Enable notification access for media controls" else media.packageName }, color = Color.LightGray, maxLines = 1)
        }
    }
    if (media.durationMs > 0) Slider(
        value = (media.positionMs.toFloat() / media.durationMs).coerceIn(0f, 1f),
        onValueChange = { onSeek((media.durationMs * it).toLong()) }, valueRange = 0f..1f
    )
    Row {
        TextButton(onClick = onPrevious) { Text("◀") }
        TextButton(onClick = onPlayPause) { Text(if (media.playing) "❚❚" else "▶") }
        TextButton(onClick = onNext) { Text("▶") }
    }
}

@Composable
fun PhoneSpeedDialWidget(modifier: Modifier = Modifier) = WidgetCard("BT Phone · speed dial", modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("bt_speed_dial", android.content.Context.MODE_PRIVATE) }
    val favorites = remember { mutableStateListOf<String>().apply { addAll((0..3).map { prefs.getString("favorite_$it", "").orEmpty() }) } }
    var pendingSlot by remember { mutableIntStateOf(0) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) runCatching {
            var contactId = ""
            var name = "Favorite"
            context.contentResolver.query(uri, arrayOf(android.provider.ContactsContract.Contacts._ID, android.provider.ContactsContract.Contacts.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    contactId = cursor.getString(0).orEmpty()
                    name = cursor.getString(1).orEmpty().ifBlank { "Favorite" }
                }
            }
            var number = ""
            context.contentResolver.query(android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${android.provider.ContactsContract.CommonDataKinds.Phone.CONTACT_ID}=?", arrayOf(contactId), null)?.use { cursor ->
                if (cursor.moveToFirst()) number = cursor.getString(0).orEmpty()
            }
            if (number.isNotBlank()) {
                val saved = "$name|$number"
                favorites[pendingSlot] = saved
                prefs.edit().putString("favorite_$pendingSlot", saved).apply()
            }
        }
    }
    Column {
        (0..1).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                (0..1).forEach { col ->
                    val index = row * 2 + col
                    val data = favorites[index].split('|', limit = 2)
                    val name = data.firstOrNull().orEmpty().ifBlank { "Add favorite" }
                    val number = data.getOrNull(1).orEmpty()
                    TextButton(onClick = {
                        if (number.isBlank()) { pendingSlot = index; picker.launch(null) }
                        else runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.fromParts("tel", number, null))) }
                    }) { Text(name, maxLines = 1) }
                }
            }
        }
    }
    Text("Tap a contact to open its number in the system dialer; no direct call permission is used.", color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
}

@Composable
fun StudyWidget(modifier: Modifier = Modifier) = WidgetCard("Focus study", modifier) {
    var remaining by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    var expression by remember { mutableStateOf("") }
    LaunchedEffect(running, remaining) {
        if (running && remaining > 0) {
            delay(1_000)
            remaining = (remaining - 1).coerceAtLeast(0)
            if (remaining == 0) running = false
        }
    }
    Text("Pomodoro • %02d:%02d".format(remaining / 60, remaining % 60), color = Color.White, style = MaterialTheme.typography.titleMedium)
    Row {
        Button(onClick = { running = !running }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) { Text(if (running) "Pause" else "Start") }
        TextButton(onClick = { running = false; remaining = 25 * 60 }) { Text("Reset") }
    }
    OutlinedTextField(value = expression, onValueChange = { expression = it }, label = { Text("Quick math") }, singleLine = true)
    QuickMath.format(expression)?.let { Text("= $it", color = Color(0xFFBDB2FF)) }
}

@Composable
private fun WidgetCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Color(0xB821222A)), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), content = {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Color(0xFFBDB2FF))
            Spacer(Modifier.height(6.dp)); content()
        })
    }
}
