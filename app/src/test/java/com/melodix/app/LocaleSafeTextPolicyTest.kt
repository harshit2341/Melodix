package com.melodix.app

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class LocaleSafeTextPolicyTest {
    @Test fun lowercaseDoesNotDependOnTurkishDeviceLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals("istanbul indie", "ISTANBUL INDIE".localeSafeLowercase())
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test fun lowercasePreservesUnicodeText() {
        assertEquals("café", "CAFÉ".localeSafeLowercase())
    }
}
