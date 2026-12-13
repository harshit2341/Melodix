package com.melodix.app

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryOrderPolicyTest {
    private data class Entry(val id: String, val time: Long)

    @Test fun newestEntriesComeFirst() {
        val input = listOf(Entry("old", 1), Entry("new", 3), Entry("middle", 2))
        assertEquals(listOf("new", "middle", "old"), HistoryOrderPolicy.newestFirst(input) { it.time }.map { it.id })
    }

    @Test fun equalTimestampsKeepOriginalOrder() {
        val input = listOf(Entry("first", 2), Entry("second", 2))
        assertEquals(listOf("first", "second"), HistoryOrderPolicy.newestFirst(input) { it.time }.map { it.id })
    }

    @Test fun emptyInputStaysEmpty() {
        assertEquals(emptyList<Entry>(), HistoryOrderPolicy.newestFirst(emptyList<Entry>()) { it.time })
    }
}
