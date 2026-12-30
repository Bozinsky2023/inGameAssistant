package io.github.bozinsky2023.ingameassistant.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryTest {
    @Test fun barIs15By180DpAtTwoThirdsOfTheHeightFromTheBottom() {
        // 1080x2400 at density 3: 45x540 px, centred at one third from the top.
        assertEquals(Box(0, 530, 45, 1070), BarGeometry.barBounds(1080, 2400, 3f))
    }

    @Test fun barInLandscapeStaysOnTheLeftSide() {
        assertEquals(Box(0, 90, 45, 630), BarGeometry.barBounds(2400, 1080, 3f))
    }

    @Test fun barIsAlwaysFullyOnScreen() {
        assertEquals(Box(0, 0, 45, 540), BarGeometry.barBounds(2000, 720, 3f))
        assertEquals(Box(0, 0, 45, 400), BarGeometry.barBounds(2000, 400, 3f))
    }

    @Test fun floatingWindowFitsInsideTheScreen() {
        for ((w, h) in listOf(1080 to 2400, 2400 to 1080, 1800 to 2000)) {
            val b = BarGeometry.floatingBounds(w, h)
            assertTrue("$b in ${w}x$h", b.left > 0 && b.top > 0 && b.right < w && b.bottom < h)
            assertTrue("portrait window: $b", b.height > b.width)
        }
    }
}

class SwipeDetectorTest {
    @Test fun lightSwipeTowardsTheCentreOpens() {
        val d = SwipeDetector(30f)
        d.down(5f, 100f)
        assertFalse(d.move(20f, 102f))
        assertTrue(d.move(36f, 105f))
    }

    @Test fun opensOnlyOncePerGesture() {
        val d = SwipeDetector(30f)
        d.down(0f, 0f)
        assertTrue(d.move(40f, 0f))
        assertFalse(d.move(80f, 0f))
        assertFalse(d.up(80f, 0f))
    }

    @Test fun tapOpens() {
        val d = SwipeDetector(30f)
        d.down(5f, 100f)
        assertTrue(d.up(6f, 101f))
    }

    @Test fun verticalDragDoesNotOpen() {
        val d = SwipeDetector(30f)
        d.down(5f, 100f)
        assertFalse(d.move(8f, 200f))
        assertFalse(d.up(8f, 200f))
    }

    @Test fun moveWithoutDownIsIgnored() {
        val d = SwipeDetector(30f)
        assertFalse(d.move(200f, 0f))
        assertFalse(d.up(200f, 0f))
    }
}
