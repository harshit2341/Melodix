package com.melodix.app

import java.util.Locale

/** Converts platform/decoder messages into short, user-actionable playback guidance. */
internal object PlaybackErrorPolicy {
    fun guidance(errorCode: Int, details: String): String {
        val normalized = details.lowercase(Locale.ROOT)
        val message = when {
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
        return "$message (Media3 error $errorCode)"
    }
}
