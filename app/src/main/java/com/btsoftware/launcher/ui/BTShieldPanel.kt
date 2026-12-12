package com.btsoftware.launcher.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.btsoftware.launcher.system.BTShieldManager
import com.btsoftware.launcher.system.ShieldApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BTShieldPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf(emptyList<ShieldApp>()) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var message by remember { mutableStateOf("") }
    val manager = remember { BTShieldManager(context) }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { manager.installedApps() } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("BT Shield & process manager", style = MaterialTheme.typography.titleMedium)
        Text("Protected apps are never stopped by this selection. Android may ignore background-process stop requests.", style = MaterialTheme.typography.bodySmall)
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        LazyColumn(Modifier.heightIn(max = 380.dp)) {
            items(apps, key = { it.packageName }) { app ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                        Text(app.label, maxLines = 1)
                        Text(app.packageName, style = MaterialTheme.typography.labelSmall)
                    }
                    if (app.protected) Text("🔒", modifier = Modifier.padding(12.dp))
                    else if (!app.system) Checkbox(checked = app.packageName in selected, onCheckedChange = { checked -> selected = if (checked) selected + app.packageName else selected - app.packageName })
                }
            }
        }
        Button(enabled = selected.isNotEmpty(), onClick = {
            val targets = selected.toSet()
            scope.launch {
                val stopped = withContext(Dispatchers.IO) { manager.stopSelected(targets) }
                selected = emptySet()
                val freedMb = withContext(Dispatchers.IO) { manager.clearInternalCache() / (1024 * 1024) }
                message = "Requested stop for ${stopped.size} selected apps • Freed $freedMb MB • BT apps protected"
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Save & refresh selected apps") }
    }
}
