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

import com.glassone.ui.lockscreen.ClockFace

@Composable
fun LockPreview(modifier: Modifier = Modifier) {
    val now by rememberNow()
    Box(modifier.clip(RoundedCornerShape(24.dp)).background(Color.Black)) {
        ScaledFit(360.dp, 780.dp, Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxSize()) {
                WallpaperLayer()
                Box(Modifier.padding(top = 90.dp)) {
                    CompositionLocalProvider(LocalWallpaper provides null) { ClockFace(Store.s.clockFace, now, Color.White) }
                }
            }
        }
    }
}

@Composable
private fun SmallTile(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Tile(modifier.height(140.dp), onClick) {
        Column(Modifier.align(Alignment.Center).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, Modifier.size(36.dp)); Spacer(Modifier.height(12.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun PersonaliseScreen(go: (String) -> Unit) {
    val s = Store.s
    val pal = Palettes[s.palette]
    val style = IconStyle.entries[s.iconStyle.coerceIn(0, IconStyle.entries.lastIndex)]
    val wp = LocalWallpaper.current
    val face = Fonts[s.font]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(72.dp))
        Text("Personalise", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 8.dp, bottom = 20.dp))
        Row(Modifier.fillMaxWidth().height(360.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Modifier.weight(1f).fillMaxHeight(), { go("lock") }) { LockPreview(Modifier.fillMaxWidth()) }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile(Modifier.weight(.45f).fillMaxWidth(), { go("wallpaper") }) {
                    Row(Modifier.align(Alignment.Center).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (wp != null) Image(wp, null, Modifier.size(58.dp, 80.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF9DC3FF)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Person, null, tint = Color(0xFF0B2A5A)) }
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFD9B8E8)), contentAlignment = Alignment.Center) { Text("Aa", color = Color(0xFF3A1B4A)) }
                        }
                    }
                }
                Tile(Modifier.weight(.55f).fillMaxWidth(), { go("fonts") }) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Fonts", Modifier.align(Alignment.CenterHorizontally))
                        Spacer(Modifier.height(8.dp))
                        Text("${face.name.take(10)}\nAbcdefghi…\n01234567…", style = TextStyle(fontFamily = face.family, fontWeight = FontWeight.Bold,
                            fontSize = 18.sp, lineHeight = 26.sp, color = MaterialTheme.colorScheme.onSurface))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(160.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Modifier.weight(1f).fillMaxHeight(), { go("colours") }) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Colours"); Spacer(Modifier.height(14.dp))
                    Box(Modifier.width(120.dp).height(54.dp)) { listOf(pal.accent, pal.accent2, pal.accent.copy(.6f)).forEachIndexed { k, c ->
                        Box(Modifier.offset(k * 32.dp).size(54.dp).clip(CircleShape).background(c.copy(.85f))) } }
                }
            }
            Tile(Modifier.weight(1f).fillMaxHeight(), { go("icons") }) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Icon shape"); Spacer(Modifier.height(14.dp)); IconTriple(style, 44.dp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Tile(Modifier.fillMaxWidth(), { go("lock") }) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Lock screen", style = MaterialTheme.typography.titleLarge); Text("Clock faces, shortcuts and more", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                LockPreview(Modifier.width(70.dp))
            }
        }
        listOf(
            listOf(Triple(Icons.Rounded.FormatSize, "Display size/ text", "display"), Triple(Icons.Rounded.GridView, "Layout", "layout"), Triple(Icons.Rounded.Fingerprint, "Fingerprint animation", "fingerprint")),
            listOf(Triple(Icons.Rounded.VolumeUp, "Sounds", "sounds"), Triple(Icons.Rounded.DarkMode, "Dark mode", "dark"), Triple(Icons.Rounded.PhoneAndroid, "Edge light", "edge")),
            listOf(Triple(Icons.Rounded.AutoAwesome, "Claude AI Studio", "ai"), Triple(Icons.Rounded.Widgets, "Glass widgets", "widgets"), Triple(Icons.Rounded.Bolt, "Dynamic Island", "island")),
            listOf(Triple(Icons.Rounded.Home, "Launcher", "launcher")),
        ).forEach { row ->
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (i, l, r) -> SmallTile(i, l, Modifier.weight(1f)) { go(r) } }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(48.dp).navigationBarsPadding())
    }
}
