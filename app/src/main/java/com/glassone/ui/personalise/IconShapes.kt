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

enum class IconStyle(val label: String) {
    Squircle("One UI Squircle"), Frosted("Frosted Glass Tile"), Bronze("Dark Gold / Bronze Tinted"), Circle("Circle"),
    Teardrop("Teardrop"), Hexagon("Rounded Hexagon"), Pebble("Pebble / Organic Blob"), Shield("Shield / Crest"),
    Octagon("Octagon"), Neon("Neon Outline / Wireframe"), Chrome("Liquid Metal / Chrome"), Glyph("Minimal Glyph (no container)")
}

val PreviewIcons: List<ImageVector> get() = listOf(Icons.Rounded.CameraAlt, Icons.Rounded.SportsEsports, Icons.Rounded.GraphicEq)

private val superellipse = GenericShape { size, _ ->
    val n = 4.5; val steps = 72
    for (i in 0..steps) {
        val a = 2 * PI * i / steps; val c = cos(a); val s = sin(a)
        val x = size.width / 2f * (1f + (sign(c) * abs(c).pow(2.0 / n)).toFloat())
        val y = size.height / 2f * (1f + (sign(s) * abs(s).pow(2.0 / n)).toFloat())
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun roundedPoly(n: Int, rot: Double, r: Float) = GenericShape { size, _ ->
    val cx = size.width / 2; val cy = size.height / 2; val rad = min(cx, cy)
    val v = List(n) { i -> val a = rot + 2 * PI * i / n; Offset((cx + rad * cos(a)).toFloat(), (cy + rad * sin(a)).toFloat()) }
    for (i in 0 until n) {
        val cur = v[i]; val prev = v[(i + n - 1) % n]; val next = v[(i + 1) % n]
        val p = cur + (prev - cur) * r; val q = cur + (next - cur) * r
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        quadraticTo(cur.x, cur.y, q.x, q.y)
    }
    close()
}

private val pebble = GenericShape { s, _ ->
    val w = s.width; val h = s.height
    moveTo(.5f * w, .02f * h)
    cubicTo(.82f * w, 0f, 1f * w, .30f * h, .97f * w, .58f * h)
    cubicTo(.95f * w, .86f * h, .68f * w, 1f * h, .42f * w, .97f * h)
    cubicTo(.12f * w, .94f * h, 0f, .70f * h, .03f * w, .40f * h)
    cubicTo(.06f * w, .12f * h, .25f * w, .04f * h, .5f * w, .02f * h)
    close()
}
private val shield = GenericShape { s, _ ->
    val w = s.width; val h = s.height
    moveTo(.5f * w, 0f); lineTo(.92f * w, .12f * h); lineTo(.92f * w, .50f * h)
    cubicTo(.92f * w, .78f * h, .70f * w, .92f * h, .5f * w, h)
    cubicTo(.30f * w, .92f * h, .08f * w, .78f * h, .08f * w, .50f * h)
    lineTo(.08f * w, .12f * h); close()
}

fun shapeOf(s: IconStyle): Shape = when (s) {
    IconStyle.Squircle, IconStyle.Frosted, IconStyle.Bronze, IconStyle.Chrome -> superellipse
    IconStyle.Circle, IconStyle.Glyph -> CircleShape
    IconStyle.Teardrop -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 6, bottomStartPercent = 50)
    IconStyle.Hexagon -> roundedPoly(6, -PI / 2, .28f)
    IconStyle.Pebble -> pebble
    IconStyle.Shield -> shield
    IconStyle.Octagon -> roundedPoly(8, -PI / 8, .12f)
    IconStyle.Neon -> RoundedCornerShape(30)
}

/** Container for any icon content (vector in previews, app bitmap in launcher). */
@Composable
fun IconTile(style: IconStyle, size: Dp = 56.dp, accent: Color = MaterialTheme.colorScheme.primary, content: @Composable () -> Unit) {
    val shape = shapeOf(style)
    val bg: Brush? = when (style) {
        IconStyle.Frosted -> SolidColor(Color.White.copy(.14f))
        IconStyle.Bronze -> Brush.verticalGradient(listOf(Color(0xFF6B4724), Color(0xFF2B1B0D)))
        IconStyle.Chrome -> Brush.verticalGradient(listOf(Color(0xFFF5F7FA), Color(0xFF8A94A3), Color(0xFFDCE1E8), Color(0xFF6C7686)))
        IconStyle.Neon, IconStyle.Glyph -> null
        else -> SolidColor(accent.copy(.2f))
    }
    val border = when (style) {
        IconStyle.Frosted -> BorderStroke(1.dp, Color.White.copy(.35f))
        IconStyle.Neon -> BorderStroke(2.dp, accent)
        IconStyle.Chrome -> BorderStroke(1.dp, Color.White.copy(.7f))
        else -> null
    }
    val tint = when (style) { IconStyle.Bronze -> Color(0xFFF1C27A); IconStyle.Chrome -> Color(0xFF1B1F27); else -> accent }
    var m = Modifier.size(size)
    if (style == IconStyle.Neon) m = m.shadow(10.dp, shape, ambientColor = accent, spotColor = accent)
    if (style != IconStyle.Glyph) m = m.clip(shape)
    if (bg != null) m = m.background(bg)
    if (border != null) m = m.border(border, shape)
    Box(m, contentAlignment = Alignment.Center) { CompositionLocalProvider(LocalContentColor provides tint, content = content) }
}

@Composable
fun IconTriple(style: IconStyle, size: Dp = 48.dp, accent: Color = MaterialTheme.colorScheme.primary) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PreviewIcons.forEach { v -> IconTile(style, size, accent) { Icon(v, null, Modifier.size(size * 0.5f)) } }
    }
}
