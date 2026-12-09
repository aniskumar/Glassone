package com.glassone.ui.personalise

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
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun WallpaperPage(back: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val path = withContext(Dispatchers.IO) {
                val f = File(ctx.filesDir, "wallpaper_${System.currentTimeMillis()}.img")
                ctx.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                f.absolutePath
            }
            Store.update { it.copy(wallpaper = path) }
        }
    }
    SubPage("Wallpaper & style", back) {
        Tile(Modifier.fillMaxWidth()) { LockPreview(Modifier.fillMaxWidth(.6f).align(Alignment.Center).padding(16.dp)) }
        Button({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.fillMaxWidth()) { Text("Choose wallpaper from gallery") }
        OutlinedButton({ Store.update { it.copy(wallpaper = null) } }, Modifier.fillMaxWidth()) { Text("Reset to default") }
        Text("Font: ${Fonts[Store.s.font].name}", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
    }
}

@Composable
fun FontsPage(back: () -> Unit) = SubPage("Fonts", back) {
    Fonts.forEachIndexed { i, f ->
        OptionRow(Store.s.font == i, { Store.update { it.copy(font = i) } }) {
            Column {
                Text(f.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Abcdefghi…\n01234567…", style = TextStyle(fontFamily = f.family, fontWeight = f.weight, letterSpacing = f.spacing.sp,
                    fontSize = 26.sp, lineHeight = 34.sp, color = MaterialTheme.colorScheme.onSurface))
            }
        }
    }
}

@Composable
fun ColoursPage(back: () -> Unit) = SubPage("Colours", back) {
    Palettes.forEachIndexed { i, p ->
        OptionRow(Store.s.palette == i, { Store.update { it.copy(palette = i) } }) {
            Box(Modifier.width(88.dp).height(44.dp)) {
                listOf(p.accent, p.accent2, p.accent.copy(.55f)).forEachIndexed { k, c -> Box(Modifier.offset(k * 22.dp).size(44.dp).clip(CircleShape).background(c.copy(.9f))) }
            }
            Spacer(Modifier.width(16.dp)); Text(p.name)
        }
    }
}

@Composable
fun IconsPage(back: () -> Unit) = SubPage("Icon shape", back) {
    val cur = IconStyle.entries[Store.s.iconStyle.coerceIn(0, IconStyle.entries.lastIndex)]
    Tile(Modifier.fillMaxWidth()) { Box(Modifier.padding(24.dp).align(Alignment.Center)) { IconTriple(cur, 72.dp) } }
    IconStyle.entries.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { st ->
                val sel = Store.s.iconStyle == st.ordinal
                Column(Modifier.weight(1f).pressable { Store.update { it.copy(iconStyle = st.ordinal) } }.clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(if (sel) 2.dp else 0.dp, if (sel) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(24.dp))
                    .padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    IconTriple(st, 40.dp); Spacer(Modifier.height(8.dp))
                    Text(st.label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun DisplayPage(back: () -> Unit) = SubPage("Display size / text", back) {
    val s = Store.s
    Tile(Modifier.fillMaxWidth()) { Text("Abcdefghi…\n01234567…", Modifier.padding(24.dp), style = MaterialTheme.typography.headlineMedium) }
    SliderRow("Font size", s.fontScale, .8f..1.4f, "%.0f%%".format(s.fontScale * 100)) { v -> Store.update { it.copy(fontScale = v) } }
    SliderRow("Display size", s.density, .8f..1.2f, "%.0f%%".format(s.density * 100)) { v -> Store.update { it.copy(density = v) } }
}

@Composable
fun LayoutPage(back: () -> Unit) = SubPage("Layout", back) {
    val s = Store.s
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(4 to 5, 4 to 6, 5 to 5, 5 to 6).forEach { (c, r) ->
            FilterChip(s.gridCols == c && s.gridRows == r, { Store.update { it.copy(gridCols = c, gridRows = r) } }, { Text("${c}x$r") })
        }
    }
    Tile(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp).align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(s.gridRows) { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { repeat(s.gridCols) {
                IconTile(IconStyle.entries[s.iconStyle], 36.dp) {} } } }
            if (s.showDock) Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(.1f)))
        }
    }
    SwitchRow("Dock", s.showDock) { v -> Store.update { it.copy(showDock = v) } }
    SwitchRow("Show labels", s.showLabels) { v -> Store.update { it.copy(showLabels = v) } }
}

@Composable
fun FingerprintPreview(kind: Int, color: Color, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "fp")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "p")
    Canvas(modifier.size(110.dp)) {
        val c = center; val r = size.minDimension / 2
        when (kind) {
            0 -> { drawCircle(color.copy(alpha = .9f * (1 - p)), r * (.3f + .7f * p)); drawCircle(color, r * .28f) }
            1 -> { repeat(3) { i -> val q = (p + i / 3f) % 1f; drawCircle(color.copy(alpha = 1 - q), r * q, style = Stroke(3f)) }; drawCircle(color, r * .2f) }
            2 -> { repeat(12) { i -> val q = (p + i / 12f) % 1f; val a = i * PI / 6; val rr = r * (.4f + .55f * q)
                drawCircle(color.copy(alpha = 1 - q), 5f, Offset(c.x + (rr * cos(a)).toFloat(), c.y + (rr * sin(a)).toFloat())) }; drawCircle(color, r * .15f) }
            3 -> { rotate(p * 360f) { drawArc(color, 0f, 100f, false, Offset(c.x - r * .8f, c.y - r * .8f), Size(r * 1.6f, r * 1.6f), style = Stroke(8f, cap = StrokeCap.Round)) }
                drawCircle(color.copy(.4f), r * .5f, style = Stroke(3f)) }
            else -> drawCircle(color.copy(.3f), r * .3f, style = Stroke(2f))
        }
    }
}

@Composable
fun FingerprintPage(back: () -> Unit) = SubPage("Fingerprint animation", back) {
    val acc = MaterialTheme.colorScheme.primary
    listOf("Gold Pulse", "Ripple", "Starlight", "Cyber Ring", "None").forEachIndexed { i, n ->
        OptionRow(Store.s.fingerprint == i, { Store.update { it.copy(fingerprint = i) } }) {
            Box(Modifier.size(70.dp), contentAlignment = Alignment.Center) { Scaled(.6f, 110.dp, 110.dp) { FingerprintPreview(i, acc) } }
            Spacer(Modifier.width(16.dp)); Text(n)
        }
    }
}

@Composable
fun SoundsPage(back: () -> Unit) = SubPage("Sounds", back) {
    // NOTE: swapping real system sounds needs WRITE_SETTINGS / system privileges; here the profile is stored and previewed.
    val names = listOf("One UI Classic", "Gold Chime", "Crystal Glass", "Haptic only")
    Text("Applies to UI touch, lock/unlock and charging profiles.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
    names.forEachIndexed { i, n ->
        OptionRow(Store.s.sounds == i, { Store.update { it.copy(sounds = i) }
            if (i != 3) runCatching { ToneGenerator(AudioManager.STREAM_SYSTEM, 70).startTone(if (i == 1) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP, 160) } }) {
            Icon(Icons.Rounded.VolumeUp, null); Spacer(Modifier.width(16.dp)); Text(n)
        }
    }
}

@Composable
fun DarkPage(back: () -> Unit) = SubPage("Dark mode", back) {
    listOf("AMOLED Black", "Frosted Dark", "Auto").forEachIndexed { i, n ->
        OptionRow(Store.s.darkMode == i, { Store.update { it.copy(darkMode = i) } }) { Icon(Icons.Rounded.DarkMode, null); Spacer(Modifier.width(16.dp)); Text(n) }
    }
}

@Composable
fun EdgeGlow(modifier: Modifier, color: Color, thickness: Float, anim: Int) {
    val t = rememberInfiniteTransition(label = "edge")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "p")
    Canvas(modifier) {
        val th = thickness.dp.toPx() * if (anim == 2) (.6f + .4f * sin(p * 2 * PI.toFloat()).absoluteValue) else 1f
        val a = if (anim == 0) .4f + .6f * sin(p * PI.toFloat()).absoluteValue else 1f
        val cr = CornerRadius(36.dp.toPx())
        val brush: Brush = if (anim == 1) Brush.sweepGradient(listOf(Color.Transparent, color, Color.Transparent, Color.Transparent), center) else SolidColor(color.copy(alpha = a))
        rotate(if (anim == 1) p * 360f else 0f) {
            drawRoundRect(brush, Offset(th, th), Size(size.width - 2 * th, size.height - 2 * th), cr, style = Stroke(th * 3f), alpha = .25f)
            drawRoundRect(brush, Offset(th / 2, th / 2), Size(size.width - th, size.height - th), cr, style = Stroke(th))
        }
    }
}

@Composable
fun EdgePage(back: () -> Unit) = SubPage("Edge light", back) {
    val s = Store.s
    Tile(Modifier.fillMaxWidth()) {
        Box(Modifier.align(Alignment.Center).padding(16.dp).size(150.dp, 280.dp).clip(RoundedCornerShape(36.dp)).background(Color.Black)) {
            if (s.edgeOn) EdgeGlow(Modifier.fillMaxSize(), Color(s.edgeColor), s.edgeThickness, s.edgeAnim)
        }
    }
    SwitchRow("Edge light for notifications", s.edgeOn) { v -> Store.update { it.copy(edgeOn = v) } }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(0xFFD9A441, 0xFFFFFFFF, 0xFF4F7CFF, 0xFF2ECC8F, 0xFFE5484D, 0xFFA66BFF).forEach { c ->
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color(c)).border(if (s.edgeColor == c) 3.dp else 0.dp, Color.White, CircleShape)
                .clickable { Store.update { it.copy(edgeColor = c) } })
        }
    }
    SliderRow("Thickness", s.edgeThickness, 1f..10f, "%.0f dp".format(s.edgeThickness)) { v -> Store.update { it.copy(edgeThickness = v) } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Pulse", "Chase", "Breathe").forEachIndexed { i, n -> FilterChip(s.edgeAnim == i, { Store.update { it.copy(edgeAnim = i) } }, { Text(n) }) }
    }
}
