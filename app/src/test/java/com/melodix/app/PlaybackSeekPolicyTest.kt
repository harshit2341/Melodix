package com.melodix.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSeekPolicyTest {
    @Test fun clampsForwardSeekToTrackEnd() {
        assertEquals(1000L, PlaybackSeekPolicy.target(900L, 1000L, 500L))
    }
    @Test fun clampsBackwardSeekToTrackStart() {
        assertEquals(0L, PlaybackSeekPolicy.target(100L, 1000L, -500L))
    }
    @Test fun unknownDurationDoesNotCreateNegativePosition() {
        assertEquals(0L, PlaybackSeekPolicy.target(500L, -1L, 100L))
    }
    @Test fun clampsSliderPosition() {
        assertEquals(1000L, PlaybackSeekPolicy.clamp(1500L, 1000L))
    }
    @Test fun handlesLargePositiveDeltaWithoutOverflow() {
        assertEquals(1000L, PlaybackSeekPolicy.target(900L, 1000L, Long.MAX_VALUE))
    }
    @Test fun handlesMinimumNegativeDeltaWithoutOverflow() {
        assertEquals(0L, PlaybackSeekPolicy.target(900L, 1000L, Long.MIN_VALUE))
    }
    @Test fun clampsNegativeSliderValuesToZero() {
        assertEquals(0L, PlaybackSeekPolicy.clamp(-500L, 1000L))
    }
}
