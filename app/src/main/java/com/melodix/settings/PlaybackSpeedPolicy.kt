package com.melodix.settings

/**
 * Keeps persisted playback speed finite and within the supported 0.75x–2.0x range.
 * Invalid floating-point values fall back to normal speed rather than reaching the player.
 */
internal object PlaybackSpeedPolicy {
    const val MIN_SPEED = 0.75f
    const val MAX_SPEED = 2.0f
    const val DEFAULT_SPEED = 1.0f

    fun normalize(speed: Float): Float =
        if (speed.isFinite()) speed.coerceIn(MIN_SPEED, MAX_SPEED) else DEFAULT_SPEED
}
