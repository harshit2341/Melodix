package com.melodix.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionPolicyTest {
    @Test fun requestsOnAndroid13WhenNotGranted() {
        assertTrue(NotificationPermissionPolicy.shouldRequest(33, false))
    }

    @Test fun requestsOnNewerAndroidWhenNotGranted() {
        assertTrue(NotificationPermissionPolicy.shouldRequest(35, false))
    }

    @Test fun skipsWhenAlreadyGranted() {
        assertFalse(NotificationPermissionPolicy.shouldRequest(35, true))
    }

    @Test fun skipsBeforeAndroid13() {
        assertFalse(NotificationPermissionPolicy.shouldRequest(32, false))
    }
}
