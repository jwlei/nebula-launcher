package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderLooks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The Folders page's edge a folder grows from, as Changed settings and Reset
// this page see it.
class FolderOpenRowsTest {

    private fun prefs(look: FolderLook) = LauncherPrefs(drawerExtras = DrawerExtras(folderPage = look).encode())

    private val fresh = prefs(FolderLook())
    private val store = MutableStateFlow(fresh)
    private val resets = FolderOpenResets({ store.value }) {
        store.value = LauncherPreferences.applied(store.value, it)
    }

    private fun growDiffers(look: FolderLook) = resets.grow.differs(prefs(look), fresh)

    @Test
    fun anotherWayOfOpeningAloneIsNoOtherEdge() {
        assertFalse(growDiffers(FolderLook(open = FolderOpen.IMMERSIVE)))
    }

    @Test
    fun anEdgePickedIsChangedUnlessItIsTheWaysOwn() {
        val static = FolderLook(open = FolderOpen.STATIC)

        assertTrue(growDiffers(static.copy(grow = FolderGrow.TOP)))
        assertFalse(growDiffers(static.copy(grow = FolderGrow.BOTTOM)))
    }

    // Bottom is a card's own edge: once the way is back it reads as unset.
    @Test
    fun resettingTheWayLeavesNoEdgeOfItsBehind() = runTest {
        val rows = listOf(resets.opens, resets.grow).mapIndexed { title, reset ->
            SettingItem.Row(title + 1, onClick = {}).resettable(reset)
        }
        for (edge in FolderGrow.entries) {
            val before = prefs(FolderLook(open = FolderOpen.IMMERSIVE, grow = edge))
            store.value = before

            RowReset.toDefaults(rows, fresh, { store.value }, store)
            assertEquals(FolderLook(), FolderLooks.page(store.value))

            RowReset.run(rows, before, { store.value }, store)
            assertEquals(FolderLooks.page(before), FolderLooks.page(store.value))
        }
    }

    // A way picked by hand keeps the edge.
    @Test
    fun pickingAnotherWayKeepsTheEdge() {
        val static = prefs(FolderLook(open = FolderOpen.STATIC, grow = FolderGrow.TOP))
        val after = LauncherPreferences.applied(static, FolderOpenRows.opensWrites(static, FolderOpen.IMMERSIVE))

        assertEquals(FolderLook(open = FolderOpen.IMMERSIVE, grow = FolderGrow.TOP), FolderLooks.page(after))
    }
}
