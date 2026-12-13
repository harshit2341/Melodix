package com.melodix.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistNamePolicyTest {
    @Test fun trimsValidNames() {
        assertEquals("Road Trip", PlaylistNamePolicy.normalize("  Road Trip  "))
    }

    @Test fun rejectsBlankNames() {
        assertEquals(null, PlaylistNamePolicy.normalize("   "))
    }

    @Test fun rejectsNamesLongerThanFortyCharacters() {
        assertEquals(null, PlaylistNamePolicy.normalize("a".repeat(PlaylistNamePolicy.MAX_LENGTH + 1)))
    }

    @Test fun acceptsNameAtMaximumLength() {
        assertEquals("a".repeat(40), PlaylistNamePolicy.normalize("a".repeat(40)))
    }

    @Test fun rejectsCaseInsensitiveDuplicates() {
        assertFalse(PlaylistNamePolicy.isAvailable("road trip", listOf("Road Trip", "Focus")))
    }

    @Test fun allowsCurrentPlaylistNameDuringRename() {
        assertTrue(PlaylistNamePolicy.isAvailable("ROAD TRIP", listOf("Road Trip", "Focus"), currentName = "Road Trip"))
    }

    @Test fun rejectsDuplicateWhenRenamingToAnotherPlaylistName() {
        assertFalse(PlaylistNamePolicy.isAvailable("focus", listOf("Road Trip", "Focus"), currentName = "Road Trip"))
    }
}
