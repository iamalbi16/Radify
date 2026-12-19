// SPDX-License-Identifier: GPL-3.0
package com.dd3boh.outertune.ui.screens

import com.dd3boh.outertune.ui.utils.PanelMode
import com.dd3boh.outertune.ui.utils.peakMode
import org.junit.Test
import org.junit.Assert.*
import java.io.File

class CompactHomeTest {
    @Test fun peakNeverChangesResolution() {
        val standard = PanelMode(1, 1080, 2400, 60f)
        val fast = standard.copy(id = 2, hz = 120f)
        val wrong = standard.copy(id = 3, width = 720, hz = 144f)
        val invalid = standard.copy(id = 4, hz = Float.NaN)
        assertEquals(fast, peakMode(listOf(standard, fast, invalid, wrong), standard))
        assertEquals(fast, peakMode(listOf(standard, fast), fast))
        assertNull(peakMode(listOf(standard, wrong), standard))
        assertNull(peakMode(emptyList(), standard))
        assertNull(peakMode(listOf(standard, standard.copy(hz = 59.94f)), standard))
        assertNull(peakMode(listOf(standard, standard.copy(hz = 90f)), fast))
    }

    @Test fun recommendationSlotsRemainAttachedToTheirSource() {
        val first = listOf("a", "b", "c", "d", "e", "f", "g")
        val extras = listOf("c", "h", "h", "i")
        val cards = homeCards(first, extras)
        assertEquals(listOf("a","b","c","h","d","e","f","i","g"), cards.map { it.id })
        assertEquals(listOf(1,3), cards.filter { it.unheard }.map { it.slot })
        for (n in 0..20) for (m in 0..20) {
            val p = (0 until n).map { "p$it" }
            val u = (0 until m).map { if (it % 3 == 0) "p$it" else "u$it" }
            val result = homeCards(p, u)
            assertEquals((p + u).toSet().size, result.size)
            assertEquals(result.size, result.distinctBy { it.id }.size)
            for (card in result) assertEquals(card.id, (if (card.unheard) u else p)[card.slot])
        }
    }

    @Test fun duplicatePrimaryAndUnheardTracksKeepTheFirstSourceSlot() {
        val primary = listOf("a", "a", "b", "c", "a", "d")
        val unheard = listOf("c", "x", "x", "b", "z")
        assertEquals(
            listOf(
                HomeCard("a", 0, false), HomeCard("b", 2, false), HomeCard("c", 3, false),
                HomeCard("x", 1, true), HomeCard("d", 5, false), HomeCard("z", 4, true),
            ),
            homeCards(primary, unheard),
        )
        // With the primary source off, the first occurrence in discovery wins.
        assertEquals(listOf(0, 1, 3, 4), homeCards(emptyList(), unheard).map { it.slot })
    }

    @Test fun compactSettingsKeepTheirSavedKeysAndDefaults() {
        val root = File("src/main/java/com/dd3boh/outertune")
        val keys = File(root, "constants/PreferenceKeys.kt").readText()
        val settings = File(root, "ui/screens/settings/fragments/AppearanceFrag.kt").readText()
        val player = File(root, "ui/player/MiniPlayer.kt").readText()
        val activity = File(root, "MainActivity.kt").readText()
        for ((key, stored, default) in listOf(
            Triple("MaximumRefreshKey", "maximumRefresh", true),
            Triple("LargerControlsKey", "largerControls", false),
            Triple("MiniProgressKey", "miniProgress", true),
            Triple("BoldProgressKey", "boldProgress", false),
        )) {
            assertTrue(key, "val $key = booleanPreferencesKey(\"$stored\")" in keys)
            val read = "rememberPreference($key, defaultValue = $default)"
            assertTrue(key, read in settings)
            assertTrue(key, read in (if (key == "MiniProgressKey") player else activity))
        }
    }

    @Test fun homeLeavesRecommendationsClearAboveTheMiniPlayer() {
        val root = File("src/main/java/com/dd3boh/outertune")
        val home = File(root, "ui/screens/HomeScreen.kt").readText()
        val model = File(root, "viewmodels/HomeViewModel.kt").readText()
        assertFalse("HideOnScrollFAB(" in home)
        assertFalse("home_play_at_random" in home)
        assertFalse("Icons.Rounded.Casino" in home)
        assertFalse("allLocalItems" in model || "allYtItems" in model)
        assertTrue("LazyColumnScrollbar(" in home)
        assertTrue("R.string.home_recommended" in home)
    }

    @Test fun homeDestinationsAndSettingsStayReachable() {
        val root = File("src/main/java/com/dd3boh/outertune")
        val home = File(root,"ui/screens/HomeScreen.kt").readText()
        val settings = File(root,"ui/screens/settings/SettingsScreen.kt").readText()
        val appearance = File(root,"ui/screens/settings/fragments/AppearanceFrag.kt").readText()
        val activity = File(root,"MainActivity.kt").readText()
        assertFalse(home.contains("NavigationTile("))
        assertFalse(home.contains("ChipsRow("))
        assertFalse(home.contains("item(key = \"chips\""))
        assertFalse(home.contains("viewModel.toggleChip("))
        assertTrue(home.indexOf("R.string.home_most_played") in 0 until home.lastIndexOf("R.string.home_recommended"))
        for (route in listOf("history","stats","account","settings/local")) {
            assertTrue(settings.contains("navigate(\"$route\")"))
        }
        assertTrue(settings.contains("TogetherSheet("))
        for (pref in listOf("MaximumRefreshKey","LargerControlsKey","BoldProgressKey","SlimNavBarKey","MiniProgressKey")) {
            assertTrue(appearance.contains("rememberPreference($pref,"))
            assertTrue((activity + File(root,"ui/player/MiniPlayer.kt").readText()).contains("rememberPreference($pref,"))
        }
    }
}
