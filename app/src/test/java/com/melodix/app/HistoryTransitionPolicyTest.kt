package com.melodix.app

import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryTransitionPolicyTest {
    @Test fun initialPlaylistReplacementIsNotRecordedAgain() {
        assertFalse(HistoryTransitionPolicy.shouldRecord(Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED))
    }

    @Test fun automaticQueueAdvanceIsRecorded() {
        assertTrue(HistoryTransitionPolicy.shouldRecord(Player.MEDIA_ITEM_TRANSITION_REASON_AUTO))
    }

    @Test fun explicitQueueSeekIsRecorded() {
        assertTrue(HistoryTransitionPolicy.shouldRecord(Player.MEDIA_ITEM_TRANSITION_REASON_SEEK))
    }

    @Test fun repeatTransitionIsRecorded() {
        assertTrue(HistoryTransitionPolicy.shouldRecord(Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT))
    }

    @Test fun unknownTransitionReasonsAreIgnored() {
        assertFalse(HistoryTransitionPolicy.shouldRecord(-1))
    }
}
