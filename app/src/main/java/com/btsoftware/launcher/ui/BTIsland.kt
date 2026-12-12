package com.btsoftware.launcher.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

enum class IslandState { SLEEP, MINIMAL, EXPANDED }

@Composable
fun BTIsland(modifier: Modifier = Modifier, activeMessage: String? = null) {
    var expanded by remember { mutableStateOf(false) }
    var pulse by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(expanded, activeMessage) {
        if (activeMessage != null) pulse = 1f
        if (expanded || activeMessage != null) { delay(4_500); expanded = false }
    }
    val width by animateDpAsState(if (expanded) 280.dp else if (activeMessage != null) 190.dp else 54.dp,
        spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow), label = "island-width")
    val height by animateDpAsState(if (expanded) 104.dp else if (activeMessage != null) 44.dp else 4.dp,
        spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow), label = "island-height")
    Box(modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.TopCenter) {
        Row(Modifier.width(width).height(height).graphicsLayer { scaleX = pulse; scaleY = pulse }
            .clip(RoundedCornerShape(28.dp)).background(Color.Black).clickable { expanded = !expanded }
            .padding(horizontal = if (height < 10.dp) 0.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (activeMessage != null && height >= 20.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(activeMessage, color = Color.White, style = MaterialTheme.typography.labelMedium)
                    if (expanded) Text("Tap to dismiss • Controls appear here", color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
                }
            } else if (height >= 20.dp) Text("BT Island", color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}
