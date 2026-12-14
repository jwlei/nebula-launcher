package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.core.content.edit
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefSpec
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.IndicatorStyle
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: an on and off switch for a part Supernova turns off with a value
// among its choices (None, Hidden). Off still stores that value, so all that
// reads it works as before. The choice it had comes back when it is switched
// on again: kept with what Settings remembers of itself (the open folds),
// not as a setting, as LauncherPrefs has no room for more fields (a
// constructor takes 255 arguments at most, and PrefRegistryTest fails past it).
class OffSwitch<E : Enum<E>>(
    private val spec: PrefSpec<E>,
    private val off: E,
    private val default: E,
    private val choices: List<E>,
    private val current: (LauncherPrefs) -> E
) {
    fun isOn(prefs: LauncherPrefs): Boolean = current(prefs) != off

    // What switching on goes back to, from the name remembered.
    fun comeBack(remembered: String?): E = choices.firstOrNull { it.name == remembered && it != off } ?: default

    fun row(
        context: Context,
        viewModel: LauncherViewModel,
        @StringRes title: Int,
        subtitle: ((LauncherPrefs) -> CharSequence?)? = null
    ): SettingItem = SettingItem.Toggle(
        title,
        get = ::isOn,
        set = { on ->
            val memory = context.getSharedPreferences(UI_STATE_PREFS, Context.MODE_PRIVATE)
            val key = KEY_PREFIX + spec.key.name
            if (on) {
                viewModel.set(spec, comeBack(memory.getString(key, null)))
            } else {
                memory.edit { putString(key, current(viewModel.state.value.prefs).name) }
                viewModel.set(spec, off)
            }
        },
        subtitleText = subtitle
    )

    companion object {
        // The file SettingsActivity keeps its own state in.
        const val UI_STATE_PREFS = "settings_ui_state"
        private const val KEY_PREFIX = "last_"

        val INDICATOR = OffSwitch(
            Pref.pageIndicatorStyle, IndicatorStyle.NONE, IndicatorStyle.DOTS, IndicatorStyle.entries
        ) { it.pageIndicatorStyle }
        val TAB_BAR = OffSwitch(
            Pref.drawerTabBar, DrawerTabBar.NONE, DrawerTabBar.TOP, DrawerTabBar.entries
        ) { it.drawerTabBar }
    }
}
