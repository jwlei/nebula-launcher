package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerColumns
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.IconFitRoom
import com.jwlei.nebula.ui.ListWords

// The note under an Icon size row when icons at that size don't fit their
// grid cells and are drawn smaller (IconFitRoom), so a larger size seemingly
// does nothing; null when they fit. Worked out against the room the home
// screen and the drawer last had, with this row's grid. Labels are not in
// it: they never change an icon's size (#383).
class IconFitHint(private val context: Context) {

    private val density get() = context.resources.displayMetrics.density

    private fun dp(value: Int): Int = (value * density).toInt()

    // The desktop's icons, and the drawer's while it follows the desktop.
    fun desktop(prefs: LauncherPrefs): CharSequence? {
        val cell = IconFitRoom.desktopCell(prefs.home.gridCols, prefs.home.gridRows)
        val fitted = cell != null && IconFitRoom.desktopFitted(
            cell.first, cell.second, (dp(ICON_BASE_DP) * prefs.icons.iconScale).toInt(), dp(ICON_PADDING_DP)
        )
        return note(fitted || (prefs.drawer.drawerMatchDesktop && drawerFitted(prefs, prefs.icons.iconScale)))
    }

    // Nebula: the pages whose icons the home screen's size does not change.
    fun ownSizes(prefs: LauncherPrefs): CharSequence? {
        val pages = ownIconSizePages(prefs).map(context::getString)
        if (pages.isEmpty()) return null
        return context.getString(R.string.icon_size_own_on, ListWords.join(context, pages))
    }

    fun drawer(prefs: LauncherPrefs): CharSequence? = note(drawerFitted(prefs, prefs.drawer.drawerIconScale))

    private fun note(fitted: Boolean): CharSequence? =
        if (fitted) context.getString(R.string.icon_size_fitted) else null

    // As the drawer lays its grid out (DrawerController.columnCount,
    // refreshGridRows), in portrait.
    private fun drawerFitted(prefs: LauncherPrefs, scale: Float): Boolean {
        if (prefs.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST) return false
        val metrics = context.resources.displayMetrics
        val window = minOf(metrics.widthPixels, metrics.heightPixels)
        val width = (window - 2 * dp(prefs.drawer.drawerPaddingH)).coerceAtLeast(1)
        val columns = DrawerColumns.count(
            prefs.withDrawer { copy(drawerMatchDesktop = false, drawerIconScale = scale) },
            DrawerColumns.Window(window, window, density, DeviceProfile.isWide(context), landscape = false)
        )
        val rows = prefs.drawer.drawerRows
        val height = IconFitRoom.drawerHeightPx
        val rowPx = if (prefs.drawer.drawerStyle == DrawerStyle.VERTICAL_GRID && rows > 0 && height > 0) {
            height / rows
        } else {
            0
        }
        return IconFitRoom.drawerFitted(
            width / columns, dp(TILE_PADDING_H_DP), rowPx, (dp(ICON_BASE_DP) * scale).toInt()
        )
    }

    private companion object {
        // LauncherActivity's icon box and item padding, and the drawer's
        // tile side padding (DrawerController); its columns are DrawerColumns'.
        const val ICON_BASE_DP = IconFitRoom.BASE_DP
        const val ICON_PADDING_DP = IconFitRoom.PADDING_DP
        const val TILE_PADDING_H_DP = IconFitRoom.PADDING_DP
    }
}

// Nebula: the pages with Custom icon size on, by their titles; the dock only
// while there is one.
internal fun ownIconSizePages(prefs: LauncherPrefs): List<Int> = listOfNotNull(
    R.string.settings_section_dock.takeIf { prefs.dock.dockEnabled && !prefs.dock.dockMatchDesktop },
    R.string.settings_section_drawer.takeIf { !prefs.drawer.drawerMatchDesktop },
    R.string.settings_section_folders.takeIf { !prefs.folders.folderMatchDesktop }
)
