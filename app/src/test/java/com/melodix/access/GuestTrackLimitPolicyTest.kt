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

    @Test fun preflightDoesNotConsumeTheDistinctTrackAllowance() {
        val played = setOf("track-1")
        assertTrue(GuestTrackLimitPolicy.canStart("track-2", played, 2))
        assertEquals(setOf("track-1"), played)
    }

    @Test fun failedPreflightLeavesThePlayedSetUnchanged() {
        val played = setOf("track-1", "track-2")
        assertFalse(GuestTrackLimitPolicy.canStart("track-3", played, 2))
        assertEquals(setOf("track-1", "track-2"), played)
    }

    @Test fun trimsLegacyIdsAndRemovesBlankEntriesBeforeCounting() {
        val legacy = setOf(" track-1 ", "track-1", "", "   ", "track-2")
        assertEquals(2, GuestTrackLimitPolicy.countDistinct(legacy))
        assertTrue(GuestTrackLimitPolicy.canStart("track-1", legacy, 2))
        assertFalse(GuestTrackLimitPolicy.canStart("track-3", legacy, 2))
    }

    @Test fun recordStartPersistsCanonicalizedLegacyIds() {
        val legacy = setOf(" track-1 ", "", "track-2")
        assertEquals(setOf("track-1", "track-2", "track-3"),
            GuestTrackLimitPolicy.recordStart(" track-3 ", legacy, 3))
    }

    @Test fun blankTrackIdsCannotConsumeQuota() {
        assertFalse(GuestTrackLimitPolicy.canStart("   ", emptySet(), 15))
        assertNull(GuestTrackLimitPolicy.recordStart("   ", emptySet(), 15))
    }
}
