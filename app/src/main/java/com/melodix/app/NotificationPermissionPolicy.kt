package com.melodix.app

/** Runtime notification permission is required only on Android 13+ and only until granted. */
internal object NotificationPermissionPolicy {
    fun shouldRequest(sdkInt: Int, alreadyGranted: Boolean): Boolean =
        sdkInt >= 33 && !alreadyGranted
}
