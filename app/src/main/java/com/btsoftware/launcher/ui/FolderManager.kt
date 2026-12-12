package com.btsoftware.launcher.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateSet
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.btsoftware.launcher.data.AppInfo
import com.btsoftware.launcher.data.LauncherDao
import com.btsoftware.launcher.data.StoredFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FolderManager(apps: List<AppInfo>, dao: LauncherDao, onLaunch: (AppInfo) -> Unit) {
    val scope = rememberCoroutineScope()
    var folders by remember { mutableStateOf(emptyList<StoredFolder>()) }
    var creating by remember { mutableStateOf(false) }
    var opened by remember { mutableStateOf<StoredFolder?>(null) }
    suspend fun refresh() { folders = withContext(Dispatchers.IO) { dao.folders() } }
    LaunchedEffect(dao) { refresh() }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Smart folders", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { creating = true }) { Text("+ New") }
        }
        if (folders.isEmpty()) Text("Create folders for your Home apps.", style = MaterialTheme.typography.bodySmall)
        folders.forEach { folder ->
            OutlinedButton(onClick = { opened = folder }, modifier = Modifier.fillMaxWidth()) {
                Text("▦  ${folder.name}  ·  ${folder.packageNames.split('|').count { it.isNotBlank() }} apps")
            }
        }
    }
    if (creating) FolderEditor(apps, null, onDismiss = { creating = false }) { name, selected ->
        scope.launch { withContext(Dispatchers.IO) { dao.saveFolder(StoredFolder(name = name, packageNames = selected.joinToString("|"))) }; refresh(); creating = false }
    }
    opened?.let { folder ->
        FolderEditor(apps, folder, onDismiss = { opened = null }, onLaunch = onLaunch) { name, selected ->
            scope.launch {
                withContext(Dispatchers.IO) { dao.saveFolder(folder.copy(name = name, packageNames = selected.joinToString("|"))) }
                refresh(); opened = null
            }
        }
        TextButton(onClick = { scope.launch { withContext(Dispatchers.IO) { dao.removeFolder(folder.id) }; refresh(); opened = null } }) { Text("Delete ${folder.name}") }
    }
}

@Composable
private fun FolderEditor(apps: List<AppInfo>, folder: StoredFolder?, onDismiss: () -> Unit, onLaunch: ((AppInfo) -> Unit)? = null, onSave: (String, Set<String>) -> Unit) {
    var name by remember(folder?.id) { mutableStateOf(folder?.name.orEmpty()) }
    val selected: SnapshotStateSet<String> = remember(folder?.id) {
        mutableStateSetOf<String>().apply {
            addAll(folder?.packageNames.orEmpty().split('|').filter { it.isNotBlank() })
        }
    }
    var editingApps by remember(folder?.id) { mutableStateOf(folder == null) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (folder == null) "New folder" else "Edit ${folder.name}", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(name, { name = it }, label = { Text("Folder name") }, singleLine = true)
                Text("${selected.size} selected apps")
                if (folder != null) {
                    TextButton(onClick = { editingApps = !editingApps }) {
                        Text(if (editingApps) "Choose folder apps" else "Edit folder apps")
                    }
                }
                if (editingApps) {
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(items = apps, key = { app: AppInfo -> app.packageName }) { app ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(app.label, modifier = Modifier.weight(1f), maxLines = 1)
                                Checkbox(checked = app.packageName in selected, onCheckedChange = { checked ->
                                    if (checked) selected.add(app.packageName) else selected.remove(app.packageName)
                                })
                            }
                        }
                    }
                } else {
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(items = apps.filter { it.packageName in selected }, key = { app: AppInfo -> app.packageName }) { app ->
                            TextButton(onClick = { onLaunch?.invoke(app) }, modifier = Modifier.fillMaxWidth()) {
                                Text(app.label, maxLines = 1)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = { if (name.isNotBlank() && selected.isNotEmpty()) onSave(name.trim(), selected.toSet()) }, enabled = name.isNotBlank() && selected.isNotEmpty()) { Text("Save") }
                }
            }
        }
    }
}
