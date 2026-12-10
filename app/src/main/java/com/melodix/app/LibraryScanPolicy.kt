package com.melodix.app

import java.io.FileNotFoundException

/** Maps file-provider failures to stable library diagnostics without deleting entries. */
internal object LibraryScanPolicy {
    const val AVAILABLE = "Available"
    const val PROVIDER_EMPTY = "Unavailable · provider returned no file"
    const val PERMISSION_LOST = "Permission lost · re-import"
    const val FILE_MISSING = "File missing · re-import"
    const val UNREADABLE = "Unreadable · check file"

    fun statusForFailure(error: Throwable): String = when (error) {
        is SecurityException -> PERMISSION_LOST
        is FileNotFoundException -> FILE_MISSING
        else -> UNREADABLE
    }
}
