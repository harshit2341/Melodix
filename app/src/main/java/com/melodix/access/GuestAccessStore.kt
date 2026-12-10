package com.melodix.access

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.melodixGuestStore by preferencesDataStore("melodix_guest_access")

class GuestAccessStore(private val context: Context) {
    companion object {
        const val LIMIT = 15
    }

    private val playedKey = stringSetPreferencesKey("distinct_tracks_played")

    val distinctGuestTracksPlayed = context.melodixGuestStore.data.map {
        GuestTrackLimitPolicy.countDistinct(it[playedKey] ?: emptySet())
    }

    /** Checks quota before playback without consuming a track when playback setup fails. */
    suspend fun tryReserveTrackStart(trackId: String, registered: Boolean): Boolean {
        if (registered) return true
        val played = context.melodixGuestStore.data.first()[playedKey] ?: emptySet()
        return GuestTrackLimitPolicy.canStart(trackId, played, LIMIT)
    }

    /** Atomically commits one distinct track start, cleaning legacy IDs as part of the write. */
    suspend fun tryRecordTrackStart(trackId: String, registered: Boolean): Boolean {
        if (registered) return true
        var allowed = false
        context.melodixGuestStore.edit { prefs ->
            val current = prefs[playedKey] ?: emptySet()
            val updated = GuestTrackLimitPolicy.recordStart(trackId, current, LIMIT)
            if (updated != null) {
                prefs[playedKey] = updated
                allowed = true
            }
        }
        return allowed
    }
}
