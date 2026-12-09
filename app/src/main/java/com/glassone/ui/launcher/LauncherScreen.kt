package com.glassone.ui.launcher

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

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import com.glassone.MainActivity
import com.glassone.ui.personalise.IconStyle
import com.glassone.ui.personalise.IconTile
import com.glassone.ui.personalise.SubPage
import com.glassone.widgets.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GlassOneTheme {
                CompositionLocalProvider(LocalWallpaper provides rememberWallpaper()) {
                    LauncherScreen(isHome = true) { startActivity(Intent(this@LauncherActivity, MainActivity::class.java)) }
                }
            }
        }
    }
}

data class AppEntry(val label: String, val pkg: String, val icon: ImageBitmap)

private fun loadApps(ctx: Context): List<AppEntry> {
    val pm = ctx.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, 0).map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm).toBitmap(128, 128).asImageBitmap()) }
        .filter { it.pkg != ctx.packageName }.distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
}

@Composable
private fun AppIcon(a: AppEntry, style: IconStyle, labels: Boolean) {
    val ctx = LocalContext.current
    Column(Modifier.width(76.dp).pressable { ctx.packageManager.getLaunchIntentForPackage(a.pkg)?.let(ctx::startActivity) }, horizontalAlignment = Alignment.CenterHorizontally) {
        IconTile(style, 56.dp) { Image(a.icon, a.label, Modifier.fillMaxSize(.72f)) }
        if (labels) Text(a.label, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Home screen: wallpaper + glass widgets + icon grid + glass dock. Swipe up (or tap the handle) for the drawer. */
@Composable
fun LauncherScreen(isHome: Boolean = false, onPersonalise: () -> Unit) {
    val ctx = LocalContext.current
    val s = Store.s
    val style = IconStyle.entries[s.iconStyle.coerceIn(0, IconStyle.entries.lastIndex)]
    val apps by produceState(emptyList<AppEntry>()) { value = withContext(Dispatchers.IO) { loadApps(ctx) } }
    var drawer by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { WidgetHostMgr.host.startListening(); onDispose { WidgetHostMgr.host.stopListening() } }
    BackHandler(drawer || isHome) { drawer = false }

    Box(Modifier.fillMaxSize()
        .pointerInput(Unit) { detectTapGestures(onLongPress = { onPersonalise() }) }
        .pointerInput(Unit) { var dy = 0f; detectVerticalDragGestures(onDragStart = { dy = 0f }, onDragEnd = { if (dy < -80) drawer = true else if (dy > 80) drawer = false }) { _, d -> dy += d } }) {
        WallpaperLayer()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ClockWeatherWidget()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Box(Modifier.weight(1f)) { QuickActionsWidget() }; Box(Modifier.weight(1f)) { DeviceStatusWidget() } }
            s.widgetIds.forEach { HostedWidget(it) }
            Spacer(Modifier.weight(1f))
            val homeApps = apps.drop(4).take(s.gridCols * (s.gridRows - 3).coerceAtLeast(1))
            homeApps.chunked(s.gridCols).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { row.forEach { AppIcon(it, style, s.showLabels) } }
            }
            if (s.showDock) GlassBox(Modifier.fillMaxWidth(), radius = 32.dp) {
                Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) { apps.take(4).forEach { AppIcon(it, style, false) } }
            }
            Icon(Icons.Rounded.KeyboardArrowUp, "App drawer", Modifier.align(Alignment.CenterHorizontally).clickable { drawer = true }, tint = Color.White.copy(.7f))
        }
        AnimatedVisibility(drawer, enter = slideInVertically(spring(.85f, 350f)) { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            GlassBox(Modifier.fillMaxSize(), radius = 0.dp, alpha = .55f, blur = 36.dp) {
                LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Fixed(s.gridCols), Modifier.statusBarsPadding().navigationBarsPadding().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(apps.size) { AppIcon(apps[it], style, s.showLabels) }
                }
            }
        }
    }
}

/** Personalise > Launcher: set / switch the default home app. */
@Composable
fun LauncherPage(back: () -> Unit, preview: () -> Unit) {
    val ctx = LocalContext.current
    var held by remember { mutableStateOf(false) }
    val rm = remember { ctx.getSystemService(RoleManager::class.java) }
    held = rm.isRoleHeld(RoleManager.ROLE_HOME)
    val req = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { held = rm.isRoleHeld(RoleManager.ROLE_HOME) }
    SubPage("Launcher", back) {
        Text(if (held) "Glass Home is your default launcher." else "Glass Home is not your default launcher yet.", Modifier.padding(8.dp))
        Button({ if (rm.isRoleAvailable(RoleManager.ROLE_HOME)) req.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME)) }, Modifier.fillMaxWidth()) { Text("Set as default launcher") }
        OutlinedButton({ ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }, Modifier.fillMaxWidth()) { Text("Switch to another launcher (system settings)") }
        OutlinedButton(preview, Modifier.fillMaxWidth()) { Text("Preview launcher here") }
        Text("Long-press the home screen to return to Personalise. Swipe up for the app drawer.", Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
