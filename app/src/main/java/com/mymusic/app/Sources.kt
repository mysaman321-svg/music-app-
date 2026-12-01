package com.mymusic.app

object Sources {
    // Abhi sirf local songs hain, isliye online rows khaali rahengi.
    suspend fun row(order: String, tags: String?, fuzzy: Boolean): List<Song> = emptyList()

    suspend fun search(q: String): List<Song> = emptyList()
}
