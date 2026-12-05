package com.carlink.app.music

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

/** Arayüzden PlaybackService'teki çalara erişim. */
object LocalPlayer {
    private var controller: MediaController? = null
    private var connecting = false

    var title by mutableStateOf("")
        private set
    var artist by mutableStateOf("")
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var hasMedia by mutableStateOf(false)
        private set
    var durationMs by mutableStateOf(0L)
        private set
    var currentUri by mutableStateOf<Uri?>(null)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var repeatAll by mutableStateOf(true)
        private set

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync()
    }

    fun connect(context: Context) {
        if (controller != null || connecting) return
        connecting = true
        val app = context.applicationContext
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            connecting = false
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                sync()
            } catch (e: Exception) {
                controller = null
            }
        }, ContextCompat.getMainExecutor(app))
    }

    private fun sync() {
        val c = controller ?: return
        val md = c.mediaMetadata
        title = md.title?.toString() ?: ""
        artist = md.artist?.toString() ?: ""
        isPlaying = c.isPlaying
        hasMedia = c.mediaItemCount > 0
        durationMs = c.duration.takeIf { it > 0 } ?: 0L
        currentUri = c.currentMediaItem?.localConfiguration?.uri
        shuffle = c.shuffleModeEnabled
        repeatAll = c.repeatMode == Player.REPEAT_MODE_ALL
    }

    fun positionMs(): Long = controller?.currentPosition ?: 0L

    fun play(songs: List<Song>, startIndex: Int, shuffled: Boolean = false) {
        val c = controller ?: return
        c.setMediaItems(songs.map { it.toMediaItem() }, startIndex.coerceIn(0, (songs.size - 1).coerceAtLeast(0)), 0L)
        c.shuffleModeEnabled = shuffled
        c.repeatMode = Player.REPEAT_MODE_ALL
        c.prepare()
        c.play()
    }

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() { controller?.seekToNext() }
    fun previous() { controller?.seekToPrevious() }
    fun seekTo(ms: Long) { controller?.seekTo(ms) }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun toggleRepeat() {
        val c = controller ?: return
        c.repeatMode = if (c.repeatMode == Player.REPEAT_MODE_ALL) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_ALL
    }
}
