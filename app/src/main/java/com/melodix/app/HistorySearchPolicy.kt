package com.melodix.app

/** Token-based history search across song title and artist. */
object HistorySearchPolicy {
    fun matches(query: String, title: String, artist: String?): Boolean {
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return true
        val searchable = "$title ${artist.orEmpty()}".lowercase()
        return tokens.all(searchable::contains)
    }
}
