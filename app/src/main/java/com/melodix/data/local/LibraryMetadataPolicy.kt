package com.melodix.data.local

/** Shared definition of complete tags and metadata-filter behavior. */
internal object LibraryMetadataPolicy {
    fun hasCompleteTags(artist: String?, album: String?, genre: String?): Boolean =
        !artist.isNullOrBlank() && !album.isNullOrBlank() && !genre.isNullOrBlank()

    fun matches(filter: String, artist: String?, album: String?, genre: String?): Boolean {
        val complete = hasCompleteTags(artist, album, genre)
        return when (filter) {
            "Complete tags" -> complete
            "Missing tags" -> !complete
            else -> true
        }
    }
}
