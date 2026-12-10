package com.melodix.auth

/** Pure input rules shared by the Firebase adapter and unit tests. */
internal object AuthInputPolicy {
    fun emailError(email: String): String? {
        val value = email.trim()
        return when {
            value.isEmpty() -> "Enter your email address."
            !EMAIL.matches(value) -> "Enter a valid email address."
            else -> null
        }
    }

    fun passwordError(password: String): String? =
        when {
            password.isEmpty() -> "Enter your password."
            password.length < MIN_PASSWORD_LENGTH -> "Password must be at least $MIN_PASSWORD_LENGTH characters."
            else -> null
        }

    const val MIN_PASSWORD_LENGTH = 8
    private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
}
