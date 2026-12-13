package com.melodix.data.local

/**
 * Validation rules shared by playlist creation and rename operations.
 * Names are stored trimmed and compared case-insensitively by the database.
 */
object PlaylistNamePolicy {
    const val MAX_LENGTH = 40

    fun normalize(candidate: String): String? {
        val normalized = candidate.trim()
        return normalized.takeIf { it.isNotEmpty() && it.length <= MAX_LENGTH }
    }

    fun isAvailable(candidate: String, existingNames: Collection<String>, currentName: String? = null): Boolean {
        val normalized = normalize(candidate) ?: return false
        return existingNames.none { existing ->
            existing.trim().equals(normalized, ignoreCase = true) &&
                (currentName == null || !existing.trim().equals(currentName.trim(), ignoreCase = true))
        }
    }
}
