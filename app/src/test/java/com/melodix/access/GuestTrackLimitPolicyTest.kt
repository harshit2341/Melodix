package com.melodix.access

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuestTrackLimitPolicyTest {
    @Test fun allowsNewTrackBelowLimit() {
        assertTrue(GuestTrackLimitPolicy.canStart("track-2", setOf("track-1"), 15))
    }

    @Test fun blocksNewTrackAtLimit() {
        val played = (1..15).map { "track-$it" }.toSet()
        assertFalse(GuestTrackLimitPolicy.canStart("track-16", played, 15))
        assertNull(GuestTrackLimitPolicy.recordStart("track-16", played, 15))
    }

    @Test fun allowsPreviouslyPlayedTrackAtLimit() {
        val played = (1..15).map { "track-$it" }.toSet()
        assertTrue(GuestTrackLimitPolicy.canStart("track-4", played, 15))
        assertEquals(played, GuestTrackLimitPolicy.recordStart("track-4", played, 15))
    }

    @Test fun recordsNewTrackOnlyOnce() {
        val first = GuestTrackLimitPolicy.recordStart("track-1", emptySet(), 15)
        assertNotNull(first)
        assertEquals(setOf("track-1"), first)
        assertEquals(setOf("track-1"), GuestTrackLimitPolicy.recordStart("track-1", first!!, 15))
    }

    @Test fun zeroLimitBlocksNewTracks() {
        assertFalse(GuestTrackLimitPolicy.canStart("track-1", emptySet(), 0))
    }
}
