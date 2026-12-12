package com.mymusic.app

import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: Uri,
    val durationMs: Long,
    val albumId: Long,
    val artUrl: String? = null,
    val streamUrl: String? = null,
    val downloadUrl: String? = null
) {
    val artUri: Uri
        get() = ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"), albumId
        )

    val notifArt: Uri
        get() = if (artUrl != null) Uri.parse(artUrl) else artUri
}

fun queryAudio(context: Context): List<Song> {
    val list = ArrayList<Song>()
    val collection = if (Build.VERSION.SDK_INT >= 29) {
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.ALBUM_ID
    )
    val selection =
        "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 30000"
    context.contentResolver.query(
        collection, projection, selection, null,
        "${MediaStore.Audio.Media.TITLE} ASC"
    )?.use { c ->
        val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        while (c.moveToNext()) {
            val id = c.getLong(idCol)
            var artist = c.getString(artistCol) ?: "Unknown artist"
            if (artist == "<unknown>") artist = "Unknown artist"
            list.add(
                Song(
                    id = id,
                    title = c.getString(titleCol) ?: "Unknown",
                    artist = artist,
                    uri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                    ),
                    durationMs = c.getLong(durCol),
                    albumId = c.getLong(albumCol)
                )
            )
        }
    }
    return list
}

private fun parseLongs(s: String?): List<Long> =
    s.orEmpty().split(",").mapNotNull { it.toLongOrNull() }

private fun parseCounts(s: String?): Map<Long, Int> {
    val out = HashMap<Long, Int>()
    for (part in s.orEmpty().split(",")) {
        val kv = part.split(":")
        if (kv.size == 2) {
            val k = kv[0].toLongOrNull()
            val v = kv[1].toIntOrNull()
            if (k != null && v != null) out[k] = v
        }
    }
    return out
}

private fun parsePlaylists(s: String?): Map<String, List<Long>> {
    val out = LinkedHashMap<String, List<Long>>()
    for (line in s.orEmpty().split("\n")) {
        val p = line.split("\t")
        if (p.size >= 2 && p[0].isNotEmpty()) out[p[0]] = parseLongs(p[1])
    }
    return out
}

data class PlayEvent(val ts: Long, val songId: Long, val artist: String, val title: String)

private fun parseDaySecs(s: String?): Map<String, Long> {
    val out = HashMap<String, Long>()
    for (part in s.orEmpty().split(",")) {
        val kv = part.split(":")
        if (kv.size == 2) {
            val v = kv[1].toLongOrNull()
            if (v != null) out[kv[0]] = v
        }
    }
    return out
}

private fun cleanField(s: String): String = s.replace("|", "/").replace("\n", " ")

class Store(context: Context) {
    private val sp = context.getSharedPreferences("melody", Context.MODE_PRIVATE)
    private val logFile = File(context.filesDir, "plays.log")
    private val onlineFile = File(context.filesDir, "online.tsv")

    private fun loadOnline(): Map<Long, Song> {
        val out = LinkedHashMap<Long, Song>()
        try {
            if (onlineFile.exists()) {
                for (line in onlineFile.readLines()) {
                    val p = line.split("\t")
                    if (p.size >= 7) {
                        val id = p[0].toLongOrNull() ?: continue
                        out[id] = Song(
                            id = id,
                            title = p[1],
                            artist = p[2],
                            uri = Uri.parse(p[4]),
                            durationMs = p[6].toLongOrNull() ?: 0L,
                            albumId = 0L,
                            artUrl = p[3].ifEmpty { null },
                            streamUrl = p[4],
                            downloadUrl = p[5].ifEmpty { null }
                        )
                    }
                }
            }
        } catch (e: Exception) {
        }
        return out
    }

    var onlineSongs by mutableStateOf(loadOnline())
        private set

    private fun rememberOnline(s: Song) {
        val updated = LinkedHashMap(onlineSongs)
        updated.remove(s.id)
        updated[s.id] = s
        while (updated.size > 300) updated.remove(updated.keys.first())
        onlineSongs = updated
        try {
            onlineFile.writeText(
                updated.values.joinToString("\n") { x ->
                    listOf(
                        x.id.toString(),
                        x.title.replace("\t", " ").replace("\n", " "),
                        x.artist.replace("\t", " ").replace("\n", " "),
                        x.artUrl.orEmpty(),
                        x.streamUrl.orEmpty(),
                        x.downloadUrl.orEmpty(),
                        x.durationMs.toString()
                    ).joinToString("\t")
                }
            )
        } catch (e: Exception) {
        }
    }

    val joinedAt: Long = run {
        val existing = sp.getLong("joined", 0L)
        if (existing != 0L) {
            existing
        } else {
            val now = System.currentTimeMillis()
            sp.edit().putLong("joined", now).apply()
            now
        }
    }

    var daySeconds by mutableStateOf(parseDaySecs(sp.getString("days", "")))
        private set

    var liked by mutableStateOf(parseLongs(sp.getString("liked", "")).toSet())
        private set
    var recent by mutableStateOf(parseLongs(sp.getString("recent", "")))
        private set
    var counts by mutableStateOf(parseCounts(sp.getString("counts", "")))
        private set
    var seconds by mutableLongStateOf(sp.getLong("secs", 0L))
        private set

    fun toggleLike(id: Long) {
        liked = if (id in liked) liked - id else liked + id
        sp.edit().putString("liked", liked.joinToString(",")).apply()
    }

    fun recordPlay(song: Song) {
        val id = song.id
        if (id < 0) rememberOnline(song)
        try {
            logFile.appendText(
                "${System.currentTimeMillis()}|$id|${cleanField(song.artist)}|${cleanField(song.title)}\n"
            )
        } catch (e: Exception) {
        }
        recent = (listOf(id) + recent.filter { it != id }).take(15)
        counts = counts + (id to ((counts[id] ?: 0) + 1))
        sp.edit()
            .putString("recent", recent.joinToString(","))
            .putString("counts", counts.entries.joinToString(",") { "${it.key}:${it.value}" })
            .apply()
    }

    fun addSeconds(s: Long) {
        if (s <= 0) return
        seconds += s
        val key = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        daySeconds = daySeconds + (key to ((daySeconds[key] ?: 0L) + s))
        sp.edit()
            .putLong("secs", seconds)
            .putString("days", daySeconds.entries.joinToString(",") { "${it.key}:${it.value}" })
            .apply()
    }

    var playlists by mutableStateOf(parsePlaylists(sp.getString("pls", "")))
        private set

    private fun savePlaylists(m: Map<String, List<Long>>) {
        playlists = m
        sp.edit()
            .putString("pls", m.entries.joinToString("\n") { it.key + "\t" + it.value.joinToString(",") })
            .apply()
    }

    fun createPlaylist(name: String): String? {
        val n = name.trim().replace("\t", " ").replace("\n", " ")
        if (n.isEmpty()) return null
        if (!playlists.containsKey(n)) savePlaylists(playlists + (n to emptyList<Long>()))
        return n
    }

    fun deletePlaylist(name: String) = savePlaylists(playlists - name)

    fun addToPlaylist(name: String, id: Long) {
        val cur = playlists[name] ?: return
        if (id !in cur) savePlaylists(playlists + (name to (cur + id)))
    }

    fun removeFromPlaylist(name: String, id: Long) {
        val cur = playlists[name] ?: return
        savePlaylists(playlists + (name to cur.filter { it != id }))
    }

    fun playLog(): List<PlayEvent> {
        val out = ArrayList<PlayEvent>()
        try {
            if (!logFile.exists()) return out
            for (line in logFile.readLines()) {
                val p = line.split("|")
                if (p.size >= 4) {
                    val ts = p[0].toLongOrNull()
                    val id = p[1].toLongOrNull()
                    if (ts != null && id != null) out.add(PlayEvent(ts, id, p[2], p[3]))
                }
            }
        } catch (e: Exception) {
        }
        return out
    }
}

object ArtCache {
    private val cache = LruCache<String, Bitmap>(60)

    fun get(song: Song, px: Int): Bitmap? = cache.get("${song.id}_$px")

    suspend fun load(context: Context, song: Song, px: Int): Bitmap? {
        val key = "${song.id}_$px"
        cache.get(key)?.let { return it }
        val bmp = withContext(Dispatchers.IO) { decode(context, song, px) }
        if (bmp != null) cache.put(key, bmp)
        return bmp
    }

    private fun decode(context: Context, song: Song, px: Int): Bitmap? {
        val raw: Bitmap = (try {
            if (song.artUrl != null) {
                val conn = URL(song.artUrl).openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            } else if (Build.VERSION.SDK_INT >= 29) {
                context.contentResolver.loadThumbnail(song.uri, Size(px, px), null)
            } else {
                context.contentResolver.openInputStream(song.artUri)?.use {
                    BitmapFactory.decodeStream(it)
                }
            }
        } catch (e: Exception) {
            null
        }) ?: return null
        return if (raw.config == Bitmap.Config.HARDWARE) {
            raw.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            raw
        }
    }
}

fun dominantColor(b: Bitmap): Color {
    val n = 12
    val small = Bitmap.createScaledBitmap(b, n, n, true)
    val hsv = FloatArray(3)
    var r = 0f
    var g = 0f
    var bl = 0f
    var wsum = 0f
    for (x in 0 until n) {
        for (y in 0 until n) {
            val p = small.getPixel(x, y)
            android.graphics.Color.colorToHSV(p, hsv)
            val w = 0.2f + hsv[1] * hsv[2]
            r += android.graphics.Color.red(p) * w
            g += android.graphics.Color.green(p) * w
            bl += android.graphics.Color.blue(p) * w
            wsum += w
        }
    }
    val avg = android.graphics.Color.rgb(
        (r / wsum).toInt(), (g / wsum).toInt(), (bl / wsum).toInt()
    )
    android.graphics.Color.colorToHSV(avg, hsv)
    hsv[1] = (hsv[1] * 1.15f).coerceAtMost(1f)
    hsv[2] = hsv[2].coerceIn(0.35f, 0.6f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

class PlayerHolder(private val context: Context, private val store: Store) {
    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var playStart = 0L
    private val known = HashMap<Long, Song>()

    var songs by mutableStateOf<List<Song>>(emptyList())
        private set
    var current by mutableStateOf<Song?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    // Every song in the player's queue, and where the current one is.
    var queue by mutableStateOf<List<Song>>(emptyList())
        private set
    var queueIndex by mutableIntStateOf(0)
        private set

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            onPlayingChanged(isPlaying)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateCurrent(mediaItem, true)
            refreshQueue()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            refreshQueue()
        }
    }

    private fun onPlayingChanged(playing: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (playing) {
            if (playStart == 0L) playStart = now
        } else if (playStart != 0L) {
            store.addSeconds((now - playStart) / 1000)
            playStart = 0L
        }
        isPlaying = playing
    }

    private fun updateCurrent(item: MediaItem?, count: Boolean) {
        val id = item?.mediaId?.toLongOrNull()
        val s = if (id == null) null else (
            known[id] ?: songs.firstOrNull { it.id == id } ?: store.onlineSongs[id]
        )
        current = s
        if (s != null && count) store.recordPlay(s)
        positionMs = 0L
        durationMs = s?.durationMs ?: 0L
    }

    private fun sync() {
        val c = controller ?: return
        onPlayingChanged(c.isPlaying)
        updateCurrent(c.currentMediaItem, false)
        refreshQueue()
    }

    private fun refreshQueue() {
        val c = controller ?: return
        val out = ArrayList<Song>()
        for (i in 0 until c.mediaItemCount) {
            val item = c.getMediaItemAt(i)
            val id = item.mediaId.toLongOrNull()
            val s = if (id == null) null else (
                known[id] ?: songs.firstOrNull { it.id == id } ?: store.onlineSongs[id]
            )
            out.add(
                s ?: Song(
                    id ?: -1L,
                    item.mediaMetadata.title?.toString() ?: "Unknown",
                    item.mediaMetadata.artist?.toString() ?: "",
                    item.localConfiguration?.uri ?: Uri.EMPTY,
                    0L, 0L
                )
            )
        }
        queue = out
        queueIndex = c.currentMediaItemIndex.coerceAtLeast(0)
    }

    private fun mediaItemOf(s: Song): MediaItem =
        MediaItem.Builder()
            .setMediaId(s.id.toString())
            .setUri(s.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(s.title)
                    .setArtist(s.artist)
                    .setArtworkUri(s.notifArt)
                    .build()
            )
            .build()

    fun connect() {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val f = MediaController.Builder(context, token).buildAsync()
        future = f
        f.addListener({
            try {
                val c = f.get()
                controller = c
                c.addListener(listener)
                sync()
            } catch (e: Exception) {
            }
        }, ContextCompat.getMainExecutor(context))
    }

    suspend fun loadSongs() {
        val list = withContext(Dispatchers.IO) { queryAudio(context) }
        songs = list
        sync()
    }

    fun playFrom(list: List<Song>, index: Int) {
        val c = controller ?: return
        if (index !in list.indices) return
        for (x in list) known[x.id] = x
        val items = list.map { mediaItemOf(it) }
        c.setMediaItems(items, index, 0L)
        c.prepare()
        c.play()
    }

    // Puts a song right after the current one.
    fun playNext(song: Song) {
        val c = controller ?: return
        known[song.id] = song
        if (c.mediaItemCount == 0) {
            playFrom(listOf(song), 0)
            return
        }
        c.addMediaItem(c.currentMediaItemIndex + 1, mediaItemOf(song))
    }

    // Puts a song at the end of the queue.
    fun addToQueue(song: Song) {
        val c = controller ?: return
        known[song.id] = song
        if (c.mediaItemCount == 0) {
            playFrom(listOf(song), 0)
            return
        }
        c.addMediaItem(mediaItemOf(song))
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount && index != c.currentMediaItemIndex) {
            c.removeMediaItem(index)
        }
    }

    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        val last = c.mediaItemCount - 1
        if (from in 0..last && to in 0..last && from != to) c.moveMediaItem(from, to)
    }

    fun playQueueIndex(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        c.seekTo(index, 0L)
        c.play()
    }

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() {
        controller?.seekToNext()
    }

    fun prev() {
        controller?.seekToPrevious()
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        positionMs = ms
    }

    fun tick() {
        val c = controller ?: return
        positionMs = c.currentPosition.coerceAtLeast(0L)
        val d = c.duration
        durationMs = if (d > 0) d else (current?.durationMs ?: 0L)
    }

    fun release() {
        if (playStart != 0L) {
            store.addSeconds((SystemClock.elapsedRealtime() - playStart) / 1000)
            playStart = 0L
        }
        controller?.removeListener(listener)
        future?.let { MediaController.releaseFuture(it) }
        controller = null
        future = null
    }
}
