package com.melodix.settings

import com.melodix.access.GuestTrackLimitPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackQueuePolicyTest {
    @Test fun playbackQueueStorageIsIsolatedPerAccount() {
        assertTrue(playbackQueuePreferenceName("user-a") != playbackQueuePreferenceName("user-b"))
        assertEquals("queue_json_user-a", playbackQueuePreferenceName(" user-a "))
    }

    @Test fun rejectsBlankAccountIdForQueueStorage() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            playbackQueuePreferenceName("   ")
        }
    }

    @Test fun removesEntriesWithoutUriOrTitle() {
        val result = PlaybackQueuePolicy.normalize(
            SavedPlaybackQueue(
                listOf(
                    SavedQueueItem("", "Missing URI", "Artist"),
                    SavedQueueItem("content://track/2", "Valid", "Artist"),
                    SavedQueueItem("content://track/3", " ", "Artist")
                ), 1, 500
            )
        )
        assertEquals(listOf("Valid"), result.items.map { it.title })
        assertEquals(0, result.currentIndex)
    }

    @Test fun keepsSelectedTrackWhenEarlierInvalidEntryIsRemoved() {
        val result = PlaybackQueuePolicy.normalize(
            SavedPlaybackQueue(
                listOf(
                    SavedQueueItem("", "Invalid", "Artist"),
                    SavedQueueItem("content://track/2", "Selected", "Artist"),
                    SavedQueueItem("content://track/3", "Next", "Artist")
                ), 1, 0
            )
        )
        assertEquals("Selected", result.items[result.currentIndex].title)
    }

    @Test fun selectsNextValidTrackWhenSelectedEntryIsInvalid() {
        val result = PlaybackQueuePolicy.normalize(
            SavedPlaybackQueue(
                listOf(
                    SavedQueueItem("content://track/1", "First", "Artist"),
                    SavedQueueItem("", "Invalid", "Artist"),
                    SavedQueueItem("content://track/3", "Next", "Artist")
                ), 1, 0
            )
        )
        assertEquals("Next", result.items[result.currentIndex].title)
    }

    @Test fun resetsPositionWhenSelectedEntryIsRemovedDuringNormalization() {
        val result = PlaybackQueuePolicy.normalize(
            SavedPlaybackQueue(
                listOf(
                    SavedQueueItem("content://track/1", "First", "Artist"),
                    SavedQueueItem("", "Missing", "Artist"),
                    SavedQueueItem("content://track/3", "Next", "Artist")
                ),
                1,
                12_500L
            )
        )
        assertEquals("Next", result.items[result.currentIndex].title)
        assertEquals(0L, result.positionMs)
    }

    @Test fun trimsFieldsAndUsesArtistFallback() {
        val result = PlaybackQueuePolicy.normalize(
            SavedPlaybackQueue(
                listOf(SavedQueueItem(" content://track/1 ", " Song ", "  ", "  Album  ")),
                0, 0
            )
        )
        assertEquals(SavedQueueItem("content://track/1", "Song", "Unknown artist", "Album"), result.items.single())
    }

    @Test fun clampsIndexAndPosition() {
        val result = PlaybackQueuePolicy.normalize(
            SavedPlaybackQueue(
                listOf(SavedQueueItem("content://track/1", "Song", "Artist")),
                99, -10
            )
        )
        assertEquals(0, result.currentIndex)
        assertEquals(0L, result.positionMs)
    }

    @Test fun emptyQueueHasSafeIndex() {
        val result = PlaybackQueuePolicy.normalize(SavedPlaybackQueue(emptyList(), 99, 0))
        assertEquals(0, result.currentIndex)
        assertEquals(emptyList<SavedQueueItem>(), result.items)
    }
}

class GuestTrackLimitPolicyEdgeTest {
    @Test fun trimsTrackIdsBeforeRecording() {
        assertEquals(setOf("track-1"),
            GuestTrackLimitPolicy.recordStart("  track-1  ", emptySet(), 1))
        assertTrue(GuestTrackLimitPolicy.canStart(" track-1 ", setOf("track-1"), 1))
    }

    @Test fun rejectsBlankTrackIdsWithoutConsumingQuota() {
        assertFalse(GuestTrackLimitPolicy.canStart("   ", emptySet(), 15))
        assertNull(GuestTrackLimitPolicy.recordStart("   ", emptySet(), 15))
    }

    @Test fun allowsPreviouslyPlayedTrackAtQuotaLimit() {
        val played = setOf("track-1", "track-2")
        assertTrue(GuestTrackLimitPolicy.canStart("track-1", played, 2))
        assertEquals(played, GuestTrackLimitPolicy.recordStart("track-1", played, 2))
    }

    @Test fun blocksNewTrackAtQuotaLimit() {
        val played = setOf("track-1", "track-2")
        assertFalse(GuestTrackLimitPolicy.canStart("track-3", played, 2))
        assertNull(GuestTrackLimitPolicy.recordStart("track-3", played, 2))
    }
}

class PlaybackQueueSnapshotPolicyTest {
    @Test fun keepsSelectedItemIndexWhenEarlierItemsCannotBeRestored() {
        val result = PlaybackQueuePolicy.snapshot(
            listOf(
                SavedQueueItem("content://track/1", "First", "Artist"),
                null,
                SavedQueueItem("content://track/3", "Selected", "Artist"),
                SavedQueueItem("content://track/4", "Next", "Artist")
            ),
            currentIndex = 2,
            positionMs = 1200L
        )
        assertEquals("Selected", result.items[result.currentIndex].title)
        assertEquals(1, result.currentIndex)
        assertEquals(1200L, result.positionMs)
    }

    @Test fun selectsNextRestorableItemWhenCurrentItemCannotBeSaved() {
        val result = PlaybackQueuePolicy.snapshot(
            listOf(
                SavedQueueItem("content://track/1", "First", "Artist"),
                null,
                SavedQueueItem("content://track/3", "Next", "Artist")
            ),
            currentIndex = 1,
            positionMs = -50L
        )
        assertEquals("Next", result.items[result.currentIndex].title)
        assertEquals(0L, result.positionMs)
    }

    @Test fun preservesPositionWhenSelectedItemIsStillRestorable() {
        val result = PlaybackQueuePolicy.snapshot(
            listOf(
                SavedQueueItem("content://track/1", "First", "Artist"),
                SavedQueueItem("content://track/2", "Current", "Artist")
            ),
            currentIndex = 1,
            positionMs = 2400L
        )
        assertEquals("Current", result.items[result.currentIndex].title)
        assertEquals(2400L, result.positionMs)
    }

    @Test fun emptySnapshotHasSafeIndex() {
        val result = PlaybackQueuePolicy.snapshot(listOf(null, null), 1, 0L)
        assertTrue(result.items.isEmpty())
        assertEquals(0, result.currentIndex)
    }
}
