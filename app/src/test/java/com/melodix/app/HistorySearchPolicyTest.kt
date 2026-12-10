package com.melodix.app

import java.util.Locale
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistorySearchPolicyTest {
    @Test fun blankQueryMatchesAll() { assertTrue(HistorySearchPolicy.matches("  ", "Song", null)) }
    @Test fun searchesTitleAndArtist() { assertTrue(HistorySearchPolicy.matches("arijit night", "Night Drive", "Arijit Singh")) }
    @Test fun allTokensMustMatch() { assertFalse(HistorySearchPolicy.matches("arijit jazz", "Night Drive", "Arijit Singh")) }
    @Test fun ignoresCaseAndWhitespace() { assertTrue(HistorySearchPolicy.matches("  NIGHT   DRIVE ", "Night Drive", null)) }

    @Test fun matchingIsIndependentOfTurkishDeviceLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertTrue(HistorySearchPolicy.matches("istanbul", "ISTANBUL Nights", null))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test fun treatsUnicodeWhitespaceAsTokenSeparators() {
        assertTrue(HistorySearchPolicy.matches("night\u00a0drive", "Night Drive", null))
    }

    @Test fun emptyArtistDoesNotBreakTitleSearch() {
        assertTrue(HistorySearchPolicy.matches("melodix", "Melodix Theme", ""))
    }
}
