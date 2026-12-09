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

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Third-party widgets: we are the "host". Android sandboxing notes:
 *  - widgets render in the PROVIDER's process via RemoteViews; we can only frame/clip/blur around them, not restyle their insides;
 *  - binding needs BIND_APPWIDGET (granted via the system consent dialog) and some widgets need their configure activity;
 *  - only the default launcher normally gets a smooth widget experience; hosted widgets keep running only while we listen().
 */
object WidgetHostMgr {
    lateinit var host: AppWidgetHost; lateinit var mgr: AppWidgetManager
    fun init(c: Context) { host = AppWidgetHost(c.applicationContext, 1024); mgr = AppWidgetManager.getInstance(c) }
    fun remove(id: Int) { host.deleteAppWidgetId(id); Store.update { it.copy(widgetIds = it.widgetIds - id) } }
}

@Composable
fun HostedWidget(id: Int, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val info = remember(id) { WidgetHostMgr.mgr.getAppWidgetInfo(id) } ?: return
    val d = LocalDensity.current
    GlassBox(modifier.fillMaxWidth()
        .combinedClickable(onClick = {}, onLongClick = { WidgetHostMgr.remove(id) })) {
        AndroidView({ WidgetHostMgr.host.createView(ctx, id, info) },
            Modifier.fillMaxWidth().height(with(d) { info.minHeight.toDp() }.coerceAtLeast(90.dp)))
    }
}

@Composable
fun WidgetStudioScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val s = Store.s
    val providers = remember { WidgetHostMgr.mgr.installedProviders.sortedBy { it.loadLabel(ctx.packageManager) } }
    var pendingId by remember { mutableIntStateOf(-1) }
    var pendingInfo by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

    fun commit(id: Int) { Store.update { it.copy(widgetIds = it.widgetIds + id) } }
    val configLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) commit(pendingId) else WidgetHostMgr.host.deleteAppWidgetId(pendingId)
    }
    fun configureOrCommit(id: Int, info: AppWidgetProviderInfo) {
        val cfg = info.configure
        if (cfg != null) configLauncher.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = cfg; putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id) })
        else commit(id)
    }
    val bindLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val info = pendingInfo
        if (r.resultCode == Activity.RESULT_OK && info != null) configureOrCommit(pendingId, info) else WidgetHostMgr.host.deleteAppWidgetId(pendingId)
    }
    fun add(info: AppWidgetProviderInfo) {
        val id = WidgetHostMgr.host.allocateAppWidgetId(); pendingId = id; pendingInfo = info
        if (WidgetHostMgr.mgr.bindAppWidgetIdIfAllowed(id, info.provider)) configureOrCommit(id, info)
        else bindLauncher.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id); putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider) })
    }

    com.glassone.ui.personalise.SubPage("Glass widgets", back) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))) {
            WallpaperLayer(Modifier.matchParentSize())
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ClockWeatherWidget(); QuickActionsWidget(); DeviceStatusWidget(); MediaWidget()
            }
        }
        com.glassone.ui.personalise.SliderRow("Opacity", s.glassAlpha, .05f..0.8f, "%.0f%%".format(s.glassAlpha * 100)) { v -> Store.update { it.copy(glassAlpha = v) } }
        com.glassone.ui.personalise.SliderRow("Blur", s.glassBlur, 0f..40f, "%.0f dp".format(s.glassBlur)) { v -> Store.update { it.copy(glassBlur = v) } }
        com.glassone.ui.personalise.SliderRow("Corner radius", s.glassRadius, 8f..40f, "%.0f dp".format(s.glassRadius)) { v -> Store.update { it.copy(glassRadius = v) } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Bronze", "Obsidian", "Clear").forEachIndexed { i, n -> FilterChip(s.glassTint == i, { Store.update { it.copy(glassTint = i) } }, { Text(n) }) }
        }
        com.glassone.ui.personalise.SwitchRow("Border glow", s.glassGlow) { v -> Store.update { it.copy(glassGlow = v) } }
        Text("Add a widget to the glass launcher (long-press a hosted widget to remove it)", Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        providers.forEach { p ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(p.loadLabel(ctx.packageManager), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton({ add(p) }) { Text("Add") }
            }
        }
    }
}
