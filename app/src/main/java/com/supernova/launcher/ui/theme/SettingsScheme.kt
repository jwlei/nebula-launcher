package com.supernova.launcher.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: whether Settings is light or dark, apart from the launcher's own
// Theme if wanted. SettingsActivity sets it as its local night mode; the
// launcher previews in it stay in the launcher's mode (Styles.resolve).
@kotlinx.serialization.Serializable(with = SettingsScheme.Names::class)
enum class SettingsScheme {
    // As the launcher's Theme is, the default.
    LAUNCHER,
    // As the phone is.
    SYSTEM,
    LIGHT,
    DARK;

    val label: Int
        get() = when (this) {
            LAUNCHER -> R.string.settings_scheme_launcher
            SYSTEM -> R.string.theme_system
            LIGHT -> R.string.theme_light
            DARK -> R.string.theme_dark
        }

    val nightMode: Int
        get() = when (this) {
            LAUNCHER -> AppCompatDelegate.MODE_NIGHT_UNSPECIFIED
            SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            DARK -> AppCompatDelegate.MODE_NIGHT_YES
        }

    object Names : SettingEnumSerializer<SettingsScheme>("SettingsScheme", entries, LAUNCHER)

    companion object {
        fun isNight(context: Context) =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES

        // The context in the launcher's mode, for its surfaces: Settings' own
        // when the two agree.
        fun launcherContext(context: Context, prefs: LauncherPrefs): Context {
            if (prefs.settingsScheme == LAUNCHER) return context
            val night = ThemeEngine.isNight(context, prefs)
            return if (night == isNight(context)) context else ThemedColors.inMode(context, night)
        }
    }
}
