package com.melodix.app

import androidx.media3.common.Player

/** Avoid counting the initial setMediaItem transition twice; explicit start handlers record it. */
internal object HistoryTransitionPolicy {
    fun shouldRecord(reason: Int): Boolean =
        reason != Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED
}
