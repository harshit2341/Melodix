package com.melodix.app

import android.media.audiofx.Equalizer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.melodix.settings.EqualizerPresetPolicy

@OptIn(UnstableApi::class)
class MelodixPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private val audioSessionListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) = attachEqualizer(audioSessionId)
    }

    override fun onCreate() {
        super.onCreate()
        val exo = ExoPlayer.Builder(this).build()
        player = exo
        exo.addListener(audioSessionListener)
        mediaSession = MediaSession.Builder(this, exo).build()
        if (exo.audioSessionId > 0) attachEqualizer(exo.audioSessionId)
    }

    private fun attachEqualizer(id: Int) = synchronized(equalizerLock) {
        runCatching { activeEqualizer?.release() }
        activeEqualizer = if (id > 0) runCatching {
            Equalizer(0, id).apply { enabled = true; applyPresetLevels(this, requestedPreset) }
        }.getOrNull() else null
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        player?.removeListener(audioSessionListener)
        synchronized(equalizerLock) {
            runCatching { activeEqualizer?.enabled = false }
            runCatching { activeEqualizer?.release() }
            activeEqualizer = null
        }
        mediaSession?.release()
        player?.release()
        mediaSession = null
        player = null
        super.onDestroy()
    }

    companion object {
        private val equalizerLock = Any()
        private val allowedPresets = setOf("Flat", "Bass Boost", "Vocal", "Treble", "Rock")
        @Volatile private var activeEqualizer: Equalizer? = null
        @Volatile private var requestedPreset = "Flat"

        fun applyEqualizerPreset(preset: String) {
            requestedPreset = preset.takeIf { it in allowedPresets } ?: "Flat"
            synchronized(equalizerLock) {
                activeEqualizer?.let { eq -> runCatching { applyPresetLevels(eq, requestedPreset) } }
            }
        }

        private fun applyPresetLevels(eq: Equalizer, preset: String) {
            val range = eq.bandLevelRange
            val levels = EqualizerPresetPolicy.levelsFor(
                preset = preset,
                bandCount = eq.numberOfBands.toInt(),
                minLevel = range[0].toInt(),
                maxLevel = range[1].toInt()
            )
            levels.forEachIndexed { band, level ->
                runCatching { eq.setBandLevel(band.toShort(), level) }
            }
        }
    }
}
