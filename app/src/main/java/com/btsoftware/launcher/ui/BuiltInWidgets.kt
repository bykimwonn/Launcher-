package com.btsoftware.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.btsoftware.launcher.data.BatteryTelemetry
import com.btsoftware.launcher.data.PerfMetrics

@Composable
fun BatteryWidget(data: BatteryTelemetry, target: Int, modifier: Modifier = Modifier) = WidgetCard("Battery & charging", modifier) {
    Text("${data.percent}%  •  ${"%.1f".format(data.watts)} W", color = Color.White)
    Text("${data.voltageMv} mV  •  ${data.temperatureC}°C  •  alarm ${target}%", color = Color.LightGray)
}

@Composable
fun PerformanceWidget(metrics: PerfMetrics, onBoost: () -> Unit, modifier: Modifier = Modifier) = WidgetCard("System performance", modifier) {
    Text("Memory ${metrics.memoryPercent}%  •  battery ${metrics.batteryTempC}°C", color = Color.White)
    LinearProgressIndicator(progress = { metrics.memoryPercent / 100f }, modifier = Modifier.fillMaxWidth())
    Button(onClick = onBoost, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) { Text("Save & refresh") }
}

@Composable
fun PlayerWidget(modifier: Modifier = Modifier) = WidgetCard("BT Player", modifier) {
    Text("Media controls are available when a playback session is active.", color = Color.LightGray)
    Row { TextButton(onClick = {}) { Text("◀") }; TextButton(onClick = {}) { Text("▶ / ❚❚") }; TextButton(onClick = {}) { Text("▶") } }
}

@Composable
fun StudyWidget(modifier: Modifier = Modifier) = WidgetCard("Focus study", modifier) {
    Text("Pomodoro • 25:00", color = Color.White)
    OutlinedTextField(value = "", onValueChange = {}, label = { Text("Quick math") }, singleLine = true)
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
