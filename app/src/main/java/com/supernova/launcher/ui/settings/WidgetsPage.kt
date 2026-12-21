package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.WidgetPrecisionText
import com.supernova.launcher.ui.theme.Spacing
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
            rooms(borderColor) +
            SettingItem.Header(R.string.widgets_page) +
        listOf(
            // The steps widgets move and resize in (WidgetUnits), each named
            // by the step it snaps to.
            rows.choiceText(
                R.string.widget_precision, WidgetPrecisionText.LEVELS, { it.widgetPrecision },
                label = { level -> WidgetPrecisionText.name(context, viewModel.state.value.prefs, level) },
                subtitle = { summary(it) }
            ) { viewModel.set(Pref.widgetPrecision, it) }.searchableBy(R.string.widget_precision_keywords),
            SettingItem.Toggle(
                R.string.widget_overlap,
                get = { it.widgetOverlap },
                set = { viewModel.set(Pref.widgetOverlap, it) }
            )
        )
    )

    // The template's rows, their fold found by "Widget padding" too, the
    // setting its margins were.
    private fun rooms(borderColor: BorderSettings.ColorRow): List<SettingItem> =
        template.rows(SurfaceId.WIDGETS, borderColor, own()).onEach {
            if (it.title == R.string.padding_margins) it.searchableBy(R.string.widget_padding)
        }

    // What is the widgets' own on the template: the corner every widget is
    // cut to, whoever's style its look wears, each margin from the Widget
    // padding setting until it is set, and no padding below zero (a view
    // has none).
    private fun own() = SurfaceTemplate.Own(
        // Nebula: named and bounded as one widget's own corner on its page;
        // its old name still finds it (K2).
        corner = SettingItem.Slider(
            R.string.style_corner_radius,
            min = 0, max = Pref.WIDGET_RADIUS_MAX,
            get = { it.widgetCornerRadius },
            set = { viewModel.set(Pref.widgetCornerRadius, it) },
            display = { context.getString(R.string.padding_dp_value, it) },
            preview = { p, v -> p.copy(widgetCornerRadius = v) }
        ).searchableBy(R.string.widget_corner_radius),
        room = { prefs ->
            val all = prefs.widgetPadding
            Spacing(marginTop = all, marginBottom = all, marginSide = all)
        },
        paddingMin = 0
    )

    // What the precision does: the row's value, and its link's state on
    // Home screen.
    fun summary(prefs: LauncherPrefs): CharSequence = WidgetPrecisionText.summary(context, prefs)
}
