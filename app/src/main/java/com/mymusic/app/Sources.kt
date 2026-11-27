package com.mymusic.app

object Sources {
    // fuzzy = true: genre or mood row, keep everything the API returns.
    // fuzzy = false: artist row, keep only songs whose title or artist matches.
    suspend fun row(order: String, tags: String?, fuzzy: Boolean): List<Song> {
        val q = tags ?: order
        val all = GithubApi.search(q)
        if (fuzzy) return all
        val words = q.lowercase().split(" ").filter { it.length > 2 }
        return all.filter { s ->
            val text = (s.artist + " " + s.title).lowercase()
            words.all { w -> text.contains(w) }
        }
    }

    suspend fun search(q: String): List<Song> = GithubApi.search(q)
}
