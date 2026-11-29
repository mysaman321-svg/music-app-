package com.mymusic.app

import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

// Change this if the current instance dies.
// Good ones to try: https://wolf.qqdl.site , https://maus.qqdl.site ,
// https://hifi.geeked.wtf , https://api.monochrome.tf
private const val HIFI_BASE = "https://wolf.qqdl.site"

object HifiApi {
    private const val TTL_MS = 10 * 60 * 1000L
    private val cache = ConcurrentHashMap<String, Pair<Long, List<Song>>>()

    // Optional: wake the instance (most of these are already warm)
    fun wake() {
        Thread {
            var conn: HttpURLConnection? = null
            try {
                conn = URL("$HIFI_BASE/").openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                conn.responseCode
            } catch (_: Exception) {
            } finally {
                conn?.disconnect()
            }
        }.start()
    }

    suspend fun search(query: String): List<Song> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        return getSearch("$HIFI_BASE/search/?s=$q")
    }

    // ---------- internal helpers ----------

    private fun songId(tidalId: Long): Long {
        // Negative = online song (same convention as GithubApi)
        return -((tidalId ushr 2) or (1L shl 60))
    }

    private fun coverUrl(cover: String?): String? {
        if (cover.isNullOrBlank()) return null
        // Tidal cover UUIDs look like "a1b2c3d4-e5f6-..." → path with slashes
        val path = cover.replace("-", "/")
        return "https://resources.tidal.com/images/$path/640x640.jpg"
    }

    private fun parseSearch(text: String): List<Song> {
        val root = JSONObject(text)
        val data = root.optJSONObject("data") ?: root
        val items = data.optJSONArray("items")
            ?: data.optJSONArray("tracks")
            ?: JSONArray()

        val out = ArrayList<Song>()
        val seen = HashSet<Long>()

        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val id = o.optLong("id", 0L)
            if (id == 0L || !seen.add(id)) continue

            val title = o.optString("title").ifEmpty { "Unknown" }
            val artistObj = o.optJSONObject("artist")
            val artist = artistObj?.optString("name")
                ?: o.optJSONArray("artists")?.optJSONObject(0)?.optString("name")
                ?: "Unknown artist"

            val durationSec = o.optLong("duration", 0L)
            val album = o.optJSONObject("album")
            val cover = album?.optString("cover") ?: o.optString("cover")

            // We put a placeholder streamUrl for now.
            // Real URL is fetched lazily when the user plays the track
            // (see getStreamUrl below). For simplicity many people just
            // pre-fetch it here – choose what you prefer.
            out.add(
                Song(
                    id = songId(id),
                    title = title,
                    artist = artist,
                    uri = Uri.EMPTY,               // will be filled later
                    durationMs = durationSec * 1000L,
                    albumId = 0L,
                    artUrl = coverUrl(cover),
                    streamUrl = null,              // filled on demand
                    downloadUrl = null
                )
            )
        }
        return out
    }

    /** Call this when the user actually wants to play a song. */
    suspend fun getStreamUrl(tidalId: Long, quality: String = "LOSSLESS"): String? =
        withContext(Dispatchers.IO) {
            // quality options: "HI_RES_LOSSLESS", "LOSSLESS", "HIGH", "LOW"
            val url = "$HIFI_BASE/track/?id=$tidalId&quality=$quality"
            var attempt = 0
            while (attempt < 3) {
                attempt++
                var conn: HttpURLConnection? = null
                try {
                    conn = URL(url).openConnection() as HttpURLConnection
                    conn.connectTimeout = 20000
                    conn.readTimeout = 25000
                    if (conn.responseCode == 200) {
                        val text = conn.inputStream.bufferedReader().use { it.readText() }
                        val root = JSONObject(text)
                        val data = root.optJSONObject("data") ?: root
                        val manifestB64 = data.optString("manifest")
                        if (manifestB64.isNotEmpty()) {
                            return@withContext extractUrlFromManifest(manifestB64)
                        }
                        // some instances return a direct url field
                        val direct = data.optString("url").ifEmpty { data.optString("streamUrl") }
                        if (direct.isNotEmpty()) return@withContext direct
                    }
                } catch (_: Exception) {
                } finally {
                    conn?.disconnect()
                }
                if (attempt < 3) delay(1500)
            }
            null
        }

    private fun extractUrlFromManifest(b64: String): String? {
        return try {
            val json = String(Base64.decode(b64, Base64.DEFAULT))
            val obj = JSONObject(json)
            val urls = obj.optJSONArray("urls")
            if (urls != null && urls.length() > 0) {
                urls.getString(0)
            } else {
                // DASH / other formats sometimes put it elsewhere
                obj.optString("url").takeIf { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun getSearch(url: String): List<Song> = withContext(Dispatchers.IO) {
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
                conn.connectTimeout = 20000
                conn.readTimeout = 30000
                if (conn.responseCode == 200) {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                    val out = parseSearch(text)
                    if (out.isNotEmpty()) {
                        cache[url] = System.currentTimeMillis() to out
                        return@withContext out
                    }
                }
            } catch (_: Exception) {
            } finally {
                conn?.disconnect()
            }
            if (attempt < 3) delay(2500)
        }
        hit?.second ?: emptyList()
    }
}
