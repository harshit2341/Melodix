package com.melodix.data.local

/** Keeps playback-history counts safe and the recent-history list bounded. */
object RecentlyPlayedPolicy {
    const val MAX_HISTORY_ITEMS = 100

    fun nextPlayCount(previous: Int?): Int = when {
        previous == null -> 1
        previous >= Int.MAX_VALUE -> Int.MAX_VALUE
        previous < 0 -> 1
        else -> previous + 1
    }
}
