package com.glassone.ui.lockscreen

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

import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val ones = listOf("zero","one","two","three","four","five","six","seven","eight","nine","ten","eleven","twelve","thirteen",
    "fourteen","fifteen","sixteen","seventeen","eighteen","nineteen")
private val tens = listOf("", "", "twenty", "thirty", "forty", "fifty")
private fun words(n: Int) = if (n < 20) ones[n] else tens[n / 10] + if (n % 10 > 0) " ${ones[n % 10]}" else ""

val ClockFaceNames = listOf("Stacked bold", "Wide minimal", "Analog + dots", "Split", "Editorial serif",
    "Vertical ribbon", "Neon outline", "Glass card", "Dual timezone", "Word clock")

/** Ten lock-screen clock faces. Weather/sun/AQI values are demo data - plug a weather API in for real values. */
@Composable
fun ClockFace(face: Int, now: ZonedDateTime, color: Color, modifier: Modifier = Modifier, fontIdx: Int = Store.s.font) {
    val f = Fonts[fontIdx.coerceIn(Fonts.indices)]
    val hh = "%02d".format(now.hour); val mm = "%02d".format(now.minute)
    val date = now.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
    fun t(size: Int, w: FontWeight = FontWeight.Bold) = TextStyle(fontFamily = f.family, fontWeight = w, fontSize = size.sp,
        color = color, letterSpacing = f.spacing.sp, lineHeight = (size * .9f).sp)
    val blur = Store.s.backdropBlur.dp
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        when (face) {
            0 -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(hh, style = t(150)); Text(mm, style = t(150)) }
            1 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$hh:$mm", style = t(112, FontWeight.Medium))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(date, style = t(20, FontWeight.Normal)); Spacer(Modifier.width(16.dp))
                    Icon(Icons.Rounded.WbCloudy, null, tint = color); Spacer(Modifier.width(4.dp)); Text("27°", style = t(20, FontWeight.Normal))
                }
                Spacer(Modifier.height(16.dp))
                GlassBox(Modifier.fillMaxWidth().padding(horizontal = 24.dp), blur = blur) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.WbTwilight, null, tint = color); Text("  AM 06:48", style = t(18, FontWeight.Normal)) }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.NightsStay, null, tint = color); Text("  PM 06:48", style = t(18, FontWeight.Normal)) }
                        }
                        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(progress = { .6f }, Modifier.fillMaxSize(), color = color, trackColor = color.copy(.2f))
                            Text("15", style = t(18, FontWeight.Normal))
                        }
                        Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(.12f)), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("28", style = t(18, FontWeight.Normal)); Icon(Icons.Rounded.Thermostat, null, tint = color, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
            2 -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Canvas(Modifier.size(170.dp)) {
                    val c = center; val r = size.minDimension / 2
                    drawCircle(color.copy(.25f), r, style = Stroke(3f))
                    val m = now.minute + now.second / 60f; val h = (now.hour % 12) + m / 60f
                    fun hand(deg: Float, len: Float, w: Float) {
                        val a = Math.toRadians(deg - 90.0)
                        drawLine(color, c, Offset(c.x + (len * cos(a)).toFloat(), c.y + (len * sin(a)).toFloat()), w, StrokeCap.Round)
                    }
                    hand(h * 30f, r * .5f, 12f); hand(m * 6f, r * .78f, 7f); drawCircle(color, 8f, c)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) { r -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { repeat(3) { c ->
                        Box(Modifier.size(16.dp).clip(CircleShape).background(color.copy(if (r * 3 + c < now.dayOfMonth % 9 + 1) 1f else .2f))) } } }
                }
            }
            3 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$hh:$mm", style = t(96))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { repeat(3) { Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(.15f))) } }
            }
            4 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val s = TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Light, fontSize = 120.sp, color = color, lineHeight = 108.sp)
                Text(hh, style = s)
                Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.width(60.dp).height(2.dp).background(color)); Spacer(Modifier.width(12.dp)); Text(date.uppercase(), style = t(14, FontWeight.Normal)) }
                Text(mm, style = s)
            }
            5 -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Box(Modifier.width(3.dp).height(300.dp).background(Brush.verticalGradient(listOf(Color.Transparent, color, Color.Transparent))))
                Text("${hh[0]}\n${hh[1]}\n${mm[0]}\n${mm[1]}", style = t(72).copy(lineHeight = 70.sp))
            }
            6 -> Text("$hh:$mm", style = t(112).copy(drawStyle = Stroke(width = 4f), shadow = Shadow(color.copy(.9f), Offset.Zero, 28f)))
            7 -> GlassBox(Modifier.padding(24.dp), blur = blur) {
                Column(Modifier.padding(horizontal = 40.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$hh:$mm", style = t(84)); Text(date, style = t(18, FontWeight.Normal))
                }
            }
            8 -> Row(horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                listOf("Local" to now, "London" to now.withZoneSameInstant(ZoneId.of("Europe/London"))).forEach { (l, z) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(z.format(DateTimeFormatter.ofPattern("HH:mm")), style = t(56)); Text(l.uppercase(), style = t(14, FontWeight.Normal))
                    }
                }
            }
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val h12 = if (now.hour % 12 == 0) 12 else now.hour % 12
                val m = now.minute
                Text("it is", style = t(22, FontWeight.Normal))
                Text(words(h12), style = t(84))
                Text(when { m == 0 -> "o'clock"; m < 10 -> "oh ${ones[m]}"; else -> words(m) }, style = t(64).copy(color = color.copy(.55f)))
            }
        }
    }
}
