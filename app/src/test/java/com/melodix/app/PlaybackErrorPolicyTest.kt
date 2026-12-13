package com.melodix.app

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackErrorPolicyTest {
    @Test fun explainsPermissionFailures() {
        assertTrue(PlaybackErrorPolicy.guidance(PlaybackException.ERROR_CODE_IO_NO_PERMISSION, "").contains("allow file access"))
    }

    @Test fun explainsMissingFiles() {
        assertTrue(PlaybackErrorPolicy.guidance(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND, "").contains("file is missing"))
    }

    @Test fun explainsUnsupportedMediaFromMedia3Code() {
        assertTrue(PlaybackErrorPolicy.guidance(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED, "").contains("unsupported or damaged"))
    }

    @Test fun explainsDecoderFailuresFromMedia3Code() {
        assertTrue(PlaybackErrorPolicy.guidance(PlaybackException.ERROR_CODE_DECODING_FAILED, "").contains("couldn't decode"))
    }

    @Test fun explainsNetworkFailuresFromMedia3Code() {
        assertTrue(PlaybackErrorPolicy.guidance(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT, "").contains("Check your connection"))
    }

    @Test fun fallsBackToPlatformMessageWhenCodeIsGeneric() {
        assertTrue(PlaybackErrorPolicy.guidance(PlaybackException.ERROR_CODE_IO_UNSPECIFIED, "Permission denied").contains("allow file access"))
    }

    @Test fun includesMedia3ErrorCodeForFallback() {
        assertTrue(PlaybackErrorPolicy.guidance(2999, "Unknown failure").endsWith("(Media3 error 2999)"))
    }
}
