package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.data.WidgetPrefs
import com.jwlei.nebula.data.withWidgets
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.DrawerSearchBarConfig
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeImportTest {
    private val bars = SearchBarConfig(DesktopSearchBarConfig.FRESH, DrawerSearchBarConfig(enabled = false))
    private val base = LauncherPrefs(
        search = SearchPrefs(searchBarConfig = bars.encode()), widgets = WidgetPrefs(widgetPadding = 12)
    )
    private val phone = LayoutConverter.Phone(
        installed = { pkg, _ -> pkg != "missing" },
        widgetPadding = { 8 }
    )

    private fun convert(vararg rows: Row, prefs: Map<String, String> = emptyMap()): LayoutConverter.Result {
        val contents = BackupContents(mapOf("favorites" to rows.toList()), prefs)
        return LayoutConverter.convert(BackupLayouts.layout(contents)!!, base, phone)
    }

    private fun row(id: Int, type: Int, vararg fields: Pair<String, Any?>) = Row(
        mapOf("_id" to id, "itemType" to type, "container" to -100, "cellX" to id) + fields
    )

    @Test
    fun searchPlacementChangesOnlyTheDesktopPlacement() {
        val placements = mapOf(
            "NONE" to SearchBarPlacement.NONE,
            "WIDGET" to SearchBarPlacement.NONE,
            "DOCK_ABOVE_ICONS" to SearchBarPlacement.DOCK_ABOVE,
            "DOCK_BELOW_ICONS" to SearchBarPlacement.DOCK_BELOW,
            "PERSISTENT" to SearchBarPlacement.TOP
        )
        for ((value, placement) in placements) {
            val prefs = convert(prefs = mapOf("searchbar_placement" to value)).prefs
            val expected = bars.copy(desktop = bars.desktop.copy(placement = placement.name))
            assertEquals(expected, SearchBarConfig.decode(prefs.search.searchBarConfig))
        }
        assertEquals(bars.encode(), convert().prefs.search.searchBarConfig)
        assertEquals(
            bars.encode(), convert(prefs = mapOf("searchbar_placement" to "unknown")).prefs.search.searchBarConfig
        )
    }

    @Test
    fun homeIsThePageAtThePlaceTheBackupNames() {
        fun app(id: Int, page: Int, vararg more: Pair<String, Any?>) = row(
            id, 0, "screen" to page,
            "intent" to "#Intent;action=android.intent.action.MAIN;component=app$id/.Main;end", *more
        )
        val named = mapOf("desktop_default_page" to "1")
        // Page ids 0, 4 and 30: a place among them, not an id.
        val paged = arrayOf(app(0, 30, "zOrder" to 0), app(1, 0, "zOrder" to 0), app(2, 4, "zOrder" to 0))
        val result = convert(*paged, prefs = named)
        assertEquals(1, result.defaultPage)
        assertEquals(mapOf("app0" to 2, "app1" to 0, "app2" to 1), result.items.associate { it.packageName to it.page })
        assertEquals(3, result.pageCount)
        assertEquals(0, result.skipped)
        assertEquals(0, convert(*paged).defaultPage)
        assertEquals(0, convert(*paged, prefs = mapOf("desktop_default_page" to "9")).defaultPage)
        // Without the paged dock, the launcher is another.
        assertEquals(0, convert(app(0, 0), app(1, 2), prefs = named).defaultPage)
    }

    @Test
    fun aTableOfThePagesRanksThemEmptyOnesToo() {
        fun page(id: Long, rank: Long) = Row(mapOf("_id" to id, "screenRank" to rank))
        val places = FavoritesPages.places(listOf(7, 2, 2, 9), listOf(page(7, 0), page(5, 1), page(2, 2)))
        // One the table lacks comes last.
        assertEquals(mapOf(7 to 0, 5 to 1, 2 to 2, 9 to 3), places)
    }

    @Test
    fun droppingOntoOtherItemsIsTurnedOnWhereItWasAndNeverOff() {
        val over = convert(prefs = mapOf("widget_overlap" to "true", "widget_overlap_when_placing" to "false")).prefs
        assertTrue(over.widgets.widgetOverlap)
        assertFalse(over.home.overlapWhenPlacing)
        assertTrue(convert(prefs = mapOf("widget_overlap_when_placing" to "true")).prefs.home.overlapWhenPlacing)
        val on = base.withWidgets { copy(widgetOverlap = true) }
        val off = BackupContents(mapOf("favorites" to emptyList()), mapOf("widget_overlap" to "false"))
        assertTrue(LayoutConverter.convert(BackupLayouts.layout(off)!!, on, phone).prefs.widgets.widgetOverlap)
    }

    @Test
    fun widgetPaddingUsesTheProvidersDefaultUnlessDisabled() {
        val provider = "appWidgetProvider" to "widgets/.Clock"
        val result = convert(
            row(0, 4, provider, "novaFlags" to 2),
            row(1, 4, provider, "novaFlags" to 3),
            row(2, 4, provider)
        )
        assertEquals(listOf(8, 0, null), result.items.map { it.widgetPadding })
        assertEquals(12, result.prefs.widgets.widgetPadding)
    }

    @Test
    fun folderAndAppSwipesKeepTheirTargetsAndProfiles() {
        val mail = "#Intent;action=android.intent.action.MAIN;component=mail/.Main;end"
        val result = convert(
            row(4, 2, "container" to -101, "novaFlags" to 6, "flingDownIntent" to "Inbox\$$mail 12"),
            row(1, 0, "container" to 4L, "intent" to mail),
            row(2, 2, "novaFlags" to 2),
            row(3, 0, "intent" to mail, "novaFlags" to 4,
                "flingUpIntent" to "Drawer\$#Intent;S.LAUNCHER_ACTION=APP_DRAWER;end",
                "flingDownIntent" to "Work\$#Intent;package=maps;S.shortcut_id=work%20route;end")
        )
        val folder = result.items.single { it.swipeToOpen }
        assertTrue(folder.swipeToOpen)
        assertEquals("mail/mail.Main@12", folder.swipeActionDown)
        assertEquals("Inbox", folder.swipeLabelDown)
        val app = result.items.single { it.swipeAction != null }
        assertFalse(app.swipeToOpen)
        assertEquals(ActionShortcut.encode(GestureAction.OPEN_DRAWER), app.swipeAction)
        assertEquals("Drawer", app.swipeLabel)
        assertEquals("maps|work route@0", app.swipeActionDown)
        assertEquals("Work", app.swipeLabelDown)
    }

    @Test
    fun missingAndInvalidSwipesLeaveTheIconUsable() {
        val item = convert(
            row(1, 0, "intent" to "#Intent;component=app/.Main;end",
                "flingUpIntent" to "Missing\$#Intent;component=missing/.Main;end",
                "flingDownIntent" to "broken")
        ).items.single()
        assertEquals("app", item.packageName)
        assertNull(item.swipeAction)
        assertNull(item.swipeActionDown)
        assertNull(item.swipeLabel)
        assertNull(item.swipeLabelDown)
    }
}
