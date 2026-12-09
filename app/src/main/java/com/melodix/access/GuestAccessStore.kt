package com.melodix.access
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
private val Context.melodixGuestStore by preferencesDataStore("melodix_guest_access")
class GuestAccessStore(private val context:Context) {
    companion object { const val LIMIT=15 }
    private val playedKey=stringSetPreferencesKey("distinct_tracks_played")
    val distinctGuestTracksPlayed=context.melodixGuestStore.data.map { it[playedKey]?.size ?: 0 }
    suspend fun canStartTrack(trackId:String,registered:Boolean):Boolean {
        if(registered) return true
        val played=context.melodixGuestStore.data.map { it[playedKey] ?: emptySet() }
        var current=emptySet<String>()
        played.collect { current=it; throw kotlinx.coroutines.flow.internal.AbortFlowException(kotlinx.coroutines.flow.flowOf(it)) }
        return trackId in current || current.size < LIMIT
    }
    suspend fun tryRecordTrackStart(trackId:String,registered:Boolean):Boolean {
        if(registered) return true
        var allowed=false
        context.melodixGuestStore.edit { prefs ->
            val current=prefs[playedKey] ?: emptySet()
            if(trackId in current || current.size<LIMIT) { prefs[playedKey]=current+trackId; allowed=true }
        }
        return allowed
    }
}