package com.carlink.app.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat

/**
 * Telefondaki/teypteki herhangi bir müzik uygulamasını kontrol eder.
 * - Oynat/durdur/ileri/geri: izin gerekmez (medya tuşu gönderilir).
 * - Şarkı adı, sanatçı, kapak: "Bildirim erişimi" izni gerekir.
 */
object MediaRepo {
    var title by mutableStateOf("Müzik çalmıyor")
        private set
    var artist by mutableStateOf("")
        private set
    var playing by mutableStateOf(false)
        private set
    var art by mutableStateOf<ImageBitmap?>(null)
        private set
    var durationMs by mutableStateOf(0L)
        private set
    var hasAccess by mutableStateOf(false)
        private set

    private var state: PlaybackState? = null
    private var controller: MediaController? = null
    private var listening = false

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = applyMeta(metadata)
        override fun onPlaybackStateChanged(s: PlaybackState?) = applyState(s)
        override fun onSessionDestroyed() = pick(emptyList())
    }

    fun start(context: Context) {
        hasAccess = NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
        if (!hasAccess || listening) return
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        val cn = ComponentName(context, MediaListenerService::class.java)
        try {
            msm.addOnActiveSessionsChangedListener({ list -> pick(list ?: emptyList()) }, cn)
            pick(msm.getActiveSessions(cn))
            listening = true
        } catch (e: SecurityException) {
            hasAccess = false
        }
    }

    private fun pick(list: List<MediaController>) {
        controller?.unregisterCallback(callback)
        val c = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: list.firstOrNull()
        controller = c
        c?.registerCallback(callback)
        applyMeta(c?.metadata)
        applyState(c?.playbackState)
    }

    private fun applyMeta(m: MediaMetadata?) {
        if (m == null) {
            title = "Müzik çalmıyor"; artist = ""; art = null; durationMs = 0L
            return
        }
        title = m.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Bilinmeyen şarkı"
        artist = m.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: ""
        durationMs = m.getLong(MediaMetadata.METADATA_KEY_DURATION)
        val bmp: Bitmap? = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: m.getBitmap(MediaMetadata.METADATA_KEY_ART)
        art = bmp?.asImageBitmap()
    }

    private fun applyState(s: PlaybackState?) {
        state = s
        playing = s?.state == PlaybackState.STATE_PLAYING
    }

    /** Şu anki çalma konumu (ms). */
    fun positionMs(): Long {
        val s = state ?: return 0L
        var pos = s.position
        if (s.state == PlaybackState.STATE_PLAYING) {
            pos += ((SystemClock.elapsedRealtime() - s.lastPositionUpdateTime) * s.playbackSpeed).toLong()
        }
        return if (durationMs > 0) pos.coerceIn(0L, durationMs) else pos.coerceAtLeast(0L)
    }

    fun playPause(context: Context) {
        val c = controller
        if (c != null) {
            if (playing) c.transportControls.pause() else c.transportControls.play()
        } else {
            sendKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            playing = !playing
        }
    }

    fun next(context: Context) {
        controller?.transportControls?.skipToNext() ?: sendKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun previous(context: Context) {
        controller?.transportControls?.skipToPrevious() ?: sendKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    private fun sendKey(context: Context, code: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
}
