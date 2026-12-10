package com.melodix.settings

/**
 * Keeps persisted playback speed finite and within the supported 0.75x–2.0x range.
 * Invalid floating-point values fall back to normal speed rather than reaching the player.
 */
internal object PlaybackSpeedPolicy {
    const val MIN_SPEED = 0.75f
    const val MAX_SPEED = 2.0f
    const val DEFAULT_SPEED = 1.0f
    val selectableSpeeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    fun normalize(speed: Float): Float =
        if (speed.isFinite()) speed.coerceIn(MIN_SPEED, MAX_SPEED) else DEFAULT_SPEED

    /** Advances to the next supported preset, wrapping from 2.0x back to 0.75x. */
    fun next(speed: Float): Float {
        val current = normalize(speed)
        return selectableSpeeds.firstOrNull { it > current + 0.01f }
            ?: selectableSpeeds.first()
    }
}
