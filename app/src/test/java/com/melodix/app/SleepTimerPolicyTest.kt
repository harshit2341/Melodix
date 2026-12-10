package com.melodix.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SleepTimerPolicyTest {
    @Test fun convertsAllowedMinutesToMilliseconds() {
        assertEquals(900_000L, SleepTimerPolicy.delayMillis(15))
    }
    @Test fun supportsAllDisplayedTimerDurations() {
        assertEquals(listOf(15, 30, 45, 60, 90), SleepTimerPolicy.allowedMinutes)
    }
    @Test fun rejectsZeroAndNegativeDurations() {
        assertNull(SleepTimerPolicy.delayMillis(0))
        assertNull(SleepTimerPolicy.delayMillis(-5))
    }
    @Test fun rejectsUnlistedDurations() {
        assertNull(SleepTimerPolicy.delayMillis(17))
    }
    @Test fun convertsMaximumAllowedDurationExactly() {
        assertEquals(5_400_000L, SleepTimerPolicy.delayMillis(90))
    }
    @Test fun rejectsValuesAboveMaximum() {
        assertNull(SleepTimerPolicy.delayMillis(91))
    }
}
