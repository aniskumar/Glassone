package com.glassone.island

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

private fun open(ctx: Context, it: IslandItem) {
    runCatching {
        it.launch?.send() ?: ctx.packageManager.getLaunchIntentForPackage(it.pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let(ctx::startActivity)
    }
}

private fun kindIcon(k: Kind) = when (k) {
    Kind.MEDIA -> Icons.Rounded.MusicNote; Kind.CALL -> Icons.Rounded.Call; Kind.TIMER -> Icons.Rounded.Timer
    Kind.NAV -> Icons.Rounded.Navigation; Kind.PROGRESS -> Icons.Rounded.Download; Kind.CHARGING -> Icons.Rounded.Bolt; Kind.BLUETOOTH -> Icons.Rounded.Bluetooth
}

@Composable
private fun Bars(color: Color, playing: Boolean) {
    val t = rememberInfiniteTransition(label = "bars")
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(18.dp)) {
        repeat(4) { i ->
            val h by t.animateFloat(.3f, 1f, infiniteRepeatable(tween(400 + i * 120, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b$i")
            Box(Modifier.width(3.dp).fillMaxHeight(if (playing) h else .3f).clip(RoundedCornerShape(2.dp)).background(color))
        }
    }
}

@Composable
private fun Lead(i: IslandItem, size: Dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Color.White.copy(.12f)), contentAlignment = Alignment.Center) {
        if (i.icon != null) Image(i.icon.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(kindIcon(i.kind), null, tint = Color.White, modifier = Modifier.size(size * .6f))
    }
}

/**
 * Samsung Now Bar / Dynamic Island pill. Gestures: tap = expand/collapse, swipe left/right = next item,
 * long-press = open source app, swipe up = collapse (swipe down = expand).
 */
@Composable
fun IslandPill() {
    val items by IslandState.items.collectAsState()
    if (items.isEmpty()) return
    val ctx = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var idx by remember { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }
    val cur = items[idx.coerceIn(0, items.lastIndex)]
    val spec = spring<Dp>(.62f, 520f)
    val w by animateDpAsState(if (expanded) 340.dp else 150.dp, spec, label = "w")
    val h by animateDpAsState(if (expanded) 176.dp else 36.dp, spec, label = "h")
    val r by animateDpAsState(if (expanded) 34.dp else 18.dp, spec, label = "r")
    val shape = RoundedCornerShape(r)
    Box(Modifier.size(w, h).clip(shape)
        .background(if (expanded) Brush.verticalGradient(listOf(Color(0xE61B2030), Color(0xF2000000))) else SolidColor(Color.Black))
        .border(1.dp, Color.White.copy(.10f), shape)
        .pointerInput(cur.id) { detectTapGestures(onTap = { expanded = !expanded }, onLongPress = { open(ctx, cur); expanded = false }) }
        .pointerInput(items.size) {
            var dx = 0f; var dy = 0f
            detectDragGestures(onDragStart = { dx = 0f; dy = 0f }, onDragEnd = {
                when {
                    abs(dx) > abs(dy) && abs(dx) > 60 -> idx = (idx + if (dx < 0) 1 else -1).mod(items.size)
                    dy < -50 -> expanded = false
                    dy > 50 -> expanded = true
                }
            }) { _, d -> dx += d.x; dy += d.y }
        }) {
        if (!expanded) Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Lead(cur, 24.dp)
            if (items.size > 1) Text("${idx.coerceIn(0, items.lastIndex) + 1}/${items.size}", color = Color.White.copy(.6f), style = MaterialTheme.typography.labelSmall)
            when {
                cur.kind == Kind.MEDIA -> Bars(accent, cur.playing)
                cur.progress != null -> CircularProgressIndicator(progress = { cur.progress }, Modifier.size(18.dp), color = accent, strokeWidth = 2.dp, trackColor = Color.White.copy(.2f))
                else -> Icon(kindIcon(cur.kind), null, tint = accent, modifier = Modifier.size(18.dp))
            }
        } else Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Lead(cur, 46.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(cur.title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(cur.text, color = Color.White.copy(.7f), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (cur.kind == Kind.MEDIA) Bars(accent, cur.playing)
            }
            cur.progress?.let { LinearProgressIndicator(progress = { it }, Modifier.fillMaxWidth().clip(CircleShape), color = accent, trackColor = Color.White.copy(.15f)) }
            val c = cur.controller
            if (c != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                IconButton({ c.transportControls.skipToPrevious() }) { Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White) }
                IconButton({ if (cur.playing) c.transportControls.pause() else c.transportControls.play() }) { Icon(if (cur.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White) }
                IconButton({ c.transportControls.skipToNext() }) { Icon(Icons.Rounded.SkipNext, null, tint = Color.White) }
            }
            if (items.size > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                items.forEachIndexed { i, _ -> Box(Modifier.padding(2.dp).size(6.dp).clip(CircleShape).background(if (i == idx) accent else Color.White.copy(.3f))) }
            }
        }
    }
}
