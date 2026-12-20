package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DockFrame
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula (H2): the Dock page's "Padding & margins", one fold: its bottom
// margin, then the icons' room (side, top, bottom) and, with a
// background, the background's own (side, top, bottom). The rows and what
// they store are the ones the page had; only where they sit changed.
//
// Horizontal padding (dockPaddingH) and the icons' Side margin (dockMargin)
// stay two rows: the margin counts only under a background and seeds the
// background's own side until it has one (DockFrame.iconSide, bgSide), the
// padding counts with or without, so no one value draws both.
internal object DockSpacingFold {

    private const val PADDING_H_MAX = 48

    fun rows(
        context: Context,
        viewModel: LauncherViewModel,
        bgHidden: (LauncherPrefs) -> SettingItem.HiddenBy?
    ): List<SettingItem> {
        val spacing = SpacingRows(context, viewModel)
        val background = spacing.dockBackground().mapIndexed { index, row ->
            // Behind the navigation bar the background runs to the
            // screen's sides and bottom; its top still has room to give.
            val underNav = index != 1 // all but the top padding
            row.hiddenWhen {
                bgHidden(it) ?: needsOff(R.string.dock_bg_behind_nav, underNav && it.dockBgBehindNav)
            }
        }
        return SettingsFold.of(
            R.string.padding_margins,
            summary = { summary(context, it) },
            rows = listOf(
                spacing.dockBottomMargin(),
                SettingsFold.label(R.string.dock_spacing_icons),
                paddingH(context, viewModel)
            ) + spacing.dockIcons() +
                SettingsFold.label(R.string.dock_spacing_background) { bgHidden(it) == null } +
                background
        )
    }

    private fun paddingH(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Slider(
        R.string.dock_padding_h,
        min = 0, max = PADDING_H_MAX,
        get = { it.dockPaddingH },
        set = { viewModel.set(Pref.dockPaddingH, it) },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = { p, v -> p.copy(dockPaddingH = v) }
    )

    // The icons' side, top and bottom, as the fold's closed value.
    private fun summary(context: Context, prefs: LauncherPrefs): String = SettingsFold.named(
        context,
        R.string.spacing_side to prefs.dockPaddingH + DockFrame.iconSide(prefs),
        R.string.tab_bar_top to prefs.dockPaddingV,
        R.string.tab_bar_bottom to SurfaceSpacing.dockBottomPadding(prefs)
    )
}
