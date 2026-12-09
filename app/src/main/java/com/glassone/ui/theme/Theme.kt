package com.glassone.ui.theme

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

data class Palette(val name: String, val accent: Color, val accent2: Color)
val Palettes = listOf(
    Palette("Warm Gold / Bronze", Color(0xFFD9A441), Color(0xFF8C5A2B)),
    Palette("Obsidian Glass", Color(0xFFB8C0CC), Color(0xFF3A4150)),
    Palette("Royal Blue", Color(0xFF4F7CFF), Color(0xFF1E3A8A)),
    Palette("Emerald", Color(0xFF2ECC8F), Color(0xFF0B6E4F)),
    Palette("Crimson", Color(0xFFE5484D), Color(0xFF7A1018)),
    Palette("Monochrome", Color(0xFFE6E6E6), Color(0xFF555555)),
)

data class AppFont(val name: String, val family: FontFamily, val weight: FontWeight, val spacing: Float)
val Fonts = listOf(
    AppFont("One UI Sans", FontFamily.SansSerif, FontWeight.Medium, 0f),
    AppFont("Editorial Serif", FontFamily.Serif, FontWeight.Normal, 0f),
    AppFont("Mono", FontFamily.Monospace, FontWeight.Normal, 0f),
    AppFont("Handwritten", FontFamily.Cursive, FontWeight.Normal, 0f),
    AppFont("Black Wide", FontFamily.SansSerif, FontWeight.Black, 1.5f),
    AppFont("Light Airy", FontFamily.SansSerif, FontWeight.Light, 2f),
)

@Composable
fun GlassOneTheme(surface: Boolean = true, content: @Composable () -> Unit) {
    val s = Store.s
    val p = Palettes[s.palette.coerceIn(Palettes.indices)]
    val dark = if (s.darkMode == 2) isSystemInDarkTheme() else true
    val bg = when { !dark -> Color(0xFFF3F3F7); s.darkMode == 0 -> Color.Black; else -> Color(0xFF0E1320) }
    val surf = when { !dark -> Color.White; s.darkMode == 0 -> Color(0xFF121212); else -> Color(0xFF1B2030) }
    val scheme = if (dark) darkColorScheme(
        primary = p.accent, onPrimary = Color.Black, secondary = p.accent2, background = bg, surface = surf,
        onBackground = Color.White, onSurface = Color.White, surfaceVariant = surf, onSurfaceVariant = Color(0xFFB8BCC8)
    ) else lightColorScheme(primary = p.accent2, secondary = p.accent, background = bg, surface = surf)

    val font = Fonts[s.font.coerceIn(Fonts.indices)]
    fun TextStyle.fx() = copy(fontFamily = font.family, letterSpacing = font.spacing.sp, fontWeight = font.weight)
    val b = Typography()
    val typo = b.copy(
        headlineLarge = b.headlineLarge.fx(), headlineMedium = b.headlineMedium.fx(), titleLarge = b.titleLarge.fx(),
        titleMedium = b.titleMedium.fx(), titleSmall = b.titleSmall.fx(), bodyLarge = b.bodyLarge.fx(),
        bodyMedium = b.bodyMedium.fx(), bodySmall = b.bodySmall.fx(), labelLarge = b.labelLarge.fx(), labelMedium = b.labelMedium.fx()
    )
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * s.density, d.fontScale * s.fontScale)) {
        MaterialTheme(colorScheme = scheme, typography = typo) {
            if (surface) Surface(Modifier.fillMaxSize(), color = bg, contentColor = scheme.onBackground, content = content)
            else CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
        }
    }
}
