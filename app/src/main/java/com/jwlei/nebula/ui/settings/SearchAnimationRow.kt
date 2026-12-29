package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.SearchWindowAnimation
import com.jwlei.nebula.ui.SearchWindowLook

// Nebula: the Animations page's row for how the search window comes
// (SearchWindowAnimation).
internal object SearchAnimationRow {

    fun row(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem = rows.choice(
        R.string.search_window_animation, SearchWindowAnimation.entries, SearchWindowAnimation::of,
        { EnumLabels.of(it) },
        // The bar and the window can be too far apart, so it says when it grows.
        subtitle = { prefs ->
            val now = SearchWindowAnimation.of(prefs)
            val how = context.getString(R.string.separator) + context.getString(R.string.search_window_animation_how)
            context.getString(EnumLabels.of(now)) + how.takeIf { now == SearchWindowAnimation.BAR }.orEmpty()
        }
    ) { picked ->
        viewModel.set(
            Pref.searchBarConfig, SearchWindowAnimation.with(viewModel.state.value.prefs.search.searchBarConfig, picked)
        )
    }
        .describedBy(R.string.search_window_animation_how).searchableBy(R.string.search_window_animation_keywords)
        // Full screen has nothing to grow.
        .waitsOn(R.string.search_window_mode) { !SearchWindowLook.mode(it).floats }
        .waitsOn(R.string.disable_animations) { it.screen.disableAnimations }
        .blockedWhen(LauncherSettingsPage.phoneAnimationsOff)
}
