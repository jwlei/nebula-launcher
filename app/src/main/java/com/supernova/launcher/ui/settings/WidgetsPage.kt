package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.WidgetPrecisionText
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the home screen's widgets, a page under Home screen (B2): what
// every widget takes unless it is given its own in its Style sheet. Their
// look is a surface's (WIDGETS), on the rows every surface page has
// (SurfaceTemplate); what is only a widget's follows.
internal class WidgetsPage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows,
    private val template: SurfaceTemplate
) {

    fun section(borderColor: BorderSettings.ColorRow): SettingsSection = SettingsSection(
        R.string.widgets_page,
        listOf(SettingItem.Preview(PreviewKind.WIDGETS)) +
            template.rows(SurfaceId.WIDGETS, borderColor) +
            SettingItem.Header(R.string.widgets_page) +
        listOf(
            // The steps widgets move and resize in (WidgetUnits), each named
            // by the step it snaps to.
            rows.choiceText(
                R.string.widget_precision, WidgetPrecisionText.LEVELS, { it.widgetPrecision },
                label = { level -> WidgetPrecisionText.name(context, viewModel.state.value.prefs, level) },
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

    // What the precision does: the row's value, and its link's state on
    // Home screen.
    fun summary(prefs: LauncherPrefs): CharSequence = WidgetPrecisionText.summary(context, prefs)
}
