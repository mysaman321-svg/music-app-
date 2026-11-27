package com.mymusic.app

object Sources {
    suspend fun row(order: String, tags: String?, fuzzy: Boolean): List<Song> =
        GithubApi.search(tags ?: order)

    suspend fun search(q: String): List<Song> = GithubApi.search(q)
}
