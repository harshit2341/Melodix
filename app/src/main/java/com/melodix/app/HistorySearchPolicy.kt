package com.melodix.app

import java.util.Locale

/** Token-based history search across song title and artist, independent of device locale. */
object HistorySearchPolicy {
    private val whitespace = Regex("(?U)\\s+")

    fun matches(query: String, title: String, artist: String?): Boolean {
        val tokens = query.trim().lowercase(Locale.ROOT)
            .split(whitespace)
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return true
        val searchable = "${title} ${artist.orEmpty()}".lowercase(Locale.ROOT)
        return tokens.all(searchable::contains)
    }
}
