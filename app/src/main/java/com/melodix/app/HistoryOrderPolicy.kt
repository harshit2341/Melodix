package com.melodix.app

/** Deterministic newest-first ordering for listening history. */
object HistoryOrderPolicy {
    fun <T> newestFirst(items: List<T>, timestamp: (T) -> Long): List<T> =
        items.withIndex().sortedWith(compareByDescending<IndexedValue<T>> { timestamp(it.value) }.thenBy { it.index })
            .map { it.value }
}
