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

import com.glassone.ui.personalise.IconStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@Serializable
data class Preset(
    val name: String = "Custom", val description: String = "", val palette: Int = 0, val font: Int = 0, val iconStyle: Int = 0,
    val clockFace: Int = 1, val glassAlpha: Float = .28f, val glassTint: Int = 0, val depthOn: Boolean = true, val darkMode: Int = 1,
    val edgeColor: String = "#D9A441", val edgeAnim: Int = 0, val fingerprint: Int = 0
)
@Serializable
data class AiReply(val reply: String = "", val presets: List<Preset> = emptyList())

/** Maps a preset onto the app state (all values clamped, so bad model output can't crash the UI). */
fun AppSettings.with(p: Preset) = copy(
    palette = p.palette.coerceIn(0, Palettes.lastIndex), font = p.font.coerceIn(0, Fonts.lastIndex),
    iconStyle = p.iconStyle.coerceIn(0, IconStyle.entries.lastIndex), clockFace = p.clockFace.coerceIn(0, 9),
    glassAlpha = p.glassAlpha.coerceIn(.05f, .8f), glassTint = p.glassTint.coerceIn(0, 2), depthOn = p.depthOn,
    darkMode = p.darkMode.coerceIn(0, 2), edgeAnim = p.edgeAnim.coerceIn(0, 2), fingerprint = p.fingerprint.coerceIn(0, 4),
    edgeColor = runCatching { android.graphics.Color.parseColor(p.edgeColor).toLong() and 0xFFFFFFFFL }.getOrDefault(edgeColor)
)

object ClaudeClient {
    private val http = OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val SYSTEM = """You design themes for an Android launcher. Reply with ONLY a JSON object, no markdown:
{"reply":"one friendly sentence","presets":[ up to 3 objects ]}
Each preset: {"name":str,"description":str,"palette":int,"font":int,"iconStyle":int,"clockFace":int,"glassAlpha":0.05-0.8,"glassTint":int,"depthOn":bool,"darkMode":int,"edgeColor":"#RRGGBB","edgeAnim":int,"fingerprint":int}
palette: ${Palettes.mapIndexed { i, p -> "$i=${p.name}" }.joinToString()}
font: ${Fonts.mapIndexed { i, p -> "$i=${p.name}" }.joinToString()}
iconStyle: ${IconStyle.entries.joinToString { "${it.ordinal}=${it.label}" }}
clockFace: 0 stacked bold,1 wide minimal,2 analog+dots,3 split,4 editorial serif,5 vertical ribbon,6 neon outline,7 glass card,8 dual timezone,9 word clock
glassTint: 0 bronze,1 obsidian,2 clear. darkMode: 0 AMOLED,1 frosted dark,2 auto. edgeAnim: 0 pulse,1 chase,2 breathe. fingerprint: 0 gold pulse,1 ripple,2 starlight,3 cyber ring,4 none."""

    suspend fun ask(key: String, model: String, history: List<Pair<String, String>>): AiReply = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("model", model); put("max_tokens", 1500); put("system", SYSTEM)
            putJsonArray("messages") { history.dropWhile { it.first == "assistant" }.forEach { (r, t) -> addJsonObject { put("role", r); put("content", t) } } }
        }.toString()
        val req = Request.Builder().url("https://api.anthropic.com/v1/messages")
            .header("x-api-key", key).header("anthropic-version", "2023-06-01").header("content-type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType())).build()
        http.newCall(req).execute().use { resp ->
            val txt = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}: ${txt.take(140)}")
            val out = json.parseToJsonElement(txt).jsonObject["content"]!!.jsonArray.joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull.orEmpty() }
            json.decodeFromString<AiReply>(out.substring(out.indexOf('{'), out.lastIndexOf('}') + 1))
        }
    }
}

/** Works with no API key: keyword -> preset mapping, 3 variants. */
object OfflineGenerator {
    private fun has(q: String, vararg k: String) = k.any { q.contains(it) }
    fun generate(prompt: String): AiReply {
        val q = prompt.lowercase()
        val pal = when { has(q, "blue", "ocean", "sea", "royal") -> 2; has(q, "green", "emerald", "forest", "mint") -> 3; has(q, "red", "crimson", "blood", "rose") -> 4
            has(q, "mono", "grey", "gray", "white", "minimal") -> 5; has(q, "obsidian", "silver", "steel") -> 1; else -> 0 }
        val font = when { has(q, "serif", "editorial", "elegant") -> 1; has(q, "mono", "code", "hacker") -> 2; has(q, "hand", "script") -> 3; has(q, "bold", "heavy") -> 4; has(q, "thin", "light", "airy") -> 5; else -> 0 }
        val icon = when { has(q, "circle", "round") -> 3; has(q, "hex") -> 5; has(q, "neon", "cyber", "wire") -> 9; has(q, "chrome", "metal") -> 10; has(q, "glyph", "minimal") -> 11
            has(q, "shield", "gothic", "crest") -> 7; has(q, "octagon") -> 8; has(q, "glass", "frost") -> 1; has(q, "tear") -> 4; has(q, "blob", "pebble") -> 6; has(q, "gold", "bronze") -> 2; else -> 0 }
        val face = when { has(q, "neon") -> 6; has(q, "serif", "editorial") -> 4; has(q, "analog") -> 2; has(q, "word") -> 9; has(q, "glass") -> 7; has(q, "ribbon", "vertical") -> 5
            has(q, "dual", "zone") -> 8; has(q, "split") -> 3; has(q, "stack", "bold") -> 0; else -> 1 }
        val edge = listOf("#D9A441", "#B8C0CC", "#4F7CFF", "#2ECC8F", "#E5484D", "#FFFFFF")[pal]
        val n = Palettes[pal].name
        val base = Preset(n, "Matched to \"${prompt.take(40)}\"", pal, font, icon, face, .28f, if (pal == 1) 1 else 0, true, 1, edge, 0, 0)
        return AiReply("Here are three directions based on your idea:", listOf(
            base, base.copy(name = "$n - Bold", description = "Higher glass opacity, chase edge light", glassAlpha = .45f, edgeAnim = 1, fingerprint = 3, clockFace = if (face == 1) 0 else face),
            base.copy(name = "$n - Soft", description = "Clear airy glass on AMOLED black", glassAlpha = .14f, glassTint = 2, darkMode = 0, edgeAnim = 2, fingerprint = 1)))
    }
}
