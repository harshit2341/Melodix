package com.melodix.app

import java.io.FileNotFoundException
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryScanPolicyTest {
    @Test fun reportsLostUriPermission() {
        assertEquals(LibraryScanPolicy.PERMISSION_LOST, LibraryScanPolicy.statusForFailure(SecurityException()))
    }
    @Test fun reportsMissingFiles() {
        assertEquals(LibraryScanPolicy.FILE_MISSING, LibraryScanPolicy.statusForFailure(FileNotFoundException()))
    }
    @Test fun reportsOtherProviderFailuresAsUnreadable() {
        assertEquals(LibraryScanPolicy.UNREADABLE, LibraryScanPolicy.statusForFailure(IllegalStateException()))
    }
    @Test fun findsPermissionFailureWrappedByProvider() {
        assertEquals(
            LibraryScanPolicy.PERMISSION_LOST,
            LibraryScanPolicy.statusForFailure(IOException("provider failed", SecurityException("permission revoked")))
        )
    }
    @Test fun findsMissingFileWrappedByProvider() {
        assertEquals(
            LibraryScanPolicy.FILE_MISSING,
            LibraryScanPolicy.statusForFailure(IOException("provider failed", FileNotFoundException("gone")))
        )
    }
}
