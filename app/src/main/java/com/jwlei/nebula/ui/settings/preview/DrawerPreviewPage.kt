package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerLetters
import com.jwlei.nebula.ui.DrawerSearchRow
import com.jwlei.nebula.ui.DrawerAppsRoom
import com.jwlei.nebula.ui.DrawerBarPlacement
import com.jwlei.nebula.ui.DrawerSortPlace
import com.jwlei.nebula.ui.DrawerStack
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: what the drawer's preview shows beside its apps, in the order they
// get the room a page has for it: the first ones first.
internal enum class DrawerPart {
    SEARCH, TABS, HEADINGS, SORT,

    // A line of apps more than the least it shows.
    MORE_APPS,

    // Only where it is what the page or the row being changed is about.
    DOCK, FAVORITES,

    // No part of its own: the bars, while they are put in order.
    ORDER
}

// Nebula: which part of the drawer its preview is about: the page's own (the
// Drawer search bar's, the Drawer dock's, the Tab bar's), or the one a row changed last. A
// row every part shows (a colour, the icons' size) leaves it where it is.
// Pure, for tests.
internal class DrawerPreviewPage {

    // The page the preview is on, set before each bind; 0 for none (a colour
    // sheet's frame).
    var page = 0
        set(value) {
            if (field != value) last = null
            field = value
        }

    var about: DrawerPart? = null
        private set
    private var last: LauncherPrefs? = null

    private val own: DrawerPart?
        get() = when (page) {
            R.string.drawer_search_bar -> DrawerPart.SEARCH
            R.string.drawer_dock -> DrawerPart.DOCK
            com.jwlei.nebula.ui.settings.TabBarPage.TITLE -> DrawerPart.TABS
            else -> null
        }

    fun follow(prefs: LauncherPrefs) {
        val before = last
        last = prefs
        val changed = if (before == null) emptyList() else groups.filter { (_, of) -> of(before) != of(prefs) }
        about = when {
            before == null -> own
            changed.isEmpty() -> about
            // One drop may move two bars.
            reordered(before, prefs) -> DrawerPart.ORDER
            // Several at once is no row's change: the stored settings coming
            // in after the defaults Settings opens with, or a reset.
            else -> changed.singleOrNull()?.first ?: own
        }
    }

    // The parts that show whatever room they take.
    fun needed(prefs: LauncherPrefs): Set<DrawerPart> = when (val part = about) {
        null -> emptySet()
        // The line under a letter's first apps needs apps on both its sides.
        DrawerPart.HEADINGS -> if (DrawerLetters.of(prefs).line && prefs.drawer.drawerSort.ranks) {
            setOf(part, DrawerPart.MORE_APPS)
        } else {
            setOf(part)
        }
        // By the search bar, in the tabs' row, or a strip of its own without
        // either (DrawerSortPlace).
        DrawerPart.SORT -> {
            val bySearch = DrawerSortPlace.of(prefs, hasTabs = false).searchRow
            setOf(part, if (bySearch) DrawerPart.SEARCH else DrawerPart.TABS)
        }
        DrawerPart.ORDER -> setOf(DrawerPart.SEARCH, DrawerPart.TABS, DrawerPart.DOCK)
        // A bar at the bottom is over the dock or under it.
        DrawerPart.SEARCH -> if (DrawerBarPlacement.of(prefs).atBottom) setOf(part, DrawerPart.DOCK) else setOf(part)
        else -> setOf(part)
    }

    companion object {
        // The apps' room at the tab bar's end, which is seen against it.
        private fun roomByTabs(prefs: LauncherPrefs): Int =
            if (DrawerSearchRow.tabsAtBottom(prefs)) DrawerAppsRoom.bottom(prefs) else prefs.drawer.drawerPaddingV

        // Not one turned on or off, which may stand elsewhere then.
        private fun reordered(before: LauncherPrefs, now: LauncherPrefs): Boolean =
            DrawerStack.of(before) != DrawerStack.of(now) &&
                DrawerStack.shown(before).toSet() == DrawerStack.shown(now).toSet()

        private val groups = listOf<Pair<DrawerPart, (LauncherPrefs) -> List<Any?>>>(
            DrawerPart.SEARCH to {
                listOf(
                    SearchBarConfig.decode(it.search.searchBarConfig).drawer, it.drawer.drawerActionButtons,
                    it.drawer.drawerSearchShow
                )
            },
            DrawerPart.TABS to {
                listOf(
                    it.drawer.drawerTabBar, it.drawer.drawerTabStyle, it.drawer.drawerTabContent,
                    it.drawer.drawerTabAlign, it.drawer.drawerTabGap, roomByTabs(it),
                    it.drawer.drawerWorkTab, DrawerExtras.of(it).bars, it.drawer.drawerDefaultTab,
                    it.drawer.drawerHideAllTab,
                    DrawerExtras.of(it).tabFit
                )
            },
            DrawerPart.HEADINGS to { prefs ->
                DrawerLetters.of(prefs).let { listOf(it.grouped, it.first, it.line, it.headingSp) }
            },
            DrawerPart.SORT to { listOf(it.drawer.drawerSortButtons, DrawerExtras.of(it).sortSide) },
            // Its style with it: its room, corner and shadow are kept there.
            DrawerPart.DOCK to {
                listOf(DrawerExtras.of(it).dock, SurfaceSpacing.of(it, SurfaceId.DRAWER_DOCK))
            },
            DrawerPart.FAVORITES to {
                listOf(it.drawer.drawerFrequentRow, DrawerExtras.of(it).topRow, DrawerExtras.of(it).drawerTopRows)
            }
        )

        // What shows of the parts there are (tall: how tall each is), in the
        // room left beside the apps.
        fun shown(tall: Map<DrawerPart, Int>, needed: Set<DrawerPart>, room: Int): Set<DrawerPart> {
            val shown = needed.filterTo(mutableSetOf()) { it in tall }
            var left = room - shown.sumOf(tall::getValue)
            for (part in DrawerPart.entries - setOf(DrawerPart.DOCK, DrawerPart.FAVORITES) - shown) {
                val height = tall[part]?.takeIf { it <= left } ?: continue
                shown += part
                left -= height
            }
            return shown
        }
    }
}
