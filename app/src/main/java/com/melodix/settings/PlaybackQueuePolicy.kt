package com.melodix.settings

/**
 * Sanitizes persisted playback queues before they reach Media3.
 * Invalid entries are discarded and the selected item is kept when possible.
 */
internal object PlaybackQueuePolicy {
    /** Builds a restorable snapshot while retaining the selected item's original queue position. */
    fun snapshot(
        candidates: List<SavedQueueItem?>,
        currentIndex: Int,
        positionMs: Long
    ): SavedPlaybackQueue {
        val validItems = candidates.mapIndexedNotNull { index, item -> item?.let { index to it } }
        val exactSelection = validItems.indexOfFirst { it.first == currentIndex }
        val selectedIndex = exactSelection.takeIf { it >= 0 }
            ?: validItems.indexOfFirst { it.first > currentIndex }.takeIf { it >= 0 }
            ?: validItems.lastIndex
        return SavedPlaybackQueue(
            items = validItems.map { it.second },
            currentIndex = selectedIndex.coerceAtLeast(0),
            // A fallback track must start at zero; the old position belongs to the missing track.
            positionMs = if (exactSelection >= 0) positionMs.coerceAtLeast(0) else 0L
        )
    }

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
        val exactSelection = validItems.indexOfFirst { it.first == originalIndex }
        val selectedIndex = exactSelection.takeIf { it >= 0 }
            ?: validItems.indexOfFirst { it.first > originalIndex }.takeIf { it >= 0 }
            ?: validItems.lastIndex
        return SavedPlaybackQueue(
            items = validItems.map { it.second },
            currentIndex = selectedIndex.coerceAtLeast(0),
            // Do not apply a stale seek position to a different fallback track.
            positionMs = if (exactSelection >= 0) queue.positionMs.coerceAtLeast(0) else 0L
        )
    }
}
