package com.supernova.launcher.ui

import com.supernova.launcher.data.PartWrite

// Nebula: one part of the search bars' setup changed in what the store holds
// as the change lands (as editDrawerExtras): the bars, what search finds and
// the user's own providers share one text, and written whole from the prefs on
// screen, one of them took back a change to another made just before.
internal fun LauncherViewModel.editSearchBars(change: SearchBarConfig.() -> SearchBarConfig) =
    setAll(listOf(PartWrite.searchBars(state.value.prefs, change)))
