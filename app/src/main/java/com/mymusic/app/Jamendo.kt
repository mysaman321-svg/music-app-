package com.mymusic.app

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

const val JAMENDO_CLIENT_ID = "1226d234"

object Jamendo {
    private const val TTL_MS = 10 * 60 * 1000L
    private val cache = ConcurrentHashMap<String, Pair<Long, List<Song>>>()

    suspend fun tracks(
        order: String = "popularity_week",
        tags: String? = null,
        search: String? = null,
        limit: Int = 20,
        offset: Int = 0,
        fuzzy: Boolean = false
    ): List<Song> {
        val extra = StringBuilder("&order=").append(order)
        if (!tags.isNullOrBlank()) {
            val joined = tags.split(",", "+")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString("+") { URLEncoder.encode(it, "UTF-8") }
            extra.append(if (fuzzy) "&fuzzytags=" else "&tags=").append(joined)
        }
        if (!search.isNullOrBlank()) {
            extra.append("&namesearch=").append(URLEncoder.encode(search, "UTF-8"))
        }
        return request(extra.toString(), limit, offset)
    }

    suspend fun search(query: String, limit: Int = 30): List<Song> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val all = request("&order=popularity_total&search=$q", limit, 0)
        if (all.isNotEmpty()) return all
        return request("&order=popularity_total&namesearch=$q", limit, 0)
    }

    private suspend fun request(extra: String, limit: Int, offset: Int): List<Song> =
        withContext(Dispatchers.IO) {
            val url = "https://api.jamendo.com/v3.0/tracks/?client_id=$JAMENDO_CLIENT_ID" +
                "&format=json&imagesize=400&audioformat=mp32" +
                "&limit=${limit.coerceIn(1, 200)}&offset=$offset$extra"

            val hit = cache[url]
            if (hit != null && System.currentTimeMillis() - hit.first < TTL_MS) {
                return@withContext hit.second
            }

            var conn: HttpURLConnection? = null
            try {
                conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                if (conn.responseCode != 200) return@withContext hit?.second ?: emptyList()
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONObject(text).getJSONArray("results")
                val seen = HashSet<Long>()
                val out = ArrayList<Song>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.optLong("id")
                    val audio = o.optString("audio")
                    if (id == 0L || audio.isEmpty() || !seen.add(id)) continue
                    if (o.optLong("duration") < 45) continue
                    val dl = if (o.optBoolean("audiodownload_allowed", false)) o.optString("audiodownload") else ""
                    val img = o.optString("image").ifEmpty { o.optString("album_image") }
                    out.add(
                        Song(
                            id = -id,
                            title = o.optString("name"),
                            artist = o.optString("artist_name"),
                            uri = Uri.parse(audio),
                            durationMs = o.optLong("duration") * 1000L,
                            albumId = 0L,
                            artUrl = img.ifEmpty { null },
                            streamUrl = audio,
                            downloadUrl = dl.ifEmpty { null }
                        )
                    )
                }
                if (out.isNotEmpty()) cache[url] = System.currentTimeMillis() to out
                out
            } catch (e: Exception) {
                hit?.second ?: emptyList()
            } finally {
                conn?.disconnect()
            }
        }
}
