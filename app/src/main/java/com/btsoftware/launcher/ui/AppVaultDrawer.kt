package com.btsoftware.launcher.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.btsoftware.launcher.data.AppInfo

@Composable
fun AppVaultDrawer(apps: List<AppInfo>, onLaunch: (AppInfo) -> Unit, onClose: () -> Unit) {
    var category by remember { mutableStateOf("All") }
    var query by remember { mutableStateOf("") }
    val categories = listOf("All", "AI & Dev", "Study", "Tools", "Media", "Social")
    val shown = apps.filter { app ->
        (query.isBlank() || app.label.contains(query, true)) && when (category) {
            "AI & Dev" -> listOf("ai", "dev", "studio", "code").any { app.label.contains(it, true) }
            "Study" -> listOf("learn", "study", "school", "book").any { app.label.contains(it, true) }
            "Tools" -> listOf("tool", "setting", "file", "calculator").any { app.label.contains(it, true) }
            "Media" -> listOf("music", "video", "photo", "player").any { app.label.contains(it, true) }
            "Social" -> listOf("chat", "message", "social", "whatsapp").any { app.label.contains(it, true) }
            else -> true
        }
    }
    Surface(Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color(0xF40D0E12)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 28.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("App Vault", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onClose) { Text("Done") }
            }
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search apps") })
            ScrollableTabRow(selectedTabIndex = categories.indexOf(category), edgePadding = 0.dp) {
                categories.forEach { item -> Tab(selected = item == category, onClick = { category = item }, text = { Text(item) }) }
            }
            LazyVerticalGrid(columns = GridCells.Adaptive(82.dp), contentPadding = PaddingValues(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.packageName }) { app ->
                    TextButton(onClick = { onLaunch(app) }, modifier = Modifier.height(62.dp)) { Text(app.label, maxLines = 2) }
                }
            }
        }
    }
}
