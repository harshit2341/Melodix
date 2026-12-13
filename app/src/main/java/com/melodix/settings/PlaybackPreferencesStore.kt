package com.melodix.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.melodixPlaybackDataStore by preferencesDataStore(name = "melodix_playback")
data class PlaybackPreferences(
    val shuffleEnabled:Boolean=false, val repeatOneEnabled:Boolean=false,
    val vibeAutoplayEnabled:Boolean=true, val playbackSpeed:Float=1f,
    val equalizerPreset:String="Flat"
)
class PlaybackPreferencesStore(private val context:Context) {
    private object Keys {
        val shuffle=booleanPreferencesKey("shuffle_enabled")
        val repeatOne=booleanPreferencesKey("repeat_one_enabled")
        val vibe=booleanPreferencesKey("vibe_autoplay_enabled")
        val speed=floatPreferencesKey("playback_speed")
        val eq=stringPreferencesKey("equalizer_preset")
    }
    val preferences:Flow<PlaybackPreferences> = context.melodixPlaybackDataStore.data.map { p ->
        PlaybackPreferences(p[Keys.shuffle]?:false,p[Keys.repeatOne]?:false,p[Keys.vibe]?:true,
            PlaybackSpeedPolicy.normalize(p[Keys.speed]?:1f),
            EqualizerPresetPolicy.normalizePreset(p[Keys.eq]))
    }
    suspend fun setShuffleEnabled(v:Boolean){context.melodixPlaybackDataStore.edit{it[Keys.shuffle]=v}}
    suspend fun setRepeatOneEnabled(v:Boolean){context.melodixPlaybackDataStore.edit{it[Keys.repeatOne]=v}}
    suspend fun setVibeAutoplayEnabled(v:Boolean){context.melodixPlaybackDataStore.edit{it[Keys.vibe]=v}}
    suspend fun setPlaybackSpeed(v:Float){context.melodixPlaybackDataStore.edit{it[Keys.speed]=PlaybackSpeedPolicy.normalize(v)}}
    suspend fun setEqualizerPreset(v:String){context.melodixPlaybackDataStore.edit{it[Keys.eq]=EqualizerPresetPolicy.normalizePreset(v)}}
}
