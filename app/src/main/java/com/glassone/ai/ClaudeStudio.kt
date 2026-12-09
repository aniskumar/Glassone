package com.glassone.ai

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
import com.glassone.ui.personalise.IconStyle
import com.glassone.ui.personalise.IconTriple
import kotlinx.coroutines.launch
import androidx.compose.ui.text.input.PasswordVisualTransformation

private data class Msg(val user: Boolean, val text: String, val presets: List<Preset> = emptyList())

@Composable
private fun PresetCard(p: Preset) {
    val now by rememberNow()
    val pal = Palettes[p.palette.coerceIn(0, Palettes.lastIndex)]
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF232A3D)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(p.name, fontWeight = FontWeight.Bold); Text(p.description, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(.7f))
        Row(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp)), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(100.dp).fillMaxHeight()) {
                WallpaperLayer()
                CompositionLocalProvider(LocalWallpaper provides null) {
                    Scaled(.28f, 360.dp, 540.dp) { Box(Modifier.padding(top = 40.dp)) { ClockFace(p.clockFace.coerceIn(0, 9), now, Color.White, fontIdx = p.font) } }
                }
            }
            Column(verticalArrangement = Arrangement.Center) {
                IconTriple(IconStyle.entries[p.iconStyle.coerceIn(0, IconStyle.entries.lastIndex)], 36.dp, pal.accent)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(pal.accent, pal.accent2).forEach { Box(Modifier.size(22.dp).clip(CircleShape).background(it)) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ Store.preview(Store.s.with(p)) }, Modifier.weight(1f)) { Text("Preview Live", maxLines = 1) }
            Button({ Store.apply(Store.s.with(p)) }, Modifier.weight(1.4f)) { Text("Apply to Home & Lock", maxLines = 1) }
        }
    }
}

@Composable
fun ClaudeStudioScreen(back: () -> Unit) {
    val scope = rememberCoroutineScope()
    var msgs by remember { mutableStateOf(listOf(Msg(false, "Describe a vibe (e.g. \"gothic gold lock screen with serif clock\") and I'll build live-previewable themes."))) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    LaunchedEffect(msgs.size) { list.animateScrollToItem(msgs.lastIndex) }

    fun send() {
        val q = input.trim(); if (q.isEmpty() || busy) return
        input = ""; msgs = msgs + Msg(true, q); busy = true
        scope.launch {
            val hist = msgs.map { (if (it.user) "user" else "assistant") to it.text }
            val r = runCatching {
                if (Store.s.apiKey.isBlank()) OfflineGenerator.generate(q) else ClaudeClient.ask(Store.s.apiKey, Store.s.model, hist)
            }.getOrElse { AiReply("Claude API failed (${it.message}). Showing offline presets instead.", OfflineGenerator.generate(q).presets) }
            msgs = msgs + Msg(false, r.reply, r.presets); busy = false
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(back, Modifier.padding(12.dp)) { Icon(Icons.Rounded.ArrowBack, "Back") }
            Text("Claude AI Theme & Layout Studio", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton({ showKey = !showKey }) { Icon(Icons.Rounded.Settings, "API key") }
        }
        if (showKey) Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(Store.s.apiKey, { v -> Store.update { it.copy(apiKey = v.trim()) } }, Modifier.fillMaxWidth(), label = { Text("Anthropic API key (blank = offline presets)") },
                singleLine = true, visualTransformation = PasswordVisualTransformation())
            OutlinedTextField(Store.s.model, { v -> Store.update { it.copy(model = v.trim()) } }, Modifier.fillMaxWidth(), label = { Text("Model") }, singleLine = true)
        }
        if (Store.backup != null) Row(Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.primary.copy(.2f)).padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Previewing live - not saved", Modifier.weight(1f)); TextButton({ Store.revert() }) { Text("Revert") }
        }
        LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(msgs.size) { i ->
                val m = msgs[i]
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (m.user) Alignment.End else Alignment.Start, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(m.text, Modifier.clip(RoundedCornerShape(20.dp)).background(if (m.user) MaterialTheme.colorScheme.primary.copy(.25f) else MaterialTheme.colorScheme.surface).padding(14.dp))
                    m.presets.forEach { PresetCard(it) }
                }
            }
            if (busy) item { CircularProgressIndicator(Modifier.size(24.dp)) }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), placeholder = { Text("Describe your dream setup…") }, shape = RoundedCornerShape(28.dp), maxLines = 3)
            IconButton(::send) { Icon(Icons.Rounded.Send, "Send", tint = MaterialTheme.colorScheme.primary) }
        }
    }
}
