package com.melodix.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSpeedPolicyTest {
    @Test fun preservesNormalSpeed() {
        assertEquals(1.0f, PlaybackSpeedPolicy.normalize(1.0f), 0.0001f)
    }

    @Test fun clampsBelowMinimum() {
        assertEquals(0.75f, PlaybackSpeedPolicy.normalize(0.2f), 0.0001f)
    }

    @Test fun clampsAboveMaximum() {
        assertEquals(2.0f, PlaybackSpeedPolicy.normalize(3.5f), 0.0001f)
    }

    @Test fun acceptsBothSupportedBoundaries() {
        assertEquals(0.75f, PlaybackSpeedPolicy.normalize(0.75f), 0.0001f)
        assertEquals(2.0f, PlaybackSpeedPolicy.normalize(2.0f), 0.0001f)
    }

    @Test fun replacesNanWithNormalSpeed() {
        assertEquals(1.0f, PlaybackSpeedPolicy.normalize(Float.NaN), 0.0001f)
    }

    @Test fun replacesInfiniteValuesWithNormalSpeed() {
        assertEquals(1.0f, PlaybackSpeedPolicy.normalize(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(1.0f, PlaybackSpeedPolicy.normalize(Float.NEGATIVE_INFINITY), 0.0001f)
    }

    @Test fun cyclesThroughSupportedPresetsAndWraps() {
        assertEquals(1.0f, PlaybackSpeedPolicy.next(0.75f), 0.0001f)
        assertEquals(1.25f, PlaybackSpeedPolicy.next(1.0f), 0.0001f)
        assertEquals(1.5f, PlaybackSpeedPolicy.next(1.25f), 0.0001f)
        assertEquals(2.0f, PlaybackSpeedPolicy.next(1.5f), 0.0001f)
        assertEquals(0.75f, PlaybackSpeedPolicy.next(2.0f), 0.0001f)
    }

    @Test fun advancesFromCustomSpeedToNextPreset() {
        assertEquals(1.25f, PlaybackSpeedPolicy.next(1.1f), 0.0001f)
    }

    @Test fun invalidSpeedCyclesFromNormalSpeed() {
        assertEquals(1.25f, PlaybackSpeedPolicy.next(Float.NaN), 0.0001f)
    }
}
