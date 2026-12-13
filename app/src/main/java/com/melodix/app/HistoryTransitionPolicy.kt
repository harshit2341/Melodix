package com.melodix.app

import androidx.media3.common.Player

/** Only genuine track transitions should add a listening-history entry. */
internal object HistoryTransitionPolicy {
    fun shouldRecord(reason: Int): Boolean = when (reason) {
        Player.MEDIA_ITEM_TRANSITION_REASON_AUTO,
        Player.MEDIA_ITEM_TRANSITION_REASON_SEEK,
        Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT -> true
        Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED -> false
        else -> false
    }
}
