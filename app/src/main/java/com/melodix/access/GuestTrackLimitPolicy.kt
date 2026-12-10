package com.melodix.access

/**
 * Pure policy for the local guest listening quota.
 * Existing tracks remain playable after the distinct-track limit is reached.
 * canStart is a read-only preflight; recordStart commits a successful track start.
 */
internal object GuestTrackLimitPolicy {
    fun canStart(trackId: String, played: Set<String>, limit: Int): Boolean {
        val normalizedId = trackId.trim()
        return normalizedId.isNotEmpty() &&
            (normalizedId in played || played.size < limit)
    }

    /** Returns the updated set, or null when the ID is blank or a new track exceeds the limit. */
    fun recordStart(trackId: String, played: Set<String>, limit: Int): Set<String>? {
        val normalizedId = trackId.trim()
        if (normalizedId.isEmpty()) return null
        if (normalizedId in played) return played
        if (played.size >= limit) return null
        return played + normalizedId
    }
}
