package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.search.CustomSearchChip
import com.jwlei.nebula.search.SearchTarget
import com.jwlei.nebula.ui.FolderBehindEffect
import com.jwlei.nebula.ui.FolderBehindParts
import com.jwlei.nebula.ui.FolderMode
import com.jwlei.nebula.ui.FolderOver
import com.jwlei.nebula.ui.GridRoom
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.isShown
import com.jwlei.nebula.ui.theme.ColorPreset
import com.jwlei.nebula.ui.theme.ColorPresets
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceStyle
import com.jwlei.nebula.ui.theme.ThemeDefaults
import com.jwlei.nebula.ui.withShown
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula: which rows the Changed settings list has: the switches somebody
// flipped, each of them, and not what one choice brings along.
class ChangedSettingsTest {

    private val fresh = RowReset.fresh(DeviceProfile.PHONE)

    private fun listed(prefs: LauncherPrefs, vararg rows: Pair<String, SettingItem>): List<String> =
        SettingsSearchIndex(
            rows.map { (name, row) ->
                SettingsSearchIndex.Entry(1, row, sectionLabel = "Page", itemLabel = name, haystack = name)
            }
        ).changed(prefs, fresh).map { it.entry.itemLabel }

    // A switch, and a row under it with a value of its own.
    private val parent = SettingItem.Toggle(1, get = { it.labels.showLabels }, set = {})
    private fun child() =
        SettingItem.Slider(2, min = 3, max = 9, get = { it.dock.dockCount }, set = {}, display = { "$it" })

    private fun set(parentOn: Boolean) = fresh.withLabels { copy(showLabels = parentOn) }
        .withDock { copy(dockCount = fresh.dock.dockCount + 1) }

    @Test
    fun `a row its parent hides, greys or holds back isn't listed`() {
        val off: (LauncherPrefs) -> Boolean = { !it.labels.showLabels }
        val rows = listOf(
            child().hiddenWhen { SettingItem.HiddenBy(1, SettingItem.HiddenBy.Needs.ON).takeIf { _ -> off(it) } },
            child().blockedWhen { prefs -> 7.takeIf { off(prefs) } },
            child().waitsOn(1, off)
        )
        for (row in rows) {
            assertFalse("Child" in listed(set(parentOn = false), "Parent" to parent, "Child" to row))
            assertTrue("Child" in listed(set(parentOn = true), "Parent" to parent, "Child" to row))
        }
    }

    // The search bar's switch: a new install has the bar, so on is its default
    // and off the change.
    @Test
    fun `the home search bar's switch is listed when it is off`() {
        fun desktop(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        val row = SearchRows.shown({ desktop(it).isShown }, {})
        val off = fresh.withSearch {
            copy(
                searchBarConfig = SearchBarConfig.decode(searchBarConfig)
                    .run { copy(desktop = desktop.withShown(false)) }.encode()
            )
        }
        assertEquals(emptyList(), listed(fresh, "Show search bar" to row))
        assertEquals(listOf("Show search bar"), listed(off, "Show search bar" to row))
    }

    // As FolderBehindRows has them, which needs a phone to be made.
    private val behind: Array<Pair<String, SettingItem>> = arrayOf(
        "Behind folders" to SettingItem.Row(1, onClick = {}).resettable(RowReset(FolderBehindParts::changed) {})
    ) + FolderOver.entries.flatMap { over ->
        FolderBehindEffect.entries.map { effect ->
            "$effect $over" to SettingItem.Row(2, onClick = {}).resettable(
                RowReset(
                    { a, b -> effect.read(a).at(over).now != effect.read(b).at(over).now }, FolderBehindParts::defaults
                ) {}
            ).apply { movedBy = { now, fresh -> FolderBehindParts.of(now).picked(fresh) } }
        }
    }

    private fun LauncherPrefs.stored() = LauncherPreferences.applied(fresh, FolderBehindParts.writes(this))
    private fun LauncherPrefs.pick(parts: FolderBehindParts) = parts.picked(this).stored()

    @Test
    fun `one pick of Behind folders is one change`() {
        assertEquals(emptyList(), listed(fresh, *behind))
        for (parts in FolderBehindParts.entries - FolderBehindParts.of(fresh)) {
            assertEquals(listOf("Behind folders"), listed(fresh.pick(parts), *behind), "$parts")
        }
        // Back again by way of the others.
        val back = fresh.pick(FolderBehindParts.DARKEN_AND_BLUR).pick(FolderBehindParts.DARKEN)
            .pick(FolderBehindParts.of(fresh))
        assertEquals(emptyList(), listed(back, *behind))
    }

    @Test
    fun `a bar moved besides is a change of its own`() {
        val blurred = fresh.pick(FolderBehindParts.BLUR)
        val more = FolderBehindEffect.BLUR.set(blurred, FolderOver.DRAWER, 70).stored()
        assertEquals(listOf("Behind folders", "BLUR DRAWER"), listed(more, *behind))

        // Its reset takes it back to where the choice put it, off the list.
        val reset = FolderBehindEffect.BLUR.setFrom(more, FolderOver.DRAWER, FolderBehindParts.defaults(more, fresh))
        assertEquals(listOf("Behind folders"), listed(reset.stored(), *behind))
    }

    // A shade never set reads as the way folders open has it.
    @Test
    fun `how folders open is no change to Behind folders`() {
        val full = fresh.withFolders {
            copy(folderMode = FolderMode.IMMERSIVE, folderDim = FolderPrefs().folderDim)
        }
        val unset = fresh.withFolders { copy(folderDim = FolderPrefs().folderDim) }
        assertFalse(FolderBehindParts.changed(full, unset))
    }

    // The colour rows that had no reset: none is listed until it is changed.
    private val colors: Array<Pair<String, SettingItem>> = arrayOf(
        *SurfaceGroup.entries.map { group ->
            "$group" to SettingItem.Row(3, onClick = {}).resettable(
                RowReset(
                    { a, b -> ColorResets.kindOf(a, group) != ColorResets.kindOf(b, group) },
                    ThemeDefaults::onto
                ) {}
            )
        }.toTypedArray(),
        *listOf(SurfaceId.HOME, SurfaceId.SETTINGS).map { surface ->
            "$surface" to SettingItem.Row(4, onClick = {}).resettable(
                RowReset(
                    { a, b -> ColorResets.sheetOf(a, surface) != ColorResets.sheetOf(b, surface) },
                    { now, fresh -> ColorResets.onto(now, fresh, surface) }
                ) {}
            )
        }.toTypedArray()
    )

    @Test
    fun `a preset picked is no change to the colours it brings`() {
        assertEquals(emptyList(), listed(fresh, *colors))
        for (preset in ColorPreset.entries) {
            val worn = LauncherPreferences.applied(fresh, ColorPresets.writes(fresh, preset))
            assertEquals(emptyList(), listed(worn, *colors), "$preset")
        }
    }

    @Test
    fun `a kind's colours are a change, and its border isn't theirs`() {
        fun with(change: SurfaceStyle.() -> SurfaceStyle) =
            fresh.withStyle { withGeneral(SurfaceGroup.PANELS, generalFor(SurfaceGroup.PANELS).change()) }
        assertEquals(listOf("PANELS"), listed(with { copy(alpha = 0.123f) }, *colors))
        assertEquals(emptyList(), listed(with { copy(borderWidth = 3, borderColor = "#FF00FF00") }, *colors))
    }

    private fun LauncherPrefs.withStyle(change: StyleConfig.() -> StyleConfig) = copy(
        colors = colors.copy(styleConfig = StyleConfig.decode(colors.styleConfig).change().encode())
    )

    // Reset leaves the corners and the border, by day and by night.
    @Test
    fun `a kind's reset keeps its border`() {
        val style = SurfaceStyle(
            alpha = 0.5f, borderWidth = 2, borderColor = "#FF112233", cornerRadii = listOf(4f, 4f, 4f, 4f)
        )
        val reset = ColorResets.recolored(style, SurfaceStyle(alpha = 0.9f))
        assertEquals(style.copy(alpha = 0.9f), reset)
    }

    @Test
    fun `a reset of the sites unticks an added one and Undo ticks it again`() {
        val mine = CustomSearchChip("Mine", "https://example.com/?q=%s")
        val before = fresh.withSearch {
            copy(
                searchChips = "MAPS",
                searchBarConfig = SearchBarConfig.decode(searchBarConfig).copy(providers = listOf(mine)).encode()
            )
        }
        val reset = LauncherPreferences.applied(before, SearchRows.sitesAs(before, fresh))
        assertEquals(SearchTarget.configured(fresh), SearchTarget.configured(reset))
        assertEquals(
            listOf(mine.copy(enabled = false)), SearchBarConfig.decode(reset.search.searchBarConfig).providers
        )
        val undone = LauncherPreferences.applied(reset, SearchRows.sitesAs(reset, before))
        assertEquals(SearchTarget.configured(before), SearchTarget.configured(undone))
    }

    // The list on screen is made again when a value was reset in it or a row
    // came to it, and stays for a switch put back.
    @Test
    fun `the list follows a reset and an undo`() {
        val value = child()
        val waiting = child().waitsOn(1) { !it.labels.showLabels }
        val on = set(parentOn = true)
        assertTrue(ChangedPage.isOld(listOf(value), emptyList(), on))
        assertTrue(ChangedPage.isOld(emptyList(), listOf(value), on))
        assertFalse(ChangedPage.isOld(listOf(value), listOf(value), on))
        assertFalse(ChangedPage.isOld(listOf(parent), emptyList(), on))
        assertFalse(ChangedPage.isOld(listOf(parent, waiting), emptyList(), set(parentOn = false)))
    }

    // Space below grid as HomeRoomRows has it, and Space above grid.
    private val above = SettingItem.Slider(
        1, min = 0, max = GridRoom.MAX_DP, get = { it.home.desktopPaddingV }, set = {}, display = { "$it" }
    )
    private val below = SettingItem.Slider(
        2, min = 0, max = GridRoom.MAX_DP, get = GridRoom::bottom, set = {}, display = { "$it" }
    ).resettable(RowReset.of(GridRoom.reset::own) {}).apply { movedBy = GridRoom.reset::following }

    private fun rooms(prefs: LauncherPrefs) = listed(prefs, "Above" to above, "Below" to below)

    @Test
    fun `moving the space above the grid is one change`() {
        val top = fresh.home.desktopPaddingV
        assertEquals(emptyList(), rooms(fresh))
        assertEquals(listOf("Above"), rooms(GridRoom.withTop(fresh, top + 9)))
        assertEquals(listOf("Below"), rooms(GridRoom.withBottom(fresh, top + 3)))
        assertEquals(emptyList(), rooms(GridRoom.withTop(GridRoom.withTop(fresh, top + 9), top)))
    }

    // From when the two were one setting: the top alone was moved, and with it
    // back at its default the bottom is still where that left it.
    @Test
    fun `a space below the grid left by the old one setting can be reset`() {
        val top = fresh.home.desktopPaddingV
        val both = fresh.withHome { copy(desktopPaddingV = top + 9) }
        assertEquals(listOf("Above"), rooms(both))
        val left = GridRoom.withTop(both, top)
        assertEquals(listOf("Below"), rooms(left))
        assertEquals(fresh, GridRoom.reset.withOwn(left, GridRoom.reset.own(fresh)))
        // And back, by Undo.
        assertEquals(both, GridRoom.reset.withOwn(GridRoom.withTop(fresh, top + 9), GridRoom.reset.own(both)))
    }
}
