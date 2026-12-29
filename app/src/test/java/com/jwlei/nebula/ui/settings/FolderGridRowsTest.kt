package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.FolderOpen
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.FolderAppSize
import kotlin.test.Test
import kotlin.test.assertEquals

// Where Auto and a followed value are on the bars for an open folder's grid.
class FolderGridRowsTest {

    private fun prefs(look: FolderLook) =
        LauncherPrefs(drawer = DrawerPrefs(drawerExtras = DrawerExtras(folderPage = look).encode()))

    // The bar's first place is Auto, stored as none, as it always was.
    @Test
    fun thePagesRowsBarHasAutoFirst() {
        assertEquals(FolderLook.AUTO, FolderGridRows.pageRows(prefs(FolderLook())))
        for (count in listOf(1, 8)) {
            val set = FolderGridRows.withRows(FolderLook(), count)
            assertEquals(count, set.rows)
            assertEquals(count, FolderGridRows.pageRows(prefs(set)))
        }
        val static = FolderLook(open = FolderOpen.STATIC, rows = 3)
        assertEquals(static.copy(rows = null), FolderGridRows.withRows(static, FolderLook.AUTO))
    }

    @Test
    fun aFoldersBarFollowsThePageUntilItIsMoved() {
        val rows = FolderStyleLenses.own({ it.rowsSet }, FolderLook::withRows)
        val follows = FolderLook(columns = 4)

        assertEquals(follows, rows.released(follows, value = 3, page = 3))
        assertEquals(5, rows.released(follows, value = 5, page = 3).rowsSet)
        // Its own, it stays its own on the page's value.
        assertEquals(3, rows.released(follows.copy(rows = 5), value = 3, page = 3).rowsSet)
        assertEquals(FolderLook.AUTO, rows.released(follows, value = FolderLook.AUTO, page = 3).rowsSet)
    }

    // Every bar on a folder's page is let go so, App size in the folder icon too.
    @Test
    fun aFoldersAppSizeBarPutBackStillFollows() {
        val size = FolderStyleLenses.own({ it.iconAppSize }) { look, v -> look.copy(iconAppSize = v) }
        val page = FolderAppSize.of(DrawerExtras.with(LauncherPrefs()) { copy(folderAppSize = 120) })

        assertEquals(FolderLook(), size.released(FolderLook(), value = 120, page = page))
        assertEquals(130, size.released(FolderLook(), value = 130, page = page).iconAppSize)
        assertEquals(120, size.released(FolderLook(iconAppSize = 130), value = 120, page = page).iconAppSize)
    }
}
