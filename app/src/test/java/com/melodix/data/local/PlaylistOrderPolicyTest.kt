package com.melodix.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistOrderPolicyTest {
    private val tracks = listOf("a", "b", "c", "d")

    @Test fun movingTrackForwardPreservesRelativeOrder() {
        assertEquals(listOf("b", "c", "a", "d"), PlaylistOrderPolicy.reorder(tracks, 0, 2))
    }

    @Test fun movingTrackBackwardPreservesRelativeOrder() {
        assertEquals(listOf("a", "d", "b", "c"), PlaylistOrderPolicy.reorder(tracks, 3, 1))
    }

    @Test fun invalidIndexesLeaveOrderUnchanged() {
        assertEquals(tracks, PlaylistOrderPolicy.reorder(tracks, -1, 2))
        assertEquals(tracks, PlaylistOrderPolicy.reorder(tracks, 0, 4))
    }

    @Test fun sameIndexLeavesOrderUnchanged() {
        assertEquals(tracks, PlaylistOrderPolicy.reorder(tracks, 2, 2))
    }

    @Test fun positionsAreContiguousAndZeroBased() {
        assertEquals(mapOf("a" to 0, "b" to 1, "c" to 2), PlaylistOrderPolicy.positions(listOf("a", "b", "c")))
    }

    @Test fun emptyPlaylistHasNoPositions() {
        assertEquals(emptyMap<String, Int>(), PlaylistOrderPolicy.positions(emptyList()))
    }
}
