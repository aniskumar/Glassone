package com.glassone.ui.lockscreen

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

import androidx.activity.compose.BackHandler

val ShortcutIcons: Map<String, ImageVector> get() = mapOf(
    "camera" to Icons.Rounded.CameraAlt, "calculator" to Icons.Rounded.Calculate,
    "flashlight" to Icons.Rounded.FlashlightOn, "scanner" to Icons.Rounded.QrCodeScanner)

@Composable
fun LockScreenEditor(onBack: () -> Unit) {
    val s = Store.s
    val wp = LocalWallpaper.current
    val now by rememberNow()
    var tab by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(true) }
    val accent = Palettes[s.palette].accent
    // Depth effect: foreground subject cut out of the wallpaper (ML Kit, bitmap fallback)
    val fg by produceState<ImageBitmap?>(null, wp, s.depthOn) {
        value = if (s.depthOn && wp != null) DepthSegmenter.cutout(wp.asAndroidBitmap()).asImageBitmap() else null
    }
    BackHandler { onBack() }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        WallpaperLayer()
        // 1) clock layer (moves down with the overlap slider so the subject covers more of it)
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(top = 72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.offset(y = (s.overlap * 160).dp)) { ClockFace(s.clockFace, now, Color.White) }
        }
        // 2) glass widget pill row (also under the subject)
        GlassBox(Modifier.align(Alignment.BottomCenter).padding(bottom = 130.dp).padding(horizontal = 16.dp).fillMaxWidth().height(76.dp),
            radius = 40.dp, blur = s.backdropBlur.dp) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                listOf(Icons.Rounded.Chat, Icons.Rounded.Mail, Icons.Rounded.CloudQueue, Icons.Rounded.Videocam).forEach {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(.12f)), contentAlignment = Alignment.Center) { Icon(it, null, tint = Color.White) }
                }
            }
        }
        // 3) subject on top of the clock = depth effect
        fg?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        // 4) corner shortcuts + back
        listOf(s.leftShortcut to Alignment.BottomStart, s.rightShortcut to Alignment.BottomEnd).forEach { (k, al) ->
            GlassBox(Modifier.align(al).navigationBarsPadding().padding(24.dp).size(56.dp), radius = 18.dp, blur = s.backdropBlur.dp) {
                Icon(ShortcutIcons[k] ?: Icons.Rounded.CameraAlt, null, Modifier.align(Alignment.Center), tint = Color.White)
            }
        }
        IconButton(onBack, Modifier.statusBarsPadding().padding(12.dp).clip(CircleShape).background(Color(0xCC0E1320))) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }

        // 5) bottom sheet
        AnimatedVisibility(open, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(.8f, 400f)) { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            Column(Modifier.padding(12.dp).navigationBarsPadding().clip(RoundedCornerShape(28.dp)).background(Color(0xFF0E1320)).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(listOf("Clock faces", "Depth effect", "Widgets & shortcuts")[tab], style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
                    IconButton({ open = false }) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Faces", "Depth", "Widgets").forEachIndexed { i, t -> FilterChip(tab == i, { tab = i }, { Text(t) }) }
                }
                Spacer(Modifier.height(12.dp))
                when (tab) {
                    0 -> LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(10) { i ->
                            val sel = s.clockFace == i
                            val sh = RoundedCornerShape(20.dp)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(110.dp, 150.dp).clip(sh).border(if (sel) 2.dp else 1.dp, if (sel) Color(0xFFE8D5B0) else Color.White.copy(.12f), sh)
                                    .clickable { Store.update { it.copy(clockFace = i) } }) {
                                    WallpaperLayer()
                                    CompositionLocalProvider(LocalWallpaper provides null) {
                                        Scaled(.3f, 360.dp, 500.dp) { Box(Modifier.padding(top = 40.dp)) { ClockFace(i, now, Color.White) } }
                                    }
                                }
                                Text(ClockFaceNames[i], style = MaterialTheme.typography.labelMedium, color = Color.White.copy(.7f), modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                    1 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("Depth effect", Modifier.weight(1f), color = Color.White); Switch(s.depthOn, { v -> Store.update { it.copy(depthOn = v) } }) }
                        Text("Clock overlap (z-index)", color = Color.White.copy(.7f)); Slider(s.overlap, { v -> Store.update { it.copy(overlap = v) } })
                        Text("Glass backdrop blur: ${s.backdropBlur.roundToInt()}", color = Color.White.copy(.7f))
                        Slider(s.backdropBlur, { v -> Store.update { it.copy(backdropBlur = v) } }, valueRange = 0f..40f)
                    }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Left shortcut", color = Color.White.copy(.7f))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ShortcutIcons.keys.forEach { k -> FilterChip(s.leftShortcut == k, { Store.update { it.copy(leftShortcut = k) } }, { Text(k) }) } }
                        Text("Right shortcut", color = Color.White.copy(.7f))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ShortcutIcons.keys.forEach { k -> FilterChip(s.rightShortcut == k, { Store.update { it.copy(rightShortcut = k) } }, { Text(k) }) } }
                        Text("Glass opacity", color = Color.White.copy(.7f)); Slider(s.glassAlpha, { v -> Store.update { it.copy(glassAlpha = v) } }, valueRange = 0.05f..0.7f)
                    }
                }
            }
        }
        if (!open) Button({ open = true }, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)) { Text("Customize") }
    }
}
