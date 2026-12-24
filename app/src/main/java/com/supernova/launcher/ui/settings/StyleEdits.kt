package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.StyleConfig

// Nebula: the surfaces' styles changed from what the prefs hold.
internal fun LauncherPrefs.withStyle(change: StyleConfig.() -> StyleConfig): LauncherPrefs =
    copy(styleConfig = StyleConfig.decode(styleConfig).change().encode())

// And from what is stored now, written back.
internal fun LauncherViewModel.editStyle(change: StyleConfig.() -> StyleConfig) =
    set(Pref.styleConfig, state.value.prefs.withStyle(change).styleConfig)
