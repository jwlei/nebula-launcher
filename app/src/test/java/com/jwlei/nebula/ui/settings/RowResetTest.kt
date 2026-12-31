package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withGestures
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.StyleGestures
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelOverride
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Putting rows back to a value: which rows a page reset touches, that the
// writes go one after another, and where a bar's default mark sits.
class RowResetTest {

    // A store whose writes land at once, as the DataStore's flow would
    // bring them back.
    private val store = MutableStateFlow(LauncherPrefs())

    private fun toggle(title: Int = 1) = SettingItem.Toggle(
        title,
        get = { it.labels.showLabels },
        set = { on -> store.value = store.value.withLabels { copy(showLabels = on) } }
    )

    private fun slider() = SettingItem.Slider(
        2, min = 3, max = 8,
        get = { it.dock.dockCount },
        set = { v -> store.value = store.value.withDock { copy(dockCount = v) } },
        display = { it.toString() }
    )

    @Test
    fun aRowAtItsDefaultIsNotPending() {
        val defaults = LauncherPrefs()
        assertEquals(emptyList(), RowReset.pending(listOf(toggle(), slider()), defaults, defaults))
    }

    @Test
    fun onlyTheRowsThatDifferArePending() {
        val now = LauncherPrefs().withDock { copy(dockCount = 7) }
        val rows = listOf(toggle(), slider())
        assertEquals(listOf(rows[1]), RowReset.pending(rows, now, LauncherPrefs()))
    }

    // A row that opens a picker, as the Home button's action.
    @Test
    fun aRowOfOneValueGoesBackToTheSnapshots() = runTest {
        val row = SettingItem.Row(3, onClick = {}).resettable(
            RowReset.of({ it.gestures.homeButtonAction }) { store.value = store.value.withGestures {
                copy(homeButtonAction = it)
            } }
        )
        store.value = LauncherPrefs().withGestures { copy(homeButtonAction = "NONE") }

        assertEquals(listOf(row), RowReset.changed(listOf(row), store.value, LauncherPrefs()))
        assertEquals(1, RowReset.toDefaults(listOf(row), LauncherPrefs(), { store.value }, store))
        assertEquals(LauncherPrefs().gestures.homeButtonAction, store.value.gestures.homeButtonAction)
        assertEquals(emptyList(), RowReset.changed(listOf(row), store.value, LauncherPrefs()))
    }

    // The Home button's row, writing as LauncherViewModel.setHomeButton does:
    // the grid's in the shared setting, another style's among its own.
    private val homeButton = SettingItem.Row(4, onClick = {}).resettable(
        HomeButtonReset.of { binding ->
            val mode = HomeScreens.mode(store.value)
            store.value = if (mode == LauncherMode.GRID) {
                store.value.withGestures { copy(homeButtonAction = GestureDefaults.encodeBinding(binding)) }
            } else {
                StyleGestures.withHome(store.value, mode, binding)
            }
        }
    )

    private fun inStyle(mode: LauncherMode) =
        LauncherPrefs(home = HomePrefs(homeScreens = HomeScreens(experimental = true, mode = mode).encode()))

    // The List's does nothing until it is given something.
    @Test
    fun anUntouchedHomeButtonIsAtItsDefaultInEveryStyle() {
        LauncherMode.entries.forEach { mode ->
            assertEquals(
                emptyList(), RowReset.changed(listOf(homeButton), inStyle(mode), LauncherPrefs()), mode.name
            )
        }
    }

    @Test
    fun theHomeButtonGoesBackToItsStylesDefaultAndUndoes() = runTest {
        val defaults = mapOf(
            LauncherMode.LIST to GestureAction.NONE, LauncherMode.INDEX to GestureAction.OPEN_DRAWER
        )
        for ((mode, action) in defaults) {
            val before = StyleGestures.withHome(inStyle(mode), mode, GestureBinding(GestureAction.OPEN_SEARCH))
            store.value = before

            assertEquals(1, RowReset.toDefaults(listOf(homeButton), LauncherPrefs(), { store.value }, store))
            assertEquals(action, HomeButtonReset.current(store.value).action)

            RowReset.run(listOf(homeButton), before, { store.value }, store)
            assertEquals(before, store.value)
        }
    }

    @Test
    fun aRowNoSettingCanBringBackIsLeftAlone() {
        val hidden = SettingItem.Toggle(
            3, get = { it.labels.showLabels }, set = {}, visibleIf = { false }
        )
        val now = LauncherPrefs().withLabels { copy(showLabels = !LauncherPrefs().labels.showLabels) }
        assertEquals(emptyList(), RowReset.pending(listOf(hidden), now, LauncherPrefs()))
    }

    @Test
    fun resettingThenUndoingWritesEachValueBack() = runTest {
        val before = LauncherPrefs()
            .withLabels { copy(showLabels = false) }
            .withDock { copy(dockCount = 7) }
        store.value = before
        val rows = listOf(toggle(), slider())
        val changed = RowReset.run(rows, LauncherPrefs(), { store.value }, store)
        assertEquals(2, changed)
        assertEquals(LauncherPrefs().labels.showLabels, store.value.labels.showLabels)
        assertEquals(LauncherPrefs().dock.dockCount, store.value.dock.dockCount)
        // Undo is the same run, to the prefs from before.
        RowReset.run(rows, before, { store.value }, store)
        assertEquals(before, store.value)
    }

    // As a surface's own rows, whose default is the theme's.
    @Test
    fun aRowWithADefaultOfItsOwnGoesBackToThat() = runTest {
        val row = slider()
        val plain = requireNotNull(row.reset)
        row.resettable(RowReset(plain.differs, { _, fresh -> fresh.withDock { copy(dockCount = 6) } }, plain.apply))
        store.value = LauncherPrefs().withDock { copy(dockCount = 6) }
        assertEquals(emptyList(), RowReset.changed(listOf(row), store.value, LauncherPrefs()))

        store.value = LauncherPrefs().withDock { copy(dockCount = 8) }
        assertEquals(1, RowReset.toDefaults(listOf(row), LauncherPrefs(), { store.value }, store))
        assertEquals(6, store.value.dock.dockCount)
    }

    // A page's Custom labels and the size under it, as the folders' are.
    private fun folderLabels(): List<SettingItem> {
        fun stored(prefs: LauncherPrefs) = LabelConfig.decode(prefs.labels.labelConfig).stored(LabelContext.FOLDER)
        fun own(prefs: LauncherPrefs) = stored(prefs).active()
        fun edit(change: (LabelOverride) -> LabelOverride) {
            val config = LabelConfig.decode(store.value.labels.labelConfig)
            val edited = config.with(LabelContext.FOLDER, change(stored(store.value)))
            store.value = store.value.withLabels { copy(labelConfig = edited.encode()) }
        }
        val switch = SettingItem.Toggle(1, get = ::own, set = { on -> edit { it.copy(off = !on) } })
        val size = SettingItem.Slider(
            2, min = 9, max = 18,
            get = { stored(it).size ?: it.labels.labelSize },
            set = { v -> edit { it.copy(size = v) } },
            display = { it.toString() }
        )
        size.resettable(requireNotNull(size.reset).whileOwn(::own))
        return listOf(switch, size)
    }

    @Test
    fun aSizeThePageOnlyInheritsIsNoChangeToIt() {
        val now = LauncherPrefs().withLabels { copy(labelSize = 15) }
        assertEquals(emptyList(), RowReset.changed(folderLabels(), now, LauncherPrefs()))
    }

    @Test
    fun aPagesOwnLabelsAreBackAsTheyWereAfterAnUndo() = runTest {
        val own = LabelConfig(folder = LabelOverride(size = 14)).encode()
        val before = LauncherPrefs().withLabels { copy(labelSize = 15, labelConfig = own) }
        store.value = before
        val rows = RowReset.changed(folderLabels(), before, LauncherPrefs())
        assertEquals(2, rows.size)

        RowReset.toDefaults(rows, LauncherPrefs(), { store.value }, store)
        assertEquals(LabelOverride(), LabelConfig.decode(store.value.labels.labelConfig).of(LabelContext.FOLDER))

        RowReset.run(rows, before, { store.value }, store)
        assertEquals(before, store.value)
    }

    @Test
    fun eachWriteStartsFromTheLastOnesResult() = runTest {
        // Two rows editing one stored value from the prefs as they are, as
        // a search bar's rows edit its JSON: written together, the second
        // would start from the old value and undo the first.
        fun field(title: Int, bit: Int) = SettingItem.Toggle(
            title,
            get = { it.dock.dockCount and bit != 0 },
            set = { on ->
                val now = store.value.dock.dockCount
                store.value = store.value.withDock { copy(dockCount = if (on) now or bit else now and bit.inv()) }
            }
        )
        store.value = LauncherPrefs().withDock { copy(dockCount = 0) }
        val target = LauncherPrefs().withDock { copy(dockCount = 0b11) }
        RowReset.run(listOf(field(1, 0b01), field(2, 0b10)), target, { store.value }, store)
        assertEquals(0b11, store.value.dock.dockCount)
    }

    @Test
    fun aNestedRowUnderASwitchIsNoOrphan() {
        val rows = listOf(toggle(1), slider().nested(), toggle(4).nested())
        assertEquals(emptyList(), orphanNests(rows))
    }

    @Test
    fun aNestedRowUnderAHeaderOrTwoLevelsDeepIsAnOrphan() {
        val underHeader = toggle(5).nested()
        val tooDeep = toggle(6).nested(2)
        val orphans = orphanNests(listOf(SettingItem.Header(7), underHeader, toggle(8), tooDeep))
        assertEquals(listOf(underHeader, tooDeep), orphans)
        assertTrue(orphanNests(listOf(toggle(9))).isEmpty())
    }
}
