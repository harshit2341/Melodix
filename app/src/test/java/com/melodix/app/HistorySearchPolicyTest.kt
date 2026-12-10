package com.melodix.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistorySearchPolicyTest {
    @Test fun blankQueryMatchesAll() { assertTrue(HistorySearchPolicy.matches("  ", "Song", null)) }
    @Test fun searchesTitleAndArtist() { assertTrue(HistorySearchPolicy.matches("arijit night", "Night Drive", "Arijit Singh")) }
    @Test fun allTokensMustMatch() { assertFalse(HistorySearchPolicy.matches("arijit jazz", "Night Drive", "Arijit Singh")) }
    @Test fun ignoresCaseAndWhitespace() { assertTrue(HistorySearchPolicy.matches("  NIGHT   DRIVE ", "Night Drive", null)) }
}
