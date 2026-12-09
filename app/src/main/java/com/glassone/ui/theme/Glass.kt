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

import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The current wallpaper, provided once at the root so GlassBox can blur "what is behind it". */
val LocalWallpaper = compositionLocalOf<ImageBitmap?> { null }

/** Built-in wallpaper with a bright "blade" so the depth effect has something to cut out. */
val DefaultWallpaper: ImageBitmap by lazy {
    val w = 720; val h = 1560
    val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(b)
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.shader = android.graphics.LinearGradient(0f, 0f, 0f, h.toFloat(),
        intArrayOf(0xFF05070C.toInt(), 0xFF14110C.toInt(), 0xFF000000.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    fun glow(x: Float, y: Float, r: Float, col: Int) {
        p.shader = android.graphics.RadialGradient(x, y, r, col, 0x00000000, android.graphics.Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, p)
    }
    glow(540f, 420f, 420f, 0x66D9A441); glow(160f, 1180f, 380f, 0x558C5A2B); glow(600f, 1300f, 320f, 0x44304A8A)
    p.shader = null; p.color = 0xFFE8C98A.toInt()
    c.drawRoundRect(342f, 380f, 378f, 1150f, 14f, 14f, p)
    c.drawRoundRect(230f, 600f, 490f, 636f, 14f, 14f, p)
    p.color = 0xFF8C5A2B.toInt()
    c.drawCircle(360f, 1210f, 70f, p)
    b.asImageBitmap()
}

fun decodeWallpaper(path: String, limit: Int = 1600): ImageBitmap? {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, o)
    var sample = 1
    while (o.outHeight / sample > limit) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
}

@Composable
fun rememberWallpaper(): ImageBitmap {
    val path = Store.s.wallpaper
    val bmp by produceState(DefaultWallpaper, path) {
        value = withContext(Dispatchers.IO) { path?.let { decodeWallpaper(it) } } ?: DefaultWallpaper
    }
    return bmp
}

@Composable
fun WallpaperLayer(modifier: Modifier = Modifier.fillMaxSize()) {
    LocalWallpaper.current?.let { Image(it, null, modifier, contentScale = ContentScale.Crop) }
}

private val Tints = listOf(Color(0xFF3B2A1A), Color(0xFF080B12), Color(0xFFFFFFFF)) // bronze, obsidian, clear

/**
 * Real frosted glass: draws a blurred copy of the wallpaper aligned to the screen behind the content,
 * then a tint, then a glowing hairline border.
 */
@Composable
fun GlassBox(
    modifier: Modifier = Modifier,
    alpha: Float = Store.s.glassAlpha,
    radius: Dp = Store.s.glassRadius.dp,
    blur: Dp = Store.s.glassBlur.dp,
    tint: Int = Store.s.glassTint,
    glow: Boolean = Store.s.glassGlow,
    content: @Composable BoxScope.() -> Unit
) {
    val wp = LocalWallpaper.current
    val shape = RoundedCornerShape(radius)
    var pos by remember { mutableStateOf(Offset.Zero) }
    val win = LocalWindowInfo.current.containerSize
    val d = LocalDensity.current
    val accent = MaterialTheme.colorScheme.primary
    val border: Brush = if (glow) Brush.linearGradient(listOf(accent.copy(.8f), Color.White.copy(.15f), accent.copy(.5f)))
    else SolidColor(Color.White.copy(.18f))
    Box(modifier.onGloballyPositioned { pos = it.positionInRoot() }.clip(shape).border(1.dp, border, shape)) {
        if (wp != null) Image(
            wp, null,
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
                .requiredSize(with(d) { win.width.toDp() }, with(d) { win.height.toDp() })
                .offset { IntOffset(-pos.x.roundToInt(), -pos.y.roundToInt()) }
                .blur(blur, BlurredEdgeTreatment.Unbounded),
            contentScale = ContentScale.Crop
        )
        Box(Modifier.matchParentSize().background(Tints[tint.coerceIn(0, 2)].copy(alpha = alpha)))
        content()
    }
}

/** One UI style spring "press" feedback + click. */
fun Modifier.pressable(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) .96f else 1f, spring(.55f, 600f), label = "press")
    this.graphicsLayer { scaleX = sc; scaleY = sc }.clickable(src, null, onClick = onClick)
}

/** Lays [content] out at refW x refH and scales it down - used for live thumbnails. */
@Composable
fun Scaled(scale: Float, refW: Dp, refH: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.size(refW * scale, refH * scale).clipToBounds()) {
        Box(Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(refW, refH)
            .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0f, 0f) }) { content() }
    }
}

@Composable
fun ScaledFit(refW: Dp, refH: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier.aspectRatio(refW / refH)) { Scaled(maxWidth / refW, refW, refH, content = content) }
}

@Composable
fun rememberNow(): State<java.time.ZonedDateTime> = produceState(java.time.ZonedDateTime.now()) {
    while (true) { value = java.time.ZonedDateTime.now(); kotlinx.coroutines.delay(1000) }
}
