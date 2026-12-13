package com.melodix.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerPresetPolicyTest {
    @Test fun flatPresetReturnsZeroForEveryBand() {
        assertEquals(listOf(0, 0, 0, 0, 0, 0), EqualizerPresetPolicy.levelsFor("Flat", 6, -1500, 1500).map { it.toInt() })
    }

    @Test fun mapsCurvesToSingleAndNonFiveBandDevices() {
        assertEquals(1, EqualizerPresetPolicy.levelsFor("Bass Boost", 1, -1200, 1200).size)
        assertEquals(3, EqualizerPresetPolicy.levelsFor("Bass Boost", 3, -1200, 1200).size)
        assertEquals(8, EqualizerPresetPolicy.levelsFor("Vocal", 8, -1200, 1200).size)
    }

    @Test fun clampsEveryBandToDeviceRange() {
        val levels = EqualizerPresetPolicy.levelsFor("Bass Boost", 10, -250, 250)
        assertTrue(levels.all { it.toInt() in -250..250 })
    }

    @Test fun unknownPresetFallsBackToFlat() {
        assertEquals("Flat", EqualizerPresetPolicy.normalizePreset("not-a-preset"))
        assertEquals(
            EqualizerPresetPolicy.levelsFor("Flat", 5, -1000, 1000),
            EqualizerPresetPolicy.levelsFor("not-a-preset", 5, -1000, 1000)
        )
    }

    @Test fun nullAndBlankPresetsFallBackToFlat() {
        assertEquals("Flat", EqualizerPresetPolicy.normalizePreset(null))
        assertEquals("Flat", EqualizerPresetPolicy.normalizePreset(""))
        assertEquals("Flat", EqualizerPresetPolicy.normalizePreset("   "))
    }

    @Test fun supportedPresetsAreStableAndComplete() {
        assertEquals(setOf("Flat", "Bass Boost", "Vocal", "Treble", "Rock"), EqualizerPresetPolicy.supportedPresets)
        EqualizerPresetPolicy.supportedPresets.forEach {
            assertEquals(it, EqualizerPresetPolicy.normalizePreset(it))
        }
    }

    @Test fun invalidBandCountReturnsEmptyList() {
        assertEquals(emptyList<Short>(), EqualizerPresetPolicy.levelsFor("Rock", 0, -1000, 1000))
    }

    @Test fun reversedDeviceRangeIsHandledSafely() {
        assertTrue(EqualizerPresetPolicy.levelsFor("Rock", 5, 300, -300).all { it.toInt() in -300..300 })
    }
}
