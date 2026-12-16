package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.WidgetPrecisionText

// Nebula: the home screen's widgets, a page under Home screen (B2): what
// every widget takes unless it is given its own in its Style sheet.
internal class WidgetsPage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows
) {

    fun section(): SettingsSection = SettingsSection(
        R.string.widgets_page,
        listOf(
            SettingItem.Preview(PreviewKind.HOME),
            // The steps widgets move and resize in (WidgetUnits); the picker
            // says what each comes to on this grid.
            rows.choiceText(
                R.string.widget_precision, WidgetPrecisionText.LEVELS, { it.widgetPrecision },
                label = { level ->
                    val prefs = viewModel.state.value.prefs
                    "${WidgetPrecisionText.name(context, level)} · ${WidgetPrecisionText.result(context, prefs, level)}"
                },
                subtitle = { summary(it) }
            ) { viewModel.set(Pref.widgetPrecision, it) }.searchableBy(R.string.widget_precision_keywords),
            // Nebula (I1): folded. The per-widget sheet calls it Margin:
            // the same here.
            SettingsFold.head(R.string.padding_margins) { SettingsFold.dp(context, it.widgetPadding) },
            SettingItem.Slider(
                R.string.widget_margin,
                min = 0, max = 24,
                get = { it.widgetPadding },
                set = { viewModel.set(Pref.widgetPadding, it) },
                display = { context.getString(R.string.padding_dp_value, it) }
            ).searchableBy(R.string.widget_padding).nested(),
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

    // The precision and what it comes to: the row's value, and its link's
    // state on Home screen.
    fun summary(prefs: LauncherPrefs): CharSequence =
        "${WidgetPrecisionText.name(context, prefs.widgetPrecision)} · " +
            WidgetPrecisionText.result(context, prefs, prefs.widgetPrecision)
}
