package com.melodix.app

/** Safe aggregate values for the listening-history header. */
object HistoryStatsPolicy {
    fun totalPlays(counts: Iterable<Int>): Long = counts.fold(0L) { total, count ->
        total + count.coerceAtLeast(0).toLong()
    }
}
