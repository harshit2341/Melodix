package com.melodix.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntroLaunchPolicyTest {
    @Test fun playsWhenResourceExistsAndHasNotStarted() {
        assertTrue(IntroLaunchPolicy.shouldPlay(hasFinishedInThisActivity = false, resourceAvailable = true))
    }

    @Test fun skipsWhenResourceIsMissing() {
        assertFalse(IntroLaunchPolicy.shouldPlay(hasFinishedInThisActivity = false, resourceAvailable = false))
    }

    @Test fun doesNotReplayAfterIntroWasFinished() {
        assertFalse(IntroLaunchPolicy.shouldPlay(hasFinishedInThisActivity = true, resourceAvailable = true))
    }

    @Test fun missingResourceAndStartedStateStillSkips() {
        assertFalse(IntroLaunchPolicy.shouldPlay(hasFinishedInThisActivity = true, resourceAvailable = false))
    }
}
