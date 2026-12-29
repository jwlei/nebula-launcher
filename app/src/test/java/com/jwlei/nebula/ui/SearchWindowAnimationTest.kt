package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchWindowAnimationTest {

    @Test
    fun itFadesUntilAskedToGrow() {
        assertEquals(SearchWindowAnimation.FADE, SearchWindowAnimation.of(LauncherPrefs()))
        // Settings kept before there was a choice.
        assertEquals(SearchWindowAnimation.FADE, read("""{"desktop":{"radius":12}}"""))
    }

    @Test
    fun theChoiceIsKeptBesideTheBarsSettings() {
        val before = SearchBarConfig(desktop = DesktopSearchBarConfig(radius = 12)).encode()
        val after = with(before, SearchWindowAnimation.BAR)
        assertEquals(SearchWindowAnimation.BAR, read(after))
        assertEquals(12, SearchBarConfig.decode(after).desktop.radius)
        assertEquals(before, with(after, SearchWindowAnimation.FADE))
    }

    // A backup from a build with one more way of it keeps the rest.
    @Test
    fun aNameNotKnownHereIsTheFade() {
        val config = """{"desktop":{"radius":12},"windowAnimation":"SPIN"}"""
        assertEquals(SearchWindowAnimation.FADE, read(config))
        assertEquals(12, SearchBarConfig.decode(config).desktop.radius)
    }

    private fun with(config: String, animation: SearchWindowAnimation) =
        SearchBarConfig.decode(config).copy(windowAnimation = animation).encode()

    private fun read(config: String) =
        SearchWindowAnimation.of(LauncherPrefs(search = SearchPrefs(searchBarConfig = config)))
}
