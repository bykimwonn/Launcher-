package com.btsoftware.launcher.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.btsoftware.launcher.data.AppInfo
import com.btsoftware.launcher.system.VaultSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppVaultDrawer(apps: List<AppInfo>, onLaunch: (AppInfo) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bt_hidden_vault", android.content.Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var category by remember { mutableStateOf("All") }
    var query by remember { mutableStateOf("") }
    var letter by remember { mutableStateOf<Char?>(null) }
    var hiddenMode by remember { mutableStateOf(false) }
    var pinDialog by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    var pinBusy by remember { mutableStateOf(false) }
    var pendingApp by remember { mutableStateOf<AppInfo?>(null) }
    var hidden by remember { mutableStateOf(prefs.getStringSet("hidden", emptySet()).orEmpty()) }
    val categories = listOf("All", "AI & Dev", "Study", "Tools", "Media", "Social")
    val visibleBase = if (hiddenMode) apps.filter { it.packageName in hidden } else apps.filterNot { it.packageName in hidden }
    val shown = visibleBase.filter { app ->
        (query.isBlank() || app.label.contains(query, true) || app.packageName.contains(query, true)) &&
            (letter == null || app.label.firstOrNull()?.uppercaseChar() == letter) && (hiddenMode || when (category) {
            "AI & Dev" -> listOf("ai", "dev", "studio", "code").any { app.label.contains(it, true) }
            "Study" -> listOf("learn", "study", "school", "book").any { app.label.contains(it, true) }
            "Tools" -> listOf("tool", "setting", "file", "calculator").any { app.label.contains(it, true) }
            "Media" -> listOf("music", "video", "photo", "player").any { app.label.contains(it, true) }
            "Social" -> listOf("chat", "message", "social", "whatsapp").any { app.label.contains(it, true) }
            else -> true
        })
    }
    Surface(Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color(0xF40D0E12)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 28.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (hiddenMode) "Hidden apps vault" else "App Vault", style = MaterialTheme.typography.headlineMedium)
                Row {
                    TextButton(onClick = {
                        if (hiddenMode) { hiddenMode = false; letter = null } else { letter = null; pin = ""; confirmPin = ""; pinError = ""; pinDialog = true }
                    }) { Text(if (hiddenMode) "Lock" else "Vault") }
                    TextButton(onClick = onClose) { Text("Done") }
                }
            }
            OutlinedTextField(query, { query = it; letter = null }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search apps") })
            if (!hiddenMode) {
                ScrollableTabRow(selectedTabIndex = categories.indexOf(category), edgePadding = 0.dp) {
                    categories.forEach { item -> Tab(selected = item == category, onClick = { category = item }, text = { Text(item) }) }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    TextButton(onClick = { letter = null }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("All") }
                    ('A'..'Z').forEach { character -> TextButton(onClick = { letter = character }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text(character.toString()) } }
                }
            }
            LazyVerticalGrid(columns = GridCells.Adaptive(82.dp), contentPadding = PaddingValues(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.packageName }) { app ->
                    Column(Modifier.fillMaxWidth().height(74.dp).combinedClickable(onClick = { if (hiddenMode) pendingApp = app else onLaunch(app) }, onLongClick = { pendingApp = app }).padding(4.dp), verticalArrangement = Arrangement.Center) {
                        Text(app.label, maxLines = 2, style = MaterialTheme.typography.labelMedium)
                        if (!hiddenMode) Text("Hold to hide", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
    if (pinDialog) {
        AlertDialog(onDismissRequest = { pinDialog = false }, title = { Text(if (VaultSecurity.hasPin(context)) "Unlock hidden apps" else "Set vault PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(12) }, label = { Text("4–12 digit PIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true)
                    if (!VaultSecurity.hasPin(context)) OutlinedTextField(confirmPin, { confirmPin = it.filter(Char::isDigit).take(12) }, label = { Text("Confirm PIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true)
                    if (pinError.isNotBlank()) Text(pinError, color = MaterialTheme.colorScheme.error)
                }
            }, confirmButton = {
                TextButton(enabled = !pinBusy, onClick = {
                    pinBusy = true
                    scope.launch {
                        val firstSetup = !VaultSecurity.hasPin(context)
                        val valid = withContext(Dispatchers.Default) {
                            if (firstSetup) pin == confirmPin && VaultSecurity.setPin(context, pin) else VaultSecurity.verify(context, pin)
                        }
                        pinBusy = false
                        if (valid) { hiddenMode = true; pinDialog = false }
                        else pinError = if (firstSetup && pin != confirmPin) "PIN entries do not match." else "Invalid PIN."
                    }
                }) { Text(if (VaultSecurity.hasPin(context)) "Unlock" else "Set PIN") }
            }, dismissButton = { TextButton(onClick = { pinDialog = false }) { Text("Cancel") } })
    }
    pendingApp?.let { app ->
        AlertDialog(onDismissRequest = { pendingApp = null }, title = { Text(app.label) },
            text = { Text(if (hiddenMode) "Remove this app from the hidden vault?" else "Hide this app from the normal app drawer?") },
            confirmButton = { TextButton(onClick = {
                val updated = hidden.toMutableSet().apply { if (hiddenMode) remove(app.packageName) else add(app.packageName) }
                prefs.edit().putStringSet("hidden", updated).apply(); hidden = updated; pendingApp = null
            }) { Text(if (hiddenMode) "Unhide" else "Hide") } },
            dismissButton = { TextButton(onClick = { pendingApp = null }) { Text("Cancel") } })
    }
}
