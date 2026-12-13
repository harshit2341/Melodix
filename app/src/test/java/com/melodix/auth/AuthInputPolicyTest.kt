package com.melodix.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthInputPolicyTest {
    @Test fun rejectsBlankAndMalformedEmails() {
        assertEquals("Enter your email address.", AuthInputPolicy.emailError("  "))
        assertEquals("Enter a valid email address.", AuthInputPolicy.emailError("not-an-email"))
        assertEquals("Enter a valid email address.", AuthInputPolicy.emailError("user@domain"))
    }

    @Test fun acceptsTrimmedEmail() {
        assertNull(AuthInputPolicy.emailError("  listener@example.com  "))
    }

    @Test fun enforcesPasswordLengthForRegistration() {
        assertEquals("Enter your password.", AuthInputPolicy.passwordError(""))
        assertEquals("Password must be at least 8 characters.", AuthInputPolicy.passwordError("1234567"))
        assertNull(AuthInputPolicy.passwordError("12345678"))
    }
}
