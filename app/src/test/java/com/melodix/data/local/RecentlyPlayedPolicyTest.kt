package com.melodix.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentlyPlayedPolicyTest {
    @Test fun firstPlayStartsAtOne() {
        assertEquals(1, RecentlyPlayedPolicy.nextPlayCount(null))
    }

    @Test fun repeatedPlayIncrementsCount() {
        assertEquals(8, RecentlyPlayedPolicy.nextPlayCount(7))
    }

    @Test fun negativeStoredCountIsRepaired() {
        assertEquals(1, RecentlyPlayedPolicy.nextPlayCount(-4))
    }

    @Test fun countDoesNotOverflow() {
        assertEquals(Int.MAX_VALUE, RecentlyPlayedPolicy.nextPlayCount(Int.MAX_VALUE))
    }

    @Test fun historyLimitIsOneHundredItems() {
        assertEquals(100, RecentlyPlayedPolicy.MAX_HISTORY_ITEMS)
    }
}
