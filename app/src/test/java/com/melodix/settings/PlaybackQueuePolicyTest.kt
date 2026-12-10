package com.melodix.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackQueuePolicyTest {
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
