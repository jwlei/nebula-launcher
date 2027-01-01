package com.jwlei.nebula.ui.settings

import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerLetters
import com.jwlei.nebula.ui.DrawerScrollStyle
import com.jwlei.nebula.ui.DrawerSort

// Nebula: what two choices on the App drawer page show as their value where
// its name alone leaves out what the person has to do next.
internal object DrawerRowValues {

    // Custom is made by dragging in the drawer, which has a switch. Locked,
    // there is nothing to say.
    @StringRes
    fun sort(prefs: LauncherPrefs): Int = when {
        prefs.drawer.drawerSort != DrawerSort.CUSTOM ||
        DrawerExtras.of(prefs).locked -> EnumLabels.of(prefs.drawer.drawerSort)
        DrawerExtras.of(prefs).dragOrder -> R.string.drawer_sort_drag
        else -> R.string.drawer_sort_drag_off
    }

    // The letters give way to the plain bar while the list has none to go by.
    @StringRes
    fun scrollStyle(prefs: LauncherPrefs): Int {
        val unlettered = prefs.drawer.drawerScrollStyle == DrawerScrollStyle.ALPHABET && !DrawerLetters.lettered(prefs)
        return if (unlettered) R.string.scroller_letters_unsorted else EnumLabels.of(prefs.drawer.drawerScrollStyle)
    }
}

// For two rows of one value, of which mostly one shows at a time: a change to
// it is one's, the one that shows, and not both's.
internal fun SettingItem.resetsWhile(shown: (LauncherPrefs) -> Boolean): SettingItem =
    apply { reset?.let { resettable(it.whileOwn(shown)) } }
