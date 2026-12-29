package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.data.withScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DrawerStyleKeyTest {

    private val prefs = LauncherPrefs(drawer = DrawerPrefs(drawerBgOpacity = 0f, drawerBgBlur = 0))

    // Blur alone moving restyles the drawer, opacity held (#628).
    @Test
    fun blurOnlyChangeIsNewStyle() {
        var last = DrawerStyleKey.of(prefs, 1f)
        for (blur in listOf(100, 50, 0)) {
            val next = DrawerStyleKey.of(prefs.withDrawer { copy(drawerBgBlur = blur) }, 1f)
            assertNotEquals("blur $blur", last, next)
            last = next
        }
    }

    @Test
    fun opacityOnlyChangeIsNewStyle() {
        assertNotEquals(
            DrawerStyleKey.of(prefs.withDrawer { copy(drawerBgBlur = 50) }, 1f),
            DrawerStyleKey.of(prefs.withDrawer { copy(drawerBgBlur = 50, drawerBgOpacity = 0.5f) }, 1f)
        )
    }

    @Test
    fun samePrefsSameStyle() {
        val blurred = prefs.withDrawer { copy(drawerBgBlur = 40) }
        assertEquals(DrawerStyleKey.of(blurred, 1f), DrawerStyleKey.of(blurred.copy(), 1f))
    }

    // Nebula: each of its own settings the style pass draws from.
    @Test
    fun eachNebulaSettingIsNewStyle() {
        // The effect between tabs goes and comes with Disable animations.
        assertNewStyle("animations") { it.withScreen { copy(disableAnimations = !it.screen.disableAnimations) } }
        assertNewStyle("index button") { it.withDrawer {
            copy(drawerIndexButton = other(it.drawer.drawerIndexButton))
        } }
        assertNewStyle("search field") { it.withDrawer { copy(drawerSearchShow = other(it.drawer.drawerSearchShow)) } }
        // The Sort button may be one of the search bar's.
        assertNewStyle("sort button") { it.withDrawer { copy(drawerSortButtons = !it.drawer.drawerSortButtons) } }
        val sortInBar = DrawerExtras(sortSide = DrawerSortSide.BAR_END).encode()
        assertNewStyle("sort button's place") { it.withDrawer { copy(drawerExtras = sortInBar) } }
        assertNewStyle("letters") { it.withDrawer { copy(drawerScrollStyle = other(it.drawer.drawerScrollStyle)) } }
        assertNewStyle("letters' side") { it.withDrawer { copy(drawerScrollSide = other(it.drawer.drawerScrollSide)) } }
        assertNewStyle("letters' color") { it.withDrawer { copy(drawerAlphabetColor = "#FF123456") } }
        assertNewStyle("letters' height") { it.withDrawer {
            copy(drawerAlphabetHeight = it.drawer.drawerAlphabetHeight / 2)
        } }
        assertNewStyle("letters' width") { it.withDrawer {
            copy(drawerAlphabetWidth = it.drawer.drawerAlphabetWidth + 8)
        } }
        assertNewStyle("letters hidden") { it.withDrawer {
            copy(drawerAlphabetAutoHide = !it.drawer.drawerAlphabetAutoHide)
        } }
        assertNewStyle("letters' haptic") { it.withDrawer {
            copy(drawerAlphabetHaptic = !it.drawer.drawerAlphabetHaptic)
        } }
        assertNewStyle("letters' bubble") { it.withDrawer {
            copy(drawerAlphabetBubble = !it.drawer.drawerAlphabetBubble)
        } }
        assertNewStyle("letter headings") { DrawerLetters.with(it) { copy(grouped = true) } }
        assertNewStyle("letter headings' size") { DrawerLetters.with(it) { copy(headingSp = headingSp + 1) } }
        assertNewStyle("other tabs' order") { DrawerTabOrder.with(it) { copy(own = true) } }
        val follows = DrawerExtras(drawerScreenCorners = true).encode()
        assertNewStyle("corners") { it.withDrawer { copy(drawerExtras = follows) } }
        val pageTabs = DrawerExtras(drawerPagesSwipeTabs = true).encode()
        assertNewStyle("swipe between tabs in pages") { it.withDrawer { copy(drawerExtras = pageTabs) } }
        val atBottom = DrawerExtras(grow = DrawerGrow.BOTTOM).encode()
        assertNewStyle("position of the apps") { it.withDrawer { copy(drawerExtras = atBottom) } }
        assertNewStyle("home effect") { it.withHome { copy(scrollEffect = other(it.home.scrollEffect)) } }
    }

    private inline fun <reified T : Enum<T>> other(now: T): T = enumValues<T>().first { it != now }

    private fun assertNewStyle(what: String, change: (LauncherPrefs) -> LauncherPrefs) {
        assertNotEquals(what, DrawerStyleKey.of(prefs, 1f), DrawerStyleKey.of(change(prefs), 1f))
    }
}
