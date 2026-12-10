package com.melodix.data.local

/**
 * Pure ordering rules for playlist tracks. The database persists the returned
 * order as contiguous zero-based positions.
 */
object PlaylistOrderPolicy {
    fun reorder(trackIds: List<String>, from: Int, to: Int): List<String> {
        if (from !in trackIds.indices || to !in trackIds.indices || from == to) {
            return trackIds
        }
        return trackIds.toMutableList().apply {
            val moved = removeAt(from)
            add(to, moved)
        }
    }

    /** Removes a track without disturbing the relative order of remaining tracks. */
    fun remove(trackIds: List<String>, trackId: String): List<String> =
        trackIds.filterNot { it == trackId }

    fun positions(trackIds: List<String>): Map<String, Int> =
        trackIds.withIndex().associate { (index, trackId) -> trackId to index }
}
