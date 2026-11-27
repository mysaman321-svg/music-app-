package com.mymusic.app

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
    private val cache = ConcurrentHashMap<String, Pair<Long, List<Song>>>()

    // Call this once when the app opens. It wakes the sleeping server
    // in the background and ignores any result.
    fun wake() {
        Thread {
            var conn: HttpURLConnection? = null
            try {
                conn = URL("$GITHUB_API_BASE/").openConnection() as HttpURLConnection
                conn.connectTimeout = 90000
                conn.readTimeout = 90000
                conn.responseCode
            } catch (e: Exception) {
            } finally {
                conn?.disconnect()
            }
        }.start()
    }

    // Search by song name, or paste a song / album / playlist link as the query.
    suspend fun search(query: String): List<Song> {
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
            val sid = o.optString("songid")
            val mp3 = o.optString("url")
            if (sid.isEmpty() || mp3.isEmpty() || !seen.add(sid)) continue
            val img = o.optString("image_url")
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
        var attempt = 0
        while (attempt < 3) {
            attempt++
            var conn: HttpURLConnection? = null
            try {
                conn = URL(url).openConnection() as HttpURLConnection
                // Free Render servers sleep when unused, so the first call can be slow.
                conn.connectTimeout = 40000
                conn.readTimeout = 70000
                if (conn.responseCode == 200) {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                    val out = parse(text)
                    if (out.isNotEmpty()) {
                        cache[url] = System.currentTimeMillis() to out
                        return@withContext out
                    }
                }
            } catch (e: Exception) {
            } finally {
                conn?.disconnect()
            }
            if (attempt < 3) delay(4000)
        }
        hit?.second ?: emptyList()
    }
}
