package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.MenuAnimation
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula: how the long-press menu opens, on the Animations page and on the
// menu's own, whose preview plays the one picked. Kept in DrawerExtras, as
// LauncherPrefs has no room.
internal object MenuAnimationRow {

    fun of(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem = rows.choice(
        R.string.menu_animation, MenuAnimation.entries,
        { DrawerExtras.of(it).menuAnimation }, { EnumLabels.of(it) },
        subtitle = { prefs ->
            val picked = MenuAnimation.of(prefs)
            val plays = picked.on(prefs.menu.popupStyle) == picked
            context.getString(if (plays) EnumLabels.of(picked) else R.string.menu_animation_unroll_pills)
        }
    ) { animation ->
        viewModel.editDrawerExtras { copy(menuAnimation = animation) }
    }

    fun onMenuPage(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem =
        of(context, viewModel, rows).blockedWhen {
            LauncherSettingsPage.animationsOff(it) ?: LauncherSettingsPage.phoneAnimationsOff(it)
        }
}
