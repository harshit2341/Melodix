package com.melodix.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryMetadataPolicyTest {
    @Test fun completeRequiresArtistAlbumAndGenre() {
        assertTrue(LibraryMetadataPolicy.hasCompleteTags("Artist", "Album", "Genre"))
        assertFalse(LibraryMetadataPolicy.hasCompleteTags("Artist", "Album", " "))
    }
    @Test fun completeFilterExcludesMissingTags() {
        assertFalse(LibraryMetadataPolicy.matches("Complete tags", "Artist", null, "Genre"))
    }
    @Test fun missingFilterIncludesIncompleteTags() {
        assertTrue(LibraryMetadataPolicy.matches("Missing tags", null, "Album", "Genre"))
    }
    @Test fun unknownFilterDefaultsToAll() {
        assertTrue(LibraryMetadataPolicy.matches("All tracks", null, null, null))
    }
}
