package com.melodix.access

/**
 * Pure policy for the local guest listening quota.
 * Existing tracks remain playable after the distinct-track limit is reached.
 * canStart is a read-only preflight; recordStart commits a successful track start.
 */
internal object GuestTrackLimitPolicy {
    private fun normalizePlayed(played: Set<String>): Set<String> =
        played.mapNotNull { it.trim().takeIf(String::isNotEmpty) }.toSet()

    fun canStart(trackId: String, played: Set<String>, limit: Int): Boolean {
        val normalizedId = trackId.trim()
        if (normalizedId.isEmpty()) return false
        val normalizedPlayed = normalizePlayed(played)
        return normalizedId in normalizedPlayed || normalizedPlayed.size < limit
    }

    /** Returns a cleaned updated set, or null when the ID is blank or a new track exceeds the limit. */
    fun recordStart(trackId: String, played: Set<String>, limit: Int): Set<String>? {
        val normalizedId = trackId.trim()
        if (normalizedId.isEmpty()) return null
        val normalizedPlayed = normalizePlayed(played)
        if (normalizedId in normalizedPlayed) return normalizedPlayed
        if (normalizedPlayed.size >= limit) return null
        return normalizedPlayed + normalizedId
    }

    fun countDistinct(played: Set<String>): Int = normalizePlayed(played).size
}
