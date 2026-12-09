package com.glassone.island

import android.app.Notification
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap

/** Turns ongoing third-party notifications and active media sessions into island items. */
class IslandListener : NotificationListenerService() {
    private lateinit var msm: MediaSessionManager
    private val cn by lazy { ComponentName(this, IslandListener::class.java) }
    private val cbs = mutableMapOf<MediaController, MediaController.Callback>()
    private val sessionsCb = MediaSessionManager.OnActiveSessionsChangedListener { syncMedia(it ?: emptyList()) }

    override fun onListenerConnected() {
        msm = getSystemService(MediaSessionManager::class.java)
        runCatching {
            msm.addOnActiveSessionsChangedListener(sessionsCb, cn)
            syncMedia(msm.getActiveSessions(cn))
        }
        activeNotifications?.forEach { handle(it) }
    }
    override fun onListenerDisconnected() { runCatching { msm.removeOnActiveSessionsChangedListener(sessionsCb) }; IslandState.removePrefix("n:"); IslandState.removePrefix("m:") }
    override fun onNotificationPosted(sbn: StatusBarNotification) = handle(sbn)
    override fun onNotificationRemoved(sbn: StatusBarNotification) { IslandState.remove("n:${sbn.key}") }

    private fun syncMedia(list: List<MediaController>) {
        cbs.forEach { (c, cb) -> runCatching { c.unregisterCallback(cb) } }; cbs.clear()
        IslandState.removePrefix("m:")
        list.forEach { c ->
            val st = c.playbackState?.state
            if (st == PlaybackState.STATE_NONE || st == PlaybackState.STATE_STOPPED || st == null) return@forEach
            val md = c.metadata
            val icon = runCatching { md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: packageManager.getApplicationIcon(c.packageName).toBitmap(96, 96) }.getOrNull()
            IslandState.put(IslandItem("m:${c.packageName}", c.packageName, Kind.MEDIA,
                md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Playing",
                md?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(), icon = icon, launch = c.sessionActivity,
                controller = c, playing = st == PlaybackState.STATE_PLAYING))
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) { runCatching { syncMedia(msm.getActiveSessions(cn)) } }
                override fun onMetadataChanged(metadata: MediaMetadata?) { runCatching { syncMedia(msm.getActiveSessions(cn)) } }
            }
            c.registerCallback(cb); cbs[c] = cb
        }
    }

    private fun handle(sbn: StatusBarNotification) {
        val n = sbn.notification; val ex = n.extras; val cat = n.category
        if (sbn.packageName == packageName || cat == Notification.CATEGORY_TRANSPORT) return
        val max = ex.getInt(Notification.EXTRA_PROGRESS_MAX); val prog = ex.getInt(Notification.EXTRA_PROGRESS)
        val kind = when {
            cat == Notification.CATEGORY_CALL -> Kind.CALL
            cat == Notification.CATEGORY_NAVIGATION -> Kind.NAV
            cat == Notification.CATEGORY_STOPWATCH || cat == Notification.CATEGORY_ALARM || ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) -> Kind.TIMER
            max > 0 -> Kind.PROGRESS
            else -> return
        }
        if (n.flags and Notification.FLAG_ONGOING_EVENT == 0 && kind != Kind.CALL) return
        val label = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString() }.getOrDefault(sbn.packageName)
        val icon = runCatching { n.getLargeIcon()?.loadDrawable(this)?.toBitmap(96, 96) ?: packageManager.getApplicationIcon(sbn.packageName).toBitmap(96, 96) }.getOrNull()
        IslandState.put(IslandItem("n:${sbn.key}", sbn.packageName, kind,
            ex.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: label,
            ex.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
            progress = if (max > 0) prog / max.toFloat() else null, icon = icon, launch = n.contentIntent))
    }
}
