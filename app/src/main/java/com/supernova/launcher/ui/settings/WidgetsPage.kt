package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the home screen's widgets, a page under Home screen (B2): what
// every widget takes unless it is given its own in its Style sheet.
class WidgetsPage(
    private val context: Context,
    private val viewModel: LauncherViewModel
) {

    fun section(): SettingsSection = SettingsSection(
        R.string.widgets_page,
        listOf(
            SettingItem.Preview(PreviewKind.HOME),
            // The per-widget sheet calls it Margin: the same here.
            SettingItem.Slider(
                R.string.widget_margin,
                min = 0, max = 24,
                get = { it.widgetPadding },
                set = { viewModel.set(Pref.widgetPadding, it) },
                display = { context.getString(R.string.padding_dp_value, it) }
            ).searchableBy(R.string.widget_padding),
            SettingItem.Slider(
                R.string.widget_corner_radius,
                min = 0, max = 32,
                step = 2,
                get = { it.widgetCornerRadius },
                set = { viewModel.set(Pref.widgetCornerRadius, it) },
                display = { context.getString(R.string.padding_dp_value, it) }
            ),
            SettingItem.Toggle(
                R.string.widget_overlap,
                get = { it.widgetOverlap },
                set = { viewModel.set(Pref.widgetOverlap, it) }
            )
        )
    )

    // Its link's state on Home screen.
    fun summary(prefs: LauncherPrefs): CharSequence =
        context.getString(R.string.widgets_page_state, prefs.widgetPadding)
}
