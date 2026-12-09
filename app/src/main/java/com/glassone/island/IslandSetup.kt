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

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.glassone.ui.personalise.SubPage
import com.glassone.ui.personalise.SwitchRow

@Composable
private fun PermRow(title: String, desc: String, ok: Boolean, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold); Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (ok) Icon(Icons.Rounded.CheckCircle, "Granted", tint = MaterialTheme.colorScheme.primary) else Button(onClick) { Text(action) }
    }
}

@Composable
fun IslandSetupScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
    }
    val overlay = remember(tick) { Settings.canDrawOverlays(ctx) }
    val listener = remember(tick) { NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName) }
    val notif = remember(tick) { ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == 0 }
    val bt = remember(tick) { ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) == 0 }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    var running by remember(tick) { mutableStateOf(IslandService.running) }

    SubPage("Dynamic Island", back) {
        PermRow("1. Draw over other apps", "Lets the pill float over Home and apps.", overlay, "Grant") {
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))) }
        PermRow("2. Notification access", "Detects media, timers, calls, navigation and delivery progress from any app.", listener, "Grant") {
            ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        PermRow("3. Post notifications", "Required to show the foreground-service notice.", notif, "Allow") { perm.launch(Manifest.permission.POST_NOTIFICATIONS) }
        PermRow("4. Bluetooth", "Shows earbuds / device connections.", bt, "Allow") { perm.launch(Manifest.permission.BLUETOOTH_CONNECT) }
        SwitchRow("Island enabled", running) { on ->
            if (on && overlay) ContextCompat.startForegroundService(ctx, Intent(ctx, IslandService::class.java))
            else ctx.stopService(Intent(ctx, IslandService::class.java))
            running = on && overlay
        }
        OutlinedButton({
            IslandState.put(IslandItem("demo1", ctx.packageName, Kind.TIMER, "Timer", "04:59 remaining", progress = .4f))
            IslandState.put(IslandItem("demo2", ctx.packageName, Kind.NAV, "Navigation", "Turn left in 300 m"))
        }, Modifier.fillMaxWidth()) { Text("Show demo items") }
        OutlinedButton({ IslandState.removePrefix("demo") }, Modifier.fillMaxWidth()) { Text("Clear demo items") }
        Text("Gestures: tap expand - swipe left/right switch - long-press open app - swipe up collapse.\n" +
            "Note: Android does not let third-party apps draw over the secure system lock screen; some OEMs allow it.",
            Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
