package com.melodix.app

/** Small, deterministic rule for deciding whether this Activity should show its launch video. */
internal object IntroLaunchPolicy {
    fun shouldPlay(hasFinishedInThisActivity: Boolean, resourceAvailable: Boolean): Boolean =
        resourceAvailable && !hasFinishedInThisActivity
}
