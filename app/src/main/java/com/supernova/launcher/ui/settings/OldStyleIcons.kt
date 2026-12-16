package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.ReshapeLegacy
import com.supernova.launcher.ui.LauncherViewModel

// Nebula (J1): "Old-style icons", once Reshape legacy icons: how an app's
// own icon from before adaptive icons is drawn, As they are, Same size or
// On a plate. It sits after Themed icons because those come first: an icon
// is a pack's, else a themed glyph, else the app's own (AppCatalog), and
// only that last is reshaped. So with every icon themed there is nothing
// left for it to do, and it says so.
//
// "Shrink large icons" (once Normalize icon size) stays its own switch: it
// sizes an icon pack's art too, which Same size never touched, so folding
// it into Same size would change how a pack looks.
internal object OldStyleIcons {

    fun row(viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem =
        rows.choice(
            R.string.old_style_icons, ReshapeLegacy.entries,
            { ReshapeLegacy.fromPrefs(it) }, { EnumLabels.of(it) },
            onPick = { viewModel.set(Pref.reshapeLegacy, it.name) }
        ).blockedWhen { prefs -> R.string.old_style_icons_all_themed.takeIf { allThemed(prefs) } }

    // Shown while it does something: with Same size or On a plate the old
    // icons have their own sizing, so it is a pack's art alone it shrinks.
    fun fit(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.fit_large_icons,
        get = { it.iconNormalization },
        set = { viewModel.set(Pref.iconNormalization, it) },
        subtitle = R.string.fit_large_icons_summary
    ).hiddenWhen {
        dependsOn(R.string.old_style_icons, ReshapeLegacy.fromPrefs(it) != ReshapeLegacy.OFF && it.iconPack.isEmpty())
    }

    // Themed icons with the missing ones generated: every icon is themed.
    fun allThemed(prefs: LauncherPrefs): Boolean =
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            prefs.themedIcons && prefs.themedIconsAutogen
}
