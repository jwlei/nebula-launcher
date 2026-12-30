package com.jwlei.nebula.data

import androidx.datastore.preferences.core.MutablePreferences
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.PopupMenus
import com.jwlei.nebula.ui.PopupRows
import com.jwlei.nebula.ui.SearchBarConfig

// Nebula: a change to part of a setting that keeps many in one text
// (DrawerExtras, LabelConfig, SearchBarConfig, the long-press menus' rows),
// for writing with other settings (setAll). It
// is made to what the store holds when it lands: the prefs on screen trail
// the store, and the whole text written from them took back whatever had
// changed in it since. value: what the text comes to over those prefs.
class PartWrite private constructor(
    spec: PrefSpec<String>,
    value: String,
    private val edit: (MutablePreferences) -> Unit
) : PrefWrite<String>(spec, value) {

    override fun into(target: MutablePreferences) = edit(target)

    companion object {
        fun extras(prefs: LauncherPrefs, change: DrawerExtras.() -> DrawerExtras) =
            PartWrite(Pref.drawerExtras, DrawerExtras.with(prefs, change).drawer.drawerExtras) {
                LauncherPreferences.editDrawerExtras(it, change)
            }

        fun labels(prefs: LauncherPrefs, change: LabelConfig.() -> LabelConfig) =
            PartWrite(Pref.labelConfig, LabelConfig.decode(prefs.labels.labelConfig).change().encode()) {
                LauncherPreferences.editLabelConfig(it, change)
            }

        // Both menus' lists and the switch that was for both (PopupMenus).
        fun menus(prefs: LauncherPrefs, change: PopupMenus.() -> PopupMenus) =
            PartWrite(Pref.popupItemsHome, PopupRows.encode(PopupMenus.of(prefs).change().home)) { store ->
                PopupMenus.of(LauncherPreferences.decode(store)).change().writes().forEach { it.into(store) }
            }

        fun searchBars(prefs: LauncherPrefs, change: SearchBarConfig.() -> SearchBarConfig) =
            PartWrite(Pref.searchBarConfig, SearchBarConfig.decode(prefs.search.searchBarConfig).change().encode()) {
                val key = Pref.searchBarConfig.key
                it[key] = SearchBarConfig.decode(it[key].orEmpty()).change().encode()
            }
    }
}
