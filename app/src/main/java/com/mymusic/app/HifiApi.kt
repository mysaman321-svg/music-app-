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

object HifiApi {

    // ===== TUMHARA RENDER URL =====
    private const val HIFI_BASE = "https://hifi-api-1-n0ln.onrender.com"

    private const val TTL_MS = 10 * 60 * 1000L
    private val cache = ConcurrentHashMap<String, Pair<Long, List<Song>>>()

    @Volatile private var lastWakeTime = 0L

    // ========== WAKE UP (Render free ke liye) ==========
    fun wake() {
        // 2 minute ke andar pehle se wake kiya ho to skip
        if (System.currentTimeMillis() - lastWakeTime < 120_000) return

        Thread {
            lastWakeTime = System.currentTimeMillis()

            // Aggressive wake - 3 baar try
            repeat(3) { attempt ->
                var conn: HttpURLConnection? = null
                try {
                    conn = URL("$HIFI_BASE/").openConnection() as HttpURLConnection
                    conn.connectTimeout = 25000
                    conn.readTimeout = 30000
                    conn.requestMethod = "GET"
                    val code = conn.responseCode
                    if (code in 200..399) return@Thread
                } catch (_: Exception) {
                } finally {
                    conn?.disconnect()
                }
                if (attempt < 2) Thread.sleep(2000)
            }
        }.start()
    }

    private suspend fun ensureAwake() = withContext(Dispatchers.IO) {
        if (System.currentTimeMillis() - lastWakeTime < 90_000) return@withContext

        var attempt = 0
        while (attempt < 4) {
            attempt++
            var conn: HttpURLConnection? = null
            try {
                conn = URL("$HIFI_BASE/").openConnection() as HttpURLConnection
                conn.connectTimeout = 20000
                conn.readTimeout = 25000
                if (conn.responseCode in 200..399) {
                    lastWakeTime = System.currentTimeMillis()
                    return@withContext
                }
            } catch (_: Exception) {
            } finally {
                conn?.disconnect()
            }
            delay(2500)
        }
    }

    // ========== SEARCH ==========
    suspend fun search(query: String): List<Song> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        ensureAwake()
        return getSearch("$HIFI_BASE/search/?s=$q")
    }

    // ========== STREAM URL ==========
    suspend fun getStreamUrl(tidalId: Long, quality: String = "LOSSLESS"): String? =
        withContext(Dispatchers.IO) {
            ensureAwake()

            val url = "$HIFI_BASE/track/?id=$tidalId&quality=$quality"
            var attempt = 0
            while (attempt < 4) {
                attempt++
                var conn: HttpURLConnection? = null
                try {
                    conn = URL(url).openConnection() as HttpURLConnection
                    conn.connectTimeout = 25000
                    conn.readTimeout = 40000
                    if (conn.responseCode == 200) {
                        val text = conn.inputStream.bufferedReader().use { it.readText() }
                        val root = JSONObject(text)
                        val data = root.optJSONObject("data") ?: root

                        val manifestB64 = data.optString("manifest")
                        if (manifestB64.isNotEmpty()) {
                            return@withContext extractUrlFromManifest(manifestB64)
                        }

                        val direct = data.optString("url")
                            .ifEmpty { data.optString("streamUrl") }
                        if (direct.isNotEmpty()) return@withContext direct
                    }
                } catch (_: Exception) {
                } finally {
                    conn?.disconnect()
                }
                if (attempt < 4) delay(2500)
            }
            null
        }

    // ========== HELPERS ==========
    private fun songId(tidalId: Long): Long {
        return -((tidalId ushr 2) or (1L shl 60))
    }

    private fun coverUrl(cover: String?): String? {
        if (cover.isNullOrBlank()) return null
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

            out.add(
                Song(
                    id = songId(id),
                    title = title,
                    artist = artist,
                    uri = Uri.EMPTY,
                    durationMs = durationSec * 1000L,
                    albumId = 0L,
                    artUrl = coverUrl(cover),
                    streamUrl = null,
                    downloadUrl = null
                )
            )
        }
        return out
    }

    private fun extractUrlFromManifest(b64: String): String? {
        return try {
            val json = String(Base64.decode(b64, Base64.DEFAULT))
            val obj = JSONObject(json)
            val urls = obj.optJSONArray("urls")
            if (urls != null && urls.length() > 0) {
                urls.getString(0)
            } else {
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
        while (attempt < 4) {
            attempt++
            var conn: HttpURLConnection? = null
            try {
                conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 25000
                conn.readTimeout = 40000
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
            if (attempt < 4) delay(2500)
        }
        hit?.second ?: emptyList()
    }
}
