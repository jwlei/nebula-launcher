package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.StyleConfig

// Nebula: the surfaces' styles changed from what the prefs hold.
internal fun LauncherPrefs.withStyle(change: StyleConfig.() -> StyleConfig): LauncherPrefs =
    withColors { copy(styleConfig = StyleConfig.decode(colors.styleConfig).change().encode()) }

// And from what is stored now, written back.
internal fun LauncherViewModel.editStyle(change: StyleConfig.() -> StyleConfig) =
    set(Pref.styleConfig, state.value.prefs.withStyle(change).colors.styleConfig)
