package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withHome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DrawerStyleKeyTest {

    private val prefs = LauncherPrefs(drawerBgOpacity = 0f, drawerBgBlur = 0)

    // Blur alone moving restyles the drawer, opacity held (#628).
    @Test
    fun blurOnlyChangeIsNewStyle() {
        var last = DrawerStyleKey.of(prefs, 1f)
        for (blur in listOf(100, 50, 0)) {
            val next = DrawerStyleKey.of(prefs.copy(drawerBgBlur = blur), 1f)
            assertNotEquals("blur $blur", last, next)
            last = next
        }
    }

    @Test
    fun opacityOnlyChangeIsNewStyle() {
        assertNotEquals(
            DrawerStyleKey.of(prefs.copy(drawerBgBlur = 50), 1f),
            DrawerStyleKey.of(prefs.copy(drawerBgBlur = 50, drawerBgOpacity = 0.5f), 1f)
        )
    }

    @Test
    fun samePrefsSameStyle() {
        val blurred = prefs.copy(drawerBgBlur = 40)
        assertEquals(DrawerStyleKey.of(blurred, 1f), DrawerStyleKey.of(blurred.copy(), 1f))
    }

    // Nebula: each of its own settings the style pass draws from.
    @Test
    fun eachNebulaSettingIsNewStyle() {
        // The effect between tabs goes and comes with Disable animations.
        assertNewStyle("animations") { it.copy(disableAnimations = !it.disableAnimations) }
        assertNewStyle("index button") { it.copy(drawerIndexButton = other(it.drawerIndexButton)) }
        assertNewStyle("search field") { it.copy(drawerSearchShow = other(it.drawerSearchShow)) }
        // The Sort button may be one of the search bar's.
        assertNewStyle("sort button") { it.copy(drawerSortButtons = !it.drawerSortButtons) }
        val sortInBar = DrawerExtras(sortSide = DrawerSortSide.BAR_END).encode()
        assertNewStyle("sort button's place") { it.copy(drawerExtras = sortInBar) }
        assertNewStyle("letters") { it.copy(drawerScrollStyle = other(it.drawerScrollStyle)) }
        assertNewStyle("letters' side") { it.copy(drawerScrollSide = other(it.drawerScrollSide)) }
        assertNewStyle("letters' color") { it.copy(drawerAlphabetColor = "#FF123456") }
        assertNewStyle("letters' height") { it.copy(drawerAlphabetHeight = it.drawerAlphabetHeight / 2) }
        assertNewStyle("letters' width") { it.copy(drawerAlphabetWidth = it.drawerAlphabetWidth + 8) }
        assertNewStyle("letters hidden") { it.copy(drawerAlphabetAutoHide = !it.drawerAlphabetAutoHide) }
        assertNewStyle("letters' haptic") { it.copy(drawerAlphabetHaptic = !it.drawerAlphabetHaptic) }
        assertNewStyle("letters' bubble") { it.copy(drawerAlphabetBubble = !it.drawerAlphabetBubble) }
        assertNewStyle("letter headings") { DrawerLetters.with(it) { copy(grouped = true) } }
        assertNewStyle("letter headings' size") { DrawerLetters.with(it) { copy(headingSp = headingSp + 1) } }
        assertNewStyle("other tabs' order") { DrawerTabOrder.with(it) { copy(own = true) } }
        val follows = DrawerExtras(drawerScreenCorners = true).encode()
        assertNewStyle("corners") { it.copy(drawerExtras = follows) }
        val pageTabs = DrawerExtras(drawerPagesSwipeTabs = true).encode()
        assertNewStyle("swipe between tabs in pages") { it.copy(drawerExtras = pageTabs) }
        val atBottom = DrawerExtras(grow = DrawerGrow.BOTTOM).encode()
        assertNewStyle("position of the apps") { it.copy(drawerExtras = atBottom) }
        assertNewStyle("home effect") { it.withHome { copy(scrollEffect = other(it.home.scrollEffect)) } }
    }

    private inline fun <reified T : Enum<T>> other(now: T): T = enumValues<T>().first { it != now }

    private fun assertNewStyle(what: String, change: (LauncherPrefs) -> LauncherPrefs) {
        assertNotEquals(what, DrawerStyleKey.of(prefs, 1f), DrawerStyleKey.of(change(prefs), 1f))
    }
}
