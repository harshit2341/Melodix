package com.melodix.settings

/**
 * Sanitizes persisted playback queues before they reach Media3.
 * Invalid entries are discarded and the selected item is kept when possible.
 */
internal object PlaybackQueuePolicy {
    fun normalize(queue: SavedPlaybackQueue): SavedPlaybackQueue {
        val originalIndex = queue.currentIndex.coerceIn(0, queue.items.lastIndex.coerceAtLeast(0))
        val validItems = queue.items.mapIndexedNotNull { index, item ->
            val uri = item.uri.trim()
            val title = item.title.trim()
            if (uri.isBlank() || title.isBlank()) {
                null
            } else {
                index to SavedQueueItem(
                    uri = uri,
                    title = title,
                    artist = item.artist.trim().ifBlank { "Unknown artist" },
                    album = item.album?.trim()?.takeIf { it.isNotBlank() }
                )
            }
        }
        val selectedIndex = validItems.indexOfFirst { it.first == originalIndex }
            .takeIf { it >= 0 }
            ?: validItems.indexOfFirst { it.first > originalIndex }.takeIf { it >= 0 }
            ?: (validItems.lastIndex)
        return SavedPlaybackQueue(
            items = validItems.map { it.second },
            currentIndex = selectedIndex.coerceAtLeast(0),
            positionMs = queue.positionMs.coerceAtLeast(0)
        )
    }
}
