package io.github.bozinsky2023.ingameassistant.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppListsTest {
    private fun open(pkg: String, time: Long) = UsageEvent(pkg, "Main", UsageEvent.RESUMED, time)

    @Test fun recentsAreNewestFirstWithoutRepeatsOrExcludedApps() {
        val events = listOf(
            open("a", 1), open("b", 2), open("game", 3), open("a", 4), open("service", 5),
            UsageEvent("c", "Main", UsageEvent.PAUSED, 6),
        )
        assertEquals(
            listOf("a", "b"),
            AppLists.recents(events, exclude = setOf("game"), launchable = setOf("a", "b", "c", "game"), limit = 8),
        )
    }

    @Test fun recentsAreLimited() {
        val events = (1L..20L).map { open("p$it", it) }
        val all = events.map { it.packageName }.toSet()
        assertEquals(listOf("p20", "p19", "p18"), AppLists.recents(events, emptySet(), all, 3))
    }

    @Test fun favouritesKeepTheOrderInWhichTheyWereAdded() {
        var list = emptyList<String>()
        for (p in listOf("z", "a", "m")) list = AppLists.toggle(list, p)
        assertEquals(listOf("z", "a", "m"), list)
        assertEquals(listOf("z", "m"), AppLists.toggle(list, "a"))
    }

    @Test fun uninstalledFavouriteDisappears() {
        assertEquals(listOf("z", "m"), AppLists.installedOnly(listOf("z", "a", "m"), setOf("m", "z")))
    }
}

class LaunchSpecTest {
    @Test fun standardFreeformForMostBrands() {
        for (m in listOf("samsung", "Google", "HONOR", "OnePlus", "Xiaomi", "")) {
            assertEquals(LaunchSpec(5, true, emptyList()), LaunchSpec.forManufacturer(m))
        }
    }

    @Test fun nothingUsesItsOwnPopUpView() {
        for (m in listOf("Nothing", "NOTHING", "nothing")) {
            assertEquals(LaunchSpec(102, false, emptyList()), LaunchSpec.forManufacturer(m))
        }
    }

    @Test fun vivoUsesItsOwnSmallWindow() {
        for (m in listOf("vivo", "VIVO", "iQOO")) {
            val s = LaunchSpec.forManufacturer(m)
            assertEquals(106, s.windowingMode)
            assertTrue(!s.useBounds && "vivo_small_window" in s.booleanExtras && "is_vivo_freeform" in s.booleanExtras)
        }
    }
}
