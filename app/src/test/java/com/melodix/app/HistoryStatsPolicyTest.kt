package com.melodix.app

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryStatsPolicyTest {
    @Test fun sumsPlayCounts() { assertEquals(9L, HistoryStatsPolicy.totalPlays(listOf(2, 3, 4))) }
    @Test fun ignoresNegativeCorruptCounts() { assertEquals(5L, HistoryStatsPolicy.totalPlays(listOf(5, -8))) }
    @Test fun usesLongForLargeTotals() {
        assertEquals(4_294_967_294L, HistoryStatsPolicy.totalPlays(listOf(Int.MAX_VALUE, Int.MAX_VALUE)))
    }
    @Test fun emptyHistoryHasZeroPlays() { assertEquals(0L, HistoryStatsPolicy.totalPlays(emptyList())) }
}
