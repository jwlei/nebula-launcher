package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.NewAppDot
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: Dot on new apps and how long it stays, last under Badges on Icons and
// labels. Not under Notification badges: the dot is there with those off too.
// The tab bar's page leads here (SeeAlso), as a tab has the dot as well.
internal object NewAppDotRows {

    fun all(viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): List<SettingItem> = listOf(
        shown(viewModel),
        rows.choice(
            R.string.new_app_dot_fades, NewAppDot.entries, { it.badge.newAppDotFades }, { EnumLabels.of(it) }
        ) { viewModel.set(Pref.newAppDotFades, it) }.waitsOn(R.string.new_app_dot) { !it.badge.newAppDot }.nested()
    )

    fun shown(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.new_app_dot,
        get = { it.badge.newAppDot },
        set = { viewModel.set(Pref.newAppDot, it) },
        subtitle = R.string.new_app_dot_summary
    )
}
