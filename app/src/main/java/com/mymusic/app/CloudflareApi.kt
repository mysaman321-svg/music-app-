package com.mymusic.app

import android.net.Uri
import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

// Your Cloudflare Worker address, no slash at the end.
private const val CLOUDFLARE_API_BASE = "https://jiosaavn-api.amandubeycomm44.workers.dev"

object CloudflareApi {
    private const val TTL_MS = 10 * 60 * 1000L
    private val cache = ConcurrentHashMap<String, Pair<Long, List<Song>>>()

    // Search songs. page starts at 0, limit is how many results you want.
    suspend fun search(query: String, page: Int = 0, limit: Int = 40): List<Song> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        return get("$CLOUDFLARE_API_BASE/api/search/songs?query=$q&page=$page&limit=$limit")
    }

    // Same hashing as GithubApi, so the same song from both servers
    // gets the same id and can be de-duplicated.
    private fun songId(s: String): Long {
        var h = 1125899906842597L
        for (c in s) h = 31 * h + c.code
        return -((h ushr 2) or (1L shl 60))
    }

    private fun clean(s: String): String =
        Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY).toString().trim()

    // This API gives lists like [{quality, url}, ...]. Take the best (last) one.
    private fun bestUrl(arr: JSONArray?): String {
        if (arr == null) return ""
        for (i in arr.length() - 1 downTo 0) {
            val u = arr.optJSONObject(i)?.optString("url").orEmpty()
            if (u.isNotEmpty()) return u
        }
        return ""
    }

    private suspend fun get(url: String): List<Song> = withContext(Dispatchers.IO) {
        val hit = cache[url]
        if (hit != null && System.currentTimeMillis() - hit.first < TTL_MS) {
            return@withContext hit.second
        }
        var conn: HttpURLConnection? = null
        try {
            conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 30000
            conn.readTimeout = 30000
            if (conn.responseCode != 200) return@withContext hit?.second ?: emptyList()
            val text = conn.inputStream.bufferedReader().use { it.readText() }.trim()

            // Expected shape: { "success": true, "data": { "results": [ ... ] } }
            val root = JSONObject(text)
            val data = root.optJSONObject("data")
            val arr: JSONArray = data?.optJSONArray("results")
                ?: root.optJSONArray("data")
                ?: JSONArray()

            val seen = HashSet<String>()
            val out = ArrayList<Song>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sid = o.optString("id")
                val mp3 = bestUrl(o.optJSONArray("downloadUrl"))
                if (sid.isEmpty() || mp3.isEmpty() || !seen.add(sid)) continue

                val img = bestUrl(o.optJSONArray("image"))
                val primary = o.optJSONObject("artists")?.optJSONArray("primary")
                val names = ArrayList<String>()
                if (primary != null) {
                    for (j in 0 until primary.length()) {
                        val n = primary.optJSONObject(j)?.optString("name").orEmpty()
                        if (n.isNotEmpty()) names.add(n)
                    }
                }
                val artist = names.joinToString(", ").ifEmpty { "Unknown artist" }
                val title = clean(o.optString("name"))

                out.add(
                    Song(
                        id = songId(sid),
                        title = title.ifEmpty { "Unknown" },
                        artist = clean(artist),
                        uri = Uri.parse(mp3),
                        durationMs = (o.optLong("duration", 0L)) * 1000L,
                        albumId = 0L,
                        artUrl = img.ifEmpty { null },
                        streamUrl = mp3,
                        downloadUrl = null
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
