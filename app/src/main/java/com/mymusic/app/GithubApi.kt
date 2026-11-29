package com.mymusic.app

import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

// Your Render server address, no slash at the end.
private const val GITHUB_API_BASE = "https://jiosaavnapi-5pgx.onrender.com"

object GithubApi {
    private const val TTL_MS = 10 * 60 * 1000L
    private const val AWAKE_MS = 10 * 60 * 1000L
    private val cache = ConcurrentHashMap<String, Pair<Long, List<Song>>>()

    private val wakeLock = Mutex()
    @Volatile private var lastAwakeAt = 0L

    // Reason for the last failure, so the UI can show it instead of a blank list.
    @Volatile var lastError: String? = null
        private set

    private fun isAwake() = System.currentTimeMillis() - lastAwakeAt < AWAKE_MS

    // Waits until the server really answers. Safe to call many times at once.
    suspend fun ensureAwake(): Boolean = withContext(Dispatchers.IO) {
        if (isAwake()) return@withContext true
        wakeLock.withLock {
            if (isAwake()) return@withLock true
            var tries = 0
            while (tries < 4) {
                tries++
                var conn: HttpURLConnection? = null
                try {
                    conn = URL("$GITHUB_API_BASE/").openConnection() as HttpURLConnection
                    conn.connectTimeout = 30000
                    conn.readTimeout = 60000
                    val code = conn.responseCode
                    // Any reply at all means the server is up.
                    if (code in 100..599) {
                        lastAwakeAt = System.currentTimeMillis()
                        return@withLock true
                    }
                } catch (e: Exception) {
                    lastError = "Server is waking up: ${e.javaClass.simpleName}"
                } finally {
                    conn?.disconnect()
                }
                delay(2000)
            }
            false
        }
    }

    // Call once when the app opens. Starts the wake-up in the background.
    fun wake() {
        CoroutineScope(Dispatchers.IO).launch { ensureAwake() }
    }

    // Search by song name, or paste a song / album / playlist link as the query.
    suspend fun search(query: String): List<Song> {
        ensureAwake()
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        return get("$GITHUB_API_BASE/result/?query=$q")
    }

    // The API gives text ids like "PIzj75J8". Song.id needs a Long,
    // so we make a stable number from the text. Negative means "online song".
    private fun songId(s: String): Long {
        var h = 1125899906842597L
        for (c in s) h = 31 * h + c.code
        return -((h ushr 2) or (1L shl 60))
    }

    private fun parse(text: String): List<Song> {
        val arr: JSONArray = if (text.startsWith("[")) {
            JSONArray(text)
        } else {
            val obj = JSONObject(text)
            obj.optJSONArray("songs")
                ?: obj.optJSONArray("results")
                ?: obj.optJSONArray("data")
                ?: JSONArray().put(obj)
        }
        val seen = HashSet<String>()
        val out = ArrayList<Song>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val sid = o.optString("songid").ifEmpty { o.optString("id") }
            val mp3 = o.optString("media_url").ifEmpty { o.optString("url") }
            if (sid.isEmpty() || mp3.isEmpty() || !seen.add(sid)) continue
            val img = o.optString("image_url").ifEmpty { o.optString("image") }
val mp3 = o.optString("media_url").ifEmpty { o.optString("url") }
...
val img = o.optString("image_url").ifEmpty { o.optString("image") }
            val title = o.optString("title").ifEmpty { o.optString("song") }
            val artist = o.optString("singers").ifEmpty { "Unknown artist" }
            out.add(
                Song(
                    id = songId(sid),
                    title = title.ifEmpty { "Unknown" },
                    artist = artist,
                    uri = Uri.parse(mp3),
                    durationMs = (o.optString("duration").toLongOrNull() ?: 0L) * 1000L,
                    albumId = 0L,
                    artUrl = img.ifEmpty { null },
                    streamUrl = mp3,
                    downloadUrl = null
                )
            )
        }
        return out
    }

    private suspend fun get(url: String): List<Song> = withContext(Dispatchers.IO) {
        val hit = cache[url]
        if (hit != null && System.currentTimeMillis() - hit.first < TTL_MS) {
            return@withContext hit.second
        }
        lastError = null
        var attempt = 0
        while (attempt < 4) {
            attempt++
            var conn: HttpURLConnection? = null
            try {
                conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 30000
                conn.readTimeout = 60000
                val code = conn.responseCode
                if (code == 200) {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                    val out = parse(text)
                    if (out.isNotEmpty()) {
                        cache[url] = System.currentTimeMillis() to out
                        lastAwakeAt = System.currentTimeMillis()
                        return@withContext out
                    }
                    lastError = "Server replied but no songs were found"
                } else {
                    lastError = "Server error $code"
                    lastAwakeAt = 0L
                }
            } catch (e: Exception) {
                lastError = "Connection failed: ${e.javaClass.simpleName}"
                lastAwakeAt = 0L
            } finally {
                conn?.disconnect()
            }
            if (attempt < 4) delay(3000)
        }
        hit?.second ?: emptyList()
    }
}
