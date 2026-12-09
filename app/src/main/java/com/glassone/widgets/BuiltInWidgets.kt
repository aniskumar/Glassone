package com.glassone.widgets

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.glassone.data.*
import com.glassone.ui.theme.*
import kotlin.math.*

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import com.glassone.island.IslandState
import com.glassone.island.Kind
import java.time.format.DateTimeFormatter

@Composable
fun ClockWeatherWidget(modifier: Modifier = Modifier) {
    val now by rememberNow()
    GlassBox(modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 52.sp), color = Color.White)
                Text(now.format(DateTimeFormatter.ofPattern("EEE, d MMM")), color = Color.White.copy(.8f))
            }
            Icon(Icons.Rounded.WbCloudy, null, tint = Color.White, modifier = Modifier.size(36.dp)); Spacer(Modifier.width(8.dp))
            Text("27°", style = MaterialTheme.typography.titleLarge, color = Color.White)   // demo value
        }
    }
}

@Composable
fun MediaWidget(modifier: Modifier = Modifier) {
    val items by IslandState.items.collectAsState()
    val m = items.firstOrNull { it.kind == Kind.MEDIA }
    GlassBox(modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.MusicNote, null, tint = Color.White); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(m?.title ?: "Nothing playing", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(m?.text ?: "Needs notification access", color = Color.White.copy(.7f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            val c = m?.controller
            IconButton({ c?.transportControls?.skipToPrevious() }) { Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White) }
            IconButton({ if (m?.playing == true) c?.transportControls?.pause() else c?.transportControls?.play() }) { Icon(if (m?.playing == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White) }
            IconButton({ c?.transportControls?.skipToNext() }) { Icon(Icons.Rounded.SkipNext, null, tint = Color.White) }
        }
    }
}

private var torchOn = false
private fun toggleTorch(ctx: Context) = runCatching {
    val cm = ctx.getSystemService(CameraManager::class.java)
    val id = cm.cameraIdList.first { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
    torchOn = !torchOn; cm.setTorchMode(id, torchOn)
}

@Composable
fun QuickActionsWidget(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    fun open(a: String) = runCatching { ctx.startActivity(Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    GlassBox(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf<Pair<ImageVector, () -> Unit>>(
                Icons.Rounded.Wifi to { open(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) },
                Icons.Rounded.Bluetooth to { open(Settings.ACTION_BLUETOOTH_SETTINGS) },
                Icons.Rounded.FlashlightOn to { toggleTorch(ctx) },
                Icons.Rounded.Settings to { open(Settings.ACTION_SETTINGS) },
            ).forEach { (i, a) -> Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(.14f)).clickable { a() }, contentAlignment = Alignment.Center) { Icon(i, null, tint = Color.White) } }
        }
    }
}

@Composable
fun DeviceStatusWidget(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val tick by rememberNow()
    val batt = remember(tick) { ctx.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) }
    val stor = remember { StatFs(Environment.getDataDirectory().path).let { 1f - it.availableBytes.toFloat() / it.totalBytes } }
    GlassBox(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Battery" to batt / 100f, "Storage" to stor).forEach { (l, v) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(progress = { v }, Modifier.size(64.dp), color = MaterialTheme.colorScheme.primary, trackColor = Color.White.copy(.15f))
                        Text("${(v * 100).roundToInt()}%", color = Color.White)
                    }
                    Text(l, color = Color.White.copy(.8f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
