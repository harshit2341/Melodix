package com.melodix.app

import java.io.FileNotFoundException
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
}
