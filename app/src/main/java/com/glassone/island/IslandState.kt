package com.glassone.island

import android.app.PendingIntent
import android.graphics.Bitmap
import android.media.session.MediaController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

enum class Kind { MEDIA, CALL, TIMER, NAV, PROGRESS, CHARGING, BLUETOOTH }

data class IslandItem(
    val id: String, val pkg: String, val kind: Kind, val title: String, val text: String = "",
    val progress: Float? = null, val icon: Bitmap? = null, val launch: PendingIntent? = null,
    val controller: MediaController? = null, val playing: Boolean = false
)

/** Shared by the notification listener, the overlay service and the in-app widgets. */
object IslandState {
    val items = MutableStateFlow<List<IslandItem>>(emptyList())
    fun put(i: IslandItem) = items.update { l ->
        val idx = l.indexOfFirst { it.id == i.id }
        if (idx >= 0) l.toMutableList().also { it[idx] = i } else l + i
    }
    fun remove(id: String) = items.update { l -> l.filterNot { it.id == id } }
    fun removePrefix(p: String) = items.update { l -> l.filterNot { it.id.startsWith(p) } }
}
