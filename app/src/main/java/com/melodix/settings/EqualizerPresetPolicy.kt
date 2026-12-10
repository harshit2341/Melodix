package com.melodix.settings

/**
 * Maps five-point EQ curves onto the device's actual band count and clamps
 * every level to the Equalizer implementation's supported range.
 */
internal object EqualizerPresetPolicy {
    private val curves = mapOf(
        "Flat" to listOf(0, 0, 0, 0, 0),
        "Bass Boost" to listOf(5, 4, 1, -1, -2),
        "Vocal" to listOf(-2, 0, 3, 3, 1),
        "Treble" to listOf(-2, -1, 0, 3, 5),
        "Rock" to listOf(4, 2, -1, 2, 4)
    )

    val supportedPresets: Set<String> = curves.keys

    fun normalizePreset(preset: String?): String =
        preset?.takeIf { it in supportedPresets } ?: "Flat"

    fun levelsFor(preset: String, bandCount: Int, minLevel: Int, maxLevel: Int): List<Short> {
        if (bandCount <= 0) return emptyList()
        val curve = curves[normalizePreset(preset)] ?: curves.getValue("Flat")
        val low = minOf(minLevel, maxLevel)
        val high = maxOf(minLevel, maxLevel)
        return (0 until bandCount).map { band ->
            val position = if (bandCount == 1) 2f else band.toFloat() * 4f / (bandCount - 1)
            val left = position.toInt().coerceIn(0, 4)
            val right = (left + 1).coerceAtMost(4)
            val fraction = position - left
            val db = curve[left] + (curve[right] - curve[left]) * fraction
            (db * 100f).toInt().coerceIn(low, high).toShort()
        }
    }
}
