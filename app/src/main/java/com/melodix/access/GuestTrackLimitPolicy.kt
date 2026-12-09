package com.melodix.access

/**
 * Pure policy for the local guest listening quota.
 * Existing tracks remain playable after the distinct-track limit is reached.
 */
internal object GuestTrackLimitPolicy {
    fun canStart(trackId: String, played: Set<String>, limit: Int): Boolean =
        trackId in played || played.size < limit

    /** Returns the updated set, or null when a new track exceeds the limit. */
    fun recordStart(trackId: String, played: Set<String>, limit: Int): Set<String>? {
        if (trackId in played) return played
        if (played.size >= limit) return null
        return played + trackId
    }
}
