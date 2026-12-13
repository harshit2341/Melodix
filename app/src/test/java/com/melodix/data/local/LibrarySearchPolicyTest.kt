package com.melodix.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibrarySearchPolicyTest {
    @Test fun blankQueryMatchesEverything() {
        assertTrue(LibrarySearchPolicy.matches("  ", "Song", null, null, null))
    }
    @Test fun searchesAcrossAllMetadataFields() {
        assertTrue(LibrarySearchPolicy.matches("ambient night", "Blue", "Various", "Night Drive", "Ambient"))
    }
    @Test fun everyQueryTokenMustMatch() {
        assertFalse(LibrarySearchPolicy.matches("ambient jazz", "Blue", "Various", "Night Drive", "Ambient"))
    }
    @Test fun ignoresCaseAndExtraWhitespace() {
        assertTrue(LibrarySearchPolicy.matches("  BLUE   SKY ", "Blue Sky", null, null, null))
    }
}
