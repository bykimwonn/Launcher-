package com.btsoftware.launcher.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.btsoftware.launcher.data.AppInfo
import com.btsoftware.launcher.data.AppPlacement

@Composable
fun AppPlacementEditor(app: AppInfo, current: AppPlacement?, onDismiss: () -> Unit, onSave: (AppPlacement) -> Unit) {
    var page by remember(app.packageName) { mutableIntStateOf(current?.page ?: 0) }
    var column by remember(app.packageName) { mutableIntStateOf(current?.cellX ?: 0) }
    var row by remember(app.packageName) { mutableIntStateOf(current?.cellY ?: 0) }
    var label by remember(app.packageName) { mutableStateOf(current?.customLabel.orEmpty()) }
    var hidden by remember(app.packageName) { mutableStateOf(current?.hidden ?: false) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Arrange ${app.label}", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(label, { label = it }, label = { Text("Custom app label") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumberField("Page", page, { page = it.coerceIn(0, 99) }, Modifier.weight(1f))
                    NumberField("Column", column, { column = it.coerceIn(0, 5) }, Modifier.weight(1f))
                    NumberField("Row", row, { row = it.coerceIn(0, 5) }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Hide from home grid")
                    Switch(hidden, { hidden = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = {
                        onSave(AppPlacement(app.packageName, page, column, row, label.trim().ifBlank { null }, hidden))
                    }) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun NumberField(label: String, value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(value.toString(), { text -> text.toIntOrNull()?.let(onChange) }, modifier = modifier,
        label = { Text(label) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
}
