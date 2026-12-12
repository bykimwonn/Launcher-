package com.btsoftware.launcher.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import com.btsoftware.launcher.system.BTAppWidgetHost

@Composable
fun AndroidWidgetShelf(host: BTAppWidgetHost) {
    var widgetIds by remember { mutableStateOf(host.savedWidgetIds()) }
    var heights by remember { mutableStateOf(widgetIds.associateWith(host::savedHeightDp)) }
    var pendingId by remember { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }
    val configureWidget = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val id = pendingId
        if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
host.persistWidget(id); widgetIds = host.savedWidgetIds(); heights = widgetIds.associateWith(host::savedHeightDp)
        } else if (id != AppWidgetManager.INVALID_APPWIDGET_ID) host.deleteWidget(id)
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val id = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingId) ?: pendingId
        if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            pendingId = id
            val info = host.appWidgetInfo(id)
            if (info?.configure != null) {
                configureWidget.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                    .setComponent(info.configure).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
            } else {
                host.persistWidget(id); widgetIds = host.savedWidgetIds(); heights = widgetIds.associateWith(host::savedHeightDp); pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
            }
        } else {
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) host.deleteWidget(id)
            pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Android widgets", style = MaterialTheme.typography.headlineSmall)
        Text("Choose widgets provided by installed apps. Widget providers may show their own setup screen.", style = MaterialTheme.typography.bodySmall)
        Button(onClick = {
            val id = host.allocateWidgetId(); pendingId = id
            picker.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        }, modifier = Modifier.fillMaxWidth()) { Text("Add Android widget") }
        if (widgetIds.isEmpty()) Text("No Android widgets added yet.", modifier = Modifier.padding(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(widgetIds, key = { it }) { id ->
                Card {
                    Column(Modifier.fillMaxWidth().padding(8.dp)) {
                        val height = heights[id] ?: host.savedHeightDp(id)
                        Text("Height: $height dp", style = MaterialTheme.typography.labelSmall)
                        Slider(height.toFloat(), { value ->
                            val newHeight = value.toInt()
                            heights = heights + (id to newHeight)
                            host.saveHeightDp(id, newHeight)
                        }, valueRange = 120f..500f)
                        AndroidView(factory = { context -> host.createWidgetView(id) ?: TextView(context).apply { text = "Widget provider unavailable" } },
                            modifier = Modifier.fillMaxWidth().height(height.dp))
                        TextButton(onClick = { host.deleteWidget(id); widgetIds = host.savedWidgetIds(); heights = heights - id }) { Text("Remove widget") }
                    }
                }
            }
        }
    }
}
