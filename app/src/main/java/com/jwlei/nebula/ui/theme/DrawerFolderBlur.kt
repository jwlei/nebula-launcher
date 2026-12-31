package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.PrefWrite

// Nebula: the blur behind a folder in the drawer, as a theme or a preset has
// it: it is a colour setting like the home screen's (Pref.folderBehindBlur),
// but stands in DrawerExtras. Null for none of its own: the home screen's.
internal object DrawerFolderBlur {

    fun of(prefs: LauncherPrefs): Int? = DrawerExtras.of(prefs).folderBlurBeside.drawer

    fun with(prefs: LauncherPrefs, amount: Int?): LauncherPrefs =
        DrawerExtras.with(prefs) { blurred(amount) }

    fun DrawerExtras.blurred(amount: Int?): DrawerExtras =
        copy(folderBlurBeside = folderBlurBeside.copy(drawer = amount))

    // What stores it, nothing where it is the same.
    fun writes(before: LauncherPrefs, after: LauncherPrefs): List<PrefWrite<*>> =
        if (of(before) == of(after)) emptyList() else listOf(PartWrite.extras(before) { blurred(of(after)) })
}
