package com.melodix.data.local

/** Token-based, case-insensitive search across the metadata users can browse. */
internal object LibrarySearchPolicy {
    fun matches(query: String, title: String, artist: String?, album: String?, genre: String?): Boolean {
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter(String::isNotBlank)
        if (tokens.isEmpty()) return true
        val haystack = listOfNotNull(title, artist, album, genre)
            .joinToString(" ").lowercase()
        return tokens.all { it in haystack }
    }
}
