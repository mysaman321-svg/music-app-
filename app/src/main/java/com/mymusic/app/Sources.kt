package com.mymusic.app

object Sources {
    private val junk = Regex(
        "\\b(cover|karaoke|lo-?fi|slowed|reverb|remix|mashup|instrumental|tribute|ringtone|8d|recreated|jhankar)\\b",
        RegexOption.IGNORE_CASE
    )

    // Khud "remix" search karoge to remix dikhega
    private fun isClean(s: Song, q: String): Boolean =
        junk.findAll(s.title + " " + s.artist)
            .all { q.contains(it.value, ignoreCase = true) }

    // fuzzy = true: genre / mood row. fuzzy = false: artist row.
    suspend fun row(order: String, tags: String?, fuzzy: Boolean): List<Song> {
        val q = tags ?: order
        val all = GithubApi.search(q).filter { isClean(it, q) }
        if (fuzzy) return all
        val words = q.lowercase().split(" ").filter { it.length > 2 }
        return all.filter { s ->
            val singer = s.artist.lowercase()
            words.all { singer.contains(it) }
        }
    }

    suspend fun search(q: String): List<Song> =
        GithubApi.search(q).filter { isClean(it, q) }
}
