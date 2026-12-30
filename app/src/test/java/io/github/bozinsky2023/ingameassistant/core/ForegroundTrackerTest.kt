package io.github.bozinsky2023.ingameassistant.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForegroundTrackerTest {
    private val t = ForegroundTracker(setOf("home"))

    private fun ev(pkg: String, type: Int, time: Long, cls: String = "Main") = UsageEvent(pkg, cls, type, time)

    @Test fun resumedAppIsVisibleAndStoppedAppIsNot() {
        t.apply(listOf(ev("game", UsageEvent.RESUMED, 1)))
        assertEquals("game", t.visibleAmong(setOf("game", "other")))
        t.apply(listOf(ev("game", UsageEvent.PAUSED, 2), ev("game", UsageEvent.STOPPED, 3)))
        assertNull(t.visibleAmong(setOf("game")))
    }

    @Test fun unselectedAppIsIgnored() {
        t.apply(listOf(ev("other", UsageEvent.RESUMED, 1)))
        assertNull(t.visibleAmong(setOf("game")))
    }

    @Test fun gameStaysVisibleUnderAFloatingWindow() {
        t.apply(listOf(
            ev("game", UsageEvent.RESUMED, 1),
            ev("game", UsageEvent.PAUSED, 2),
            ev("chat", UsageEvent.RESUMED, 3),
        ))
        assertTrue(t.isVisible("game"))
    }

    @Test fun switchingActivityInsideTheGameKeepsItVisible() {
        t.apply(listOf(
            ev("game", UsageEvent.RESUMED, 1, "Splash"),
            ev("game", UsageEvent.PAUSED, 2, "Splash"),
            ev("game", UsageEvent.RESUMED, 3, "Play"),
            ev("game", UsageEvent.STOPPED, 4, "Splash"),
        ))
        assertTrue(t.isVisible("game"))
    }

    @Test fun stopOfAnOldInstanceDoesNotHideTheNewOne() {
        t.apply(listOf(
            ev("game", UsageEvent.RESUMED, 1),
            ev("game", UsageEvent.PAUSED, 2),
            ev("game", UsageEvent.RESUMED, 3),
            ev("game", UsageEvent.STOPPED, 4),
            ev("game", UsageEvent.DESTROYED, 5),
        ))
        assertTrue(t.isVisible("game"))
    }

    @Test fun homeHidesAGameThatCrashed() {
        t.apply(listOf(ev("game", UsageEvent.RESUMED, 1), ev("home", UsageEvent.RESUMED, 2)))
        assertFalse(t.isVisible("game"))
    }

    @Test fun rebootClearsEverything() {
        t.apply(listOf(ev("game", UsageEvent.RESUMED, 1), ev("android", UsageEvent.STARTUP, 2)))
        assertFalse(t.isVisible("game"))
    }

    @Test fun repeatedEventsOfTheLastInstantAreSkippedAndNewOnesAreNot() {
        t.apply(listOf(ev("game", UsageEvent.RESUMED, 5)))
        assertEquals(5L, t.lastTime)
        // The next query starts at 5 included: it repeats the first event and adds two at the same instant.
        t.apply(listOf(
            ev("game", UsageEvent.RESUMED, 5),
            ev("game", UsageEvent.PAUSED, 5),
            ev("game", UsageEvent.STOPPED, 5),
        ))
        assertFalse(t.isVisible("game"))
        t.apply(listOf(
            ev("game", UsageEvent.RESUMED, 5),
            ev("game", UsageEvent.PAUSED, 5),
            ev("game", UsageEvent.STOPPED, 5),
        ))
        assertFalse(t.isVisible("game"))
    }

    @Test fun resetAfterClockMovedBackAcceptsOlderEvents() {
        t.apply(listOf(ev("game", UsageEvent.RESUMED, 1000)))
        t.reset()
        assertFalse(t.isVisible("game"))
        assertEquals(0L, t.lastTime)
        t.apply(listOf(ev("game", UsageEvent.RESUMED, 10)))
        assertTrue(t.isVisible("game"))
    }
}
