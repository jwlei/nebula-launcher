package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerLetters
import com.supernova.launcher.ui.DrawerScrollStyle
import com.supernova.launcher.ui.DrawerSort

// Nebula: what two choices on the App drawer page show as their value where
// its name alone leaves out what the person has to do next.
internal object DrawerRowValues {

    // Custom is made by dragging in the drawer. Locked, there is nothing to say.
    @StringRes
    fun sort(prefs: LauncherPrefs): Int = when {
        prefs.drawerSort != DrawerSort.CUSTOM || DrawerExtras.of(prefs).locked -> EnumLabels.of(prefs.drawerSort)
        else -> R.string.drawer_sort_drag
    }

    // The letters give way to the plain bar while the list has none to go by.
    @StringRes
    fun scrollStyle(prefs: LauncherPrefs): Int {
        val unlettered = prefs.drawerScrollStyle == DrawerScrollStyle.ALPHABET && !DrawerLetters.lettered(prefs)
        return if (unlettered) R.string.scroller_letters_unsorted else EnumLabels.of(prefs.drawerScrollStyle)
    }
}

// For two rows of one value, of which mostly one shows at a time: a change to
// it is one's, the one that shows, and not both's.
internal fun SettingItem.resetsWhile(shown: (LauncherPrefs) -> Boolean): SettingItem =
    apply { reset?.let { resettable(it.whileOwn(shown)) } }
