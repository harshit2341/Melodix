package com.melodix.app

import androidx.media3.common.PlaybackException
import java.util.Locale

/** Converts Media3 codes and platform messages into short, user-actionable playback guidance. */
internal object PlaybackErrorPolicy {
    fun guidance(errorCode: Int, details: String): String {
        val normalized = details.lowercase(Locale.ROOT)
        val message = when (errorCode) {
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                "Melodix can't access this audio file. Re-import it and allow file access."
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                "This audio file is missing or was moved. Remove it from the library and import it again."
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                "The audio source couldn't be reached. Check your connection and try again."
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
                "This audio format may be unsupported or damaged. Try another audio file."
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
                "Your device couldn't decode this audio. Try a different format or quality."
            else -> when {
                "permission" in normalized || "denied" in normalized ->
                    "Melodix can't access this audio file. Re-import it and allow file access."
                "not found" in normalized || "no such file" in normalized || "does not exist" in normalized ->
                    "This audio file is missing or was moved. Remove it from the library and import it again."
                "malformed" in normalized || "parser" in normalized || "unsupported container" in normalized ->
                    "This audio format may be unsupported or damaged. Try another audio file."
                "decoder" in normalized || "decode" in normalized || "codec" in normalized ->
                    "Your device couldn't decode this audio. Try a different format or quality."
                "network" in normalized || "http" in normalized || "timeout" in normalized || "connection" in normalized ->
                    "The audio source couldn't be reached. Check your connection and try again."
                else ->
                    "Melodix couldn't play this track. Check that the file is available and try re-importing it."
            }
        }
        return "$message (Media3 error $errorCode)"
    }
}
