package com.melodix.app

import android.media.audiofx.Equalizer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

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
        synchronized(equalizerLock) { runCatching { activeEqualizer?.release() }; activeEqualizer = null }
        mediaSession?.release(); player?.release()
        mediaSession = null; player = null
        super.onDestroy()
    }
    companion object {
        private val equalizerLock = Any()
        @Volatile private var activeEqualizer: Equalizer? = null
        @Volatile private var requestedPreset = "Flat"
        fun applyEqualizerPreset(preset: String) {
            requestedPreset = preset.takeIf { it in setOf("Flat","Bass Boost","Vocal","Treble","Rock") } ?: "Flat"
            synchronized(equalizerLock) { activeEqualizer?.let { eq -> runCatching { applyPresetLevels(eq, requestedPreset) } } }
        }
        private fun applyPresetLevels(eq: Equalizer, preset: String) {
            val curve = when (preset) {
                "Bass Boost" -> listOf(5,4,1,-1,-2); "Vocal" -> listOf(-2,0,3,3,1)
                "Treble" -> listOf(-2,-1,0,3,5); "Rock" -> listOf(4,2,-1,2,4); else -> listOf(0,0,0,0,0)
            }
            val bands=eq.numberOfBands.toInt().coerceAtLeast(1); val range=eq.bandLevelRange
            for (band in 0 until bands) {
                val index=if(bands==1) 2 else (band.toFloat()/(bands-1)*4).toInt().coerceIn(0,4)
                eq.setBandLevel(band.toShort(), (curve[index]*100).coerceIn(range[0].toInt(),range[1].toInt()).toShort())
            }
        }
    }
}