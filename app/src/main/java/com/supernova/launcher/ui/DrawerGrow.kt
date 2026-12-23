package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: where the app drawer's apps stand while they leave room in it
// (DrawerExtras.grow, #7): at the top, or at the bottom, by the thumb, where
// a few folders grow up from as more are added. As the A-Z list's favorites do
// (modes/ListGrow), all the rows move down together, in the order they have.
// Rows that fill the drawer leave nothing to move them by: they start at the
// top with either choice. DrawerLayoutManager moves them.
@kotlinx.serialization.Serializable(with = DrawerGrow.Names::class)
enum class DrawerGrow {
    TOP,
    BOTTOM;

    // How far down rows this tall go in a list with that much room. covered:
    // how much of the room's foot is under the keyboard. Rows with no place
    // over it stay at the top, the first ones in sight.
    fun push(room: Int, rows: Int, covered: Int = 0): Int =
        if (this == BOTTOM && rows > 0) (room - covered - rows).coerceAtLeast(0) else 0

    object Names : SettingEnumSerializer<DrawerGrow>("DrawerGrow", entries, TOP)

    companion object {
        fun of(prefs: LauncherPrefs): DrawerGrow = DrawerExtras.of(prefs).grow

        // As the style in use has it: the List style is always at the top.
        fun shown(prefs: LauncherPrefs): DrawerGrow =
            if (prefs.drawerStyle == DrawerStyle.VERTICAL_LIST) TOP else of(prefs)
    }
}
