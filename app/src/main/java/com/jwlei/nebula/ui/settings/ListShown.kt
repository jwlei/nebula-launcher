package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.modes.HomePiece
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.homePiece
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: a List style row only while a List shows: the List style's home
// screen, or the List launcher put on another style's. Otherwise the row
// does nothing, so search names what brings the style back and leads there
// rather than flip a switch in its results (shownFor).
// The links to the List's pages go by it too (LauncherStyleMenu, ThemeCards).
internal fun SettingItem.shownWithList(viewModel: LauncherViewModel): SettingItem =
    hiddenWhen { prefs -> listMissing(prefs, viewModel.state.value.model.items) }

// items: the home screen's own.
internal fun listMissing(prefs: LauncherPrefs, items: List<LauncherItem>): SettingItem.HiddenBy? =
    styleMissing(prefs, setOf(LauncherMode.LIST)).takeUnless { items.any { it.homePiece == HomePiece.LIST } }
