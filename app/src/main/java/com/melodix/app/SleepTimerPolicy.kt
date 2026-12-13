package com.melodix.app

/** Keeps sleep-timer choices finite and guards invalid durations. */
internal object SleepTimerPolicy {
    val allowedMinutes = listOf(15, 30, 45, 60, 90)

    fun delayMillis(minutes: Int): Long? =
        minutes.takeIf { it in allowedMinutes }?.times(60_000L)
}
