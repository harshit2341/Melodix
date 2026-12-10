package com.melodix.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntroLaunchPolicyTest {
    @Test fun playsWhenResourceExistsAndHasNotStarted() {
        assertTrue(IntroLaunchPolicy.shouldPlay(hasStartedInThisActivity = false, resourceAvailable = true))
    }

    @Test fun skipsWhenResourceIsMissing() {
        assertFalse(IntroLaunchPolicy.shouldPlay(hasStartedInThisActivity = false, resourceAvailable = false))
    }

    @Test fun doesNotReplayAfterActivityStateWasSaved() {
        assertFalse(IntroLaunchPolicy.shouldPlay(hasStartedInThisActivity = true, resourceAvailable = true))
    }

    @Test fun missingResourceAndStartedStateStillSkips() {
        assertFalse(IntroLaunchPolicy.shouldPlay(hasStartedInThisActivity = true, resourceAvailable = false))
    }
}
