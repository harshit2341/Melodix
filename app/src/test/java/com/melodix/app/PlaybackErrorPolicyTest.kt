package com.melodix.app

import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackErrorPolicyTest {
    @Test fun explainsPermissionFailures() {
        assertTrue(PlaybackErrorPolicy.guidance(2001, "Permission denied").contains("allow file access"))
    }

    @Test fun explainsMissingFiles() {
        assertTrue(PlaybackErrorPolicy.guidance(2002, "No such file").contains("file is missing"))
    }

    @Test fun explainsUnsupportedMedia() {
        assertTrue(PlaybackErrorPolicy.guidance(2003, "Malformed container parser").contains("unsupported or damaged"))
    }

    @Test fun explainsDecoderFailures() {
        assertTrue(PlaybackErrorPolicy.guidance(2004, "Decoder initialization failed").contains("couldn't decode"))
    }

    @Test fun explainsNetworkFailures() {
        assertTrue(PlaybackErrorPolicy.guidance(2005, "Network connection timeout").contains("Check your connection"))
    }

    @Test fun includesMedia3ErrorCodeForFallback() {
        assertTrue(PlaybackErrorPolicy.guidance(2999, "Unknown failure").endsWith("(Media3 error 2999)"))
    }
}
