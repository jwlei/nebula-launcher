package com.supernova.launcher.data

import androidx.datastore.preferences.core.MutablePreferences
import com.supernova.launcher.ui.LabelConfig

// Nebula: a change to part of a setting that keeps many in one text
// (DrawerExtras, LabelConfig), for writing with other settings (setAll). It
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
            PartWrite(Pref.drawerExtras, DrawerExtras.with(prefs, change).drawerExtras) {
                LauncherPreferences.editDrawerExtras(it, change)
            }

        fun labels(prefs: LauncherPrefs, change: LabelConfig.() -> LabelConfig) =
            PartWrite(Pref.labelConfig, LabelConfig.decode(prefs.labelConfig).change().encode()) {
                LauncherPreferences.editLabelConfig(it, change)
            }
    }
}
