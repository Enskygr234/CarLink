package com.carlink.app.music

import android.content.ContentUris
import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri
) {
    fun toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(uri.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .build()
        )
        .build()
}

/** Teyp hafızasındaki ve takılı USB bellek / SD karttaki şarkıları bulur. */
object MusicLibrary {
    var songs by mutableStateOf<List<Song>>(emptyList())
        private set
    var scanned by mutableStateOf(false)
        private set
    var scanning by mutableStateOf(false)
        private set

    private val artCache = HashMap<String, ImageBitmap?>()

    suspend fun scan(context: Context) = withContext(Dispatchers.IO) {
        scanning = true
        val found = mutableListOf<Song>()
        val volumes: List<Uri> = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.getExternalVolumeNames(context).map { MediaStore.Audio.Media.getContentUri(it) }
        } else listOf(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)

        val proj = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION
        )
        for (vol in volumes) {
            try {
                context.contentResolver.query(
                    vol, proj, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null,
                    "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
                )?.use { c ->
                    val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val iT = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val iAr = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val iAl = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val iD = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    while (c.moveToNext()) {
                        val id = c.getLong(iId)
                        val artist = c.getString(iAr)?.takeIf { it != "<unknown>" } ?: "Bilinmeyen sanatçı"
                        found += Song(
                            id = id,
                            title = c.getString(iT) ?: "Bilinmeyen şarkı",
                            artist = artist,
                            album = c.getString(iAl) ?: "",
                            durationMs = c.getLong(iD),
                            uri = ContentUris.withAppendedId(vol, id)
                        )
                    }
                }
            } catch (e: Exception) {
                // izin yok ya da birim okunamadı
            }
        }
        songs = found.distinctBy { it.uri }.sortedBy { it.title.lowercase() }
        scanned = true
        scanning = false
    }

    /** Şarkının albüm kapağı (dosyanın içinden). */
    suspend fun art(context: Context, uri: Uri?): ImageBitmap? {
        if (uri == null) return null
        val key = uri.toString()
        artCache[key]?.let { return it }
        if (artCache.containsKey(key)) return null
        val bmp = withContext(Dispatchers.IO) {
            try {
                val r = MediaMetadataRetriever()
                r.setDataSource(context, uri)
                val bytes = r.embeddedPicture
                r.release()
                if (bytes == null) null else {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
                }
            } catch (e: Exception) {
                null
            }
        }
        artCache[key] = bmp
        return bmp
    }
}
