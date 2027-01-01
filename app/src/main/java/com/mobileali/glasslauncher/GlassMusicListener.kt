package com.mobileali.glasslauncher

import android.content.ComponentName
import android.graphics.Bitmap
import android.service.notification.NotificationListenerService
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.MediaMetadata
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class MusicSnapshot(
    val title: String = "",
    val artist: String = "",
    val playing: Boolean = false,
    val artwork: Bitmap? = null,
    val available: Boolean = false
)

object MusicSessionBridge {
    var snapshot by mutableStateOf(MusicSnapshot())
        private set
    var controller: MediaController? = null
        private set

    fun update(value: MediaController?) {
        controller = value
        if (value == null) {
            snapshot = MusicSnapshot()
            return
        }
        val metadata = value.metadata
        val state = value.playbackState
        snapshot = MusicSnapshot(
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty(),
            playing = state?.state == PlaybackState.STATE_PLAYING,
            artwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART),
            available = true
        )
    }

    fun toggle() {
        val c = controller ?: return
        if (snapshot.playing) c.transportControls.pause() else c.transportControls.play()
    }
    fun next() { controller?.transportControls?.skipToNext() }
    fun previous() { controller?.transportControls?.skipToPrevious() }
}

class GlassMusicListener : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private var activeController: MediaController? = null
    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            activeController?.let(MusicSessionBridge::update)
        }
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            activeController?.let(MusicSessionBridge::update)
        }
        override fun onSessionDestroyed() {
            MusicSessionBridge.update(null)
            refreshSessions()
        }
    }

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener {
        refreshSessions(it)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val manager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        runCatching {
            manager.addOnActiveSessionsChangedListener(
                sessionsChanged, ComponentName(this, GlassMusicListener::class.java), handler
            )
        }
        refreshSessions()
    }

    private fun refreshSessions(list: List<MediaController>? = null) {
        val manager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        val sessions = list ?: runCatching {
            manager.getActiveSessions(ComponentName(this, GlassMusicListener::class.java))
        }.getOrNull().orEmpty()
        val chosen = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
        if (activeController != chosen) {
            activeController?.unregisterCallback(callback)
            activeController = chosen
            activeController?.registerCallback(callback, handler)
        }
        MusicSessionBridge.update(activeController)
    }

    override fun onListenerDisconnected() {
        runCatching {
            val manager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            manager.removeOnActiveSessionsChangedListener(sessionsChanged)
        }
        activeController?.unregisterCallback(callback)
        activeController = null
        MusicSessionBridge.update(null)
        super.onListenerDisconnected()
    }
}
