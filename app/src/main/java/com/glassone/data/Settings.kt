package com.glassone.data

import android.content.Context
import androidx.compose.runtime.*
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val Context.ds by preferencesDataStore("glassone")

/** Every customisation the app can persist. Indexes refer to lists in ui/theme/Theme.kt etc. */
@Serializable
data class AppSettings(
    val palette: Int = 0, val font: Int = 0, val iconStyle: Int = 0,
    val darkMode: Int = 1,                 // 0 AMOLED, 1 Frosted dark, 2 Auto
    val fontScale: Float = 1f, val density: Float = 1f,
    val gridCols: Int = 4, val gridRows: Int = 5, val showDock: Boolean = true, val showLabels: Boolean = true,
    val fingerprint: Int = 0, val sounds: Int = 0,
    val edgeOn: Boolean = true, val edgeColor: Long = 0xFFD9A441, val edgeThickness: Float = 4f, val edgeAnim: Int = 0,
    val clockFace: Int = 1, val depthOn: Boolean = true, val overlap: Float = 0.35f, val backdropBlur: Float = 18f,
    val leftShortcut: String = "camera", val rightShortcut: String = "calculator",
    val wallpaper: String? = null,
    val glassAlpha: Float = 0.28f, val glassTint: Int = 0, val glassGlow: Boolean = true,
    val glassRadius: Float = 28f, val glassBlur: Float = 24f,
    val widgetIds: List<Int> = emptyList(),
    val apiKey: String = "", val model: String = "claude-sonnet-5-5"
)

/** Single source of truth. Compose-observable; persisted as JSON in DataStore. */
object Store {
    var s by mutableStateOf(AppSettings()); private set
    var backup by mutableStateOf<AppSettings?>(null); private set   // non-null while "Preview Live" is active

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val KEY = stringPreferencesKey("settings")
    private lateinit var app: Context
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init(c: Context) {
        app = c.applicationContext
        runBlocking {
            app.ds.data.first()[KEY]?.let { raw ->
                s = runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
            }
        }
    }
    fun update(f: (AppSettings) -> AppSettings) { backup = null; s = f(s); persist() }
    fun preview(n: AppSettings) { if (backup == null) backup = s; s = n }
    fun revert() { backup?.let { s = it }; backup = null }
    fun apply(n: AppSettings) { backup = null; s = n; persist() }
    private fun persist() { val snap = s; scope.launch { app.ds.edit { it[KEY] = json.encodeToString(AppSettings.serializer(), snap) } } }
}
