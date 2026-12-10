package com.melodix.app

/** Bounds seek requests so unknown/negative durations never produce invalid positions. */
internal object PlaybackSeekPolicy {
    fun target(currentMs: Long, durationMs: Long, deltaMs: Long): Long {
        val safeDuration = durationMs.coerceAtLeast(0L)
        val safeCurrent = currentMs.coerceIn(0L, safeDuration)
        val candidate = if (deltaMs > 0L && safeCurrent > Long.MAX_VALUE - deltaMs) Long.MAX_VALUE
            else if (deltaMs < 0L && safeCurrent < Long.MIN_VALUE - deltaMs) Long.MIN_VALUE
            else safeCurrent + deltaMs
        return candidate.coerceIn(0L, safeDuration)
    }

    fun clamp(positionMs: Long, durationMs: Long): Long =
        positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
}
