package com.glassone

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

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.glassone.ai.ClaudeStudioScreen
import com.glassone.island.IslandSetupScreen
import com.glassone.ui.launcher.LauncherPage
import com.glassone.ui.launcher.LauncherScreen
import com.glassone.ui.lockscreen.LockScreenEditor
import com.glassone.ui.personalise.*
import com.glassone.widgets.WidgetStudioScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GlassOneTheme {
                CompositionLocalProvider(LocalWallpaper provides rememberWallpaper()) { AppNav() }
            }
        }
    }
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(nav, "home", Modifier.fillMaxSize(),
        enterTransition = { slideInHorizontally(spring(.85f, 400f)) { it / 4 } + fadeIn() },
        exitTransition = { fadeOut(tween(150)) },
        popEnterTransition = { fadeIn() },
        popExitTransition = { slideOutHorizontally(spring(.85f, 400f)) { it / 4 } + fadeOut() }) {
        composable("home") { PersonaliseScreen { nav.navigate(it) } }
        composable("wallpaper") { WallpaperPage(back) }
        composable("fonts") { FontsPage(back) }
        composable("colours") { ColoursPage(back) }
        composable("icons") { IconsPage(back) }
        composable("lock") { LockScreenEditor(back) }
        composable("display") { DisplayPage(back) }
        composable("layout") { LayoutPage(back) }
        composable("fingerprint") { FingerprintPage(back) }
        composable("sounds") { SoundsPage(back) }
        composable("dark") { DarkPage(back) }
        composable("edge") { EdgePage(back) }
        composable("widgets") { WidgetStudioScreen(back) }
        composable("ai") { ClaudeStudioScreen(back) }
        composable("island") { IslandSetupScreen(back) }
        composable("launcher") { LauncherPage(back) { nav.navigate("launcherPreview") } }
        composable("launcherPreview") { LauncherScreen { back() } }
    }
}
