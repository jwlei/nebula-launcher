package com.jwlei.nebula.data

import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.StyleGestures
import org.junit.Assert.assertEquals
import org.junit.Test

// Jump to page opens the page it was made for, whatever its number becomes.
// Pages are counted from 0 here, as they are stored.
class PageTargetsTest {

    private fun jump(page: Int) = ActionShortcut.encode(GestureAction.JUMP_TO_PAGE, "$page")

    private fun icon(id: String, page: Int, label: String = "Page ${page + 1}") =
        LauncherItem(id = id, itemType = ItemType.SHORTCUT, intentUri = jump(page), label = label)

    private fun targets(pages: Int, moved: (String, Int) -> Int) = PageTargets(pages, { "Page ${it + 1}" }, moved)

    private fun moving(from: Int, to: Int) = targets(PAGES) { _, page -> PageNumbers.afterMove(page, from, to) }

    private fun binding(page: Int) = GestureBinding(GestureAction.JUMP_TO_PAGE, "$page", "Page ${page + 1}")

    private fun swipe(page: Int) = setOf(GestureDefaults.encode(Gesture.PINCH_OUT, binding(page)))

    private fun menu(page: Int) = ShortcutMenu().adding(jump(page), "Page ${page + 1}")

    private fun LauncherModel.opens() = items.map { it.intentUri }

    @Test
    fun anIconFollowsItsPageAndIsNamedAfterItsNumber() {
        val model = LauncherModel(items = listOf(icon("a", 2), icon("b", 0), icon("c", 3)), pageCount = PAGES)
        val after = moving(from = 2, to = 0).on(model)
        assertEquals(listOf(jump(0), jump(1), jump(3)), after.opens())
        assertEquals(listOf("Page 1", "Page 2", "Page 4"), after.items.map { it.label })
    }

    @Test
    fun soDoAnIconsGestures() {
        val item = LauncherItem(id = "a", itemType = ItemType.APP, label = "App")
            .withGesture(IconGesture.UP, jump(2), "Page 3")
            .withGesture(IconGesture.DOUBLE_TAP, "p/c@0", "Page 3")
        val after = moving(from = 2, to = 0).on(LauncherModel(items = listOf(item))).items.single()
        assertEquals(item.withGesture(IconGesture.UP, jump(0), "Page 1"), after)
    }

    @Test
    fun aNameGivenByHandStaysAndSoDoesATargetPastTheLastPage() {
        val model = LauncherModel(items = listOf(icon("a", 2, "Photos"), icon("b", 7)))
        val after = targets(PAGES) { _, page -> page + 1 }.on(model)
        assertEquals(listOf(icon("a", 3, "Photos"), icon("b", 7)), after.items)
    }

    @Test
    fun theSettingsFollowTooAndAnythingElseStaysAsStored() {
        val dock = DrawerDock().withGesture("app:0/p/c", IconGesture.LEFT, jump(2), "Page 3")
        val prefs = LauncherPrefs(
            gestures = GesturePrefs(
                gestureBindings = swipe(2) + "SWIPE_UP:OPEN_DRAWER",
                homeButtonAction = GestureDefaults.encodeBinding(binding(1))
            ),
            drawer = DrawerPrefs(
                drawerExtras = DrawerExtras(dock = dock).encode()
            ),
            privacy = PrivacyPrefs(shortcutMenus = ShortcutMenus().with(0, "p", menu(2)).encode())
        )
        val after = moving(from = 2, to = 0).settings(prefs, LauncherMode.GRID)
        assertEquals(menu(0), ShortcutMenus.of(after).of(0, "p"))
        assertEquals(swipe(0) + "SWIPE_UP:OPEN_DRAWER", after.gestures.gestureBindings)
        assertEquals(GestureDefaults.encodeBinding(binding(2)), after.gestures.homeButtonAction)
        assertEquals(
            DockGesture(jump(0), "Page 1"),
            DrawerExtras.decode(after.drawer.drawerExtras).dock.gestureOf("app:0/p/c", IconGesture.LEFT)
        )
        val plain = LauncherPrefs()
        assertEquals(plain, moving(from = 2, to = 0).settings(plain, LauncherMode.GRID))
    }

    // The A-Z list's pages are not the grid's: with gestures of its own on,
    // the ones the styles share are not moved by them.
    @Test
    fun aStylesOwnGesturesFollowItsPagesAlone() {
        val home = GestureDefaults.encodeBinding(binding(2))
        val shared = LauncherPrefs(gestures = GesturePrefs(gestureBindings = swipe(2), homeButtonAction = home))
        val own = StyleGestures.withHome(
            StyleGestures.withOwn(shared, LauncherMode.LIST, own = true), LauncherMode.LIST, binding(2)
        )
        val list = moving(from = 2, to = 0).settings(own, LauncherMode.LIST)
        assertEquals(shared, list.withHome { copy(homeScreens = shared.home.homeScreens) })
        assertEquals(binding(0), StyleGestures.bindings(list, LauncherMode.LIST)[Gesture.PINCH_OUT])
        assertEquals(binding(0), StyleGestures.home(list, LauncherMode.LIST))

        val grid = moving(from = 2, to = 0).settings(own, LauncherMode.GRID)
        assertEquals(swipe(0), grid.gestures.gestureBindings)
        assertEquals(HomeScreens.of(own), HomeScreens.of(grid))
    }

    @Test
    fun undoOfAPageRemovedPutsEachJumpBackOnItsPage() {
        fun app(id: String, page: Int) = LauncherItem(id = id, itemType = ItemType.APP, page = page)
        // On the page that goes, one that jumps past it.
        val onIt = icon("on it", 3).copy(page = 1)
        val model = LauncherModel(
            items = listOf(app("x", 0), icon("to it", 1), icon("to the next", 2), app("z", 3), onIt), pageCount = PAGES
        )
        val (without, removed) = PageRemoval.removed(model, 1)!!
        val after = targets(PAGES, removed::gone).on(without)
        assertEquals(listOf(null, jump(1), jump(1), null), after.opens())

        val back = PageRemoval.restored(after, removed) { targets(PAGES, removed::back).on(it) }
        assertEquals(model.items.sortedBy { it.id }, back.items.sortedBy { it.id })
    }

    private companion object {
        const val PAGES = 4
    }
}
