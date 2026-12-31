package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withWidgets
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.WidgetPrecisionText
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.WidgetRoom

// Nebula: the home screen's widgets, a page under Home screen (B2): first
// each widget there is, leading to its own page (YourWidgets), then
// what every widget takes unless it is given its own on its own page (its
// corner, its room and its steps), then the Widgets look, which only the
// widgets set to it wear. That is a surface's (WIDGETS), on the rows every
// surface page has (SurfaceTemplate).
internal class WidgetsPage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows,
    private val template: SurfaceTemplate,
    private val actions: SettingsCatalogue.Actions
) {

    fun section(borderColor: BorderSettings.ColorRow): SettingsSection = SettingsSection(
        R.string.widgets_page,
        listOf(SettingItem.Preview(PreviewKind.WIDGETS)) + YourWidgets(context, viewModel, actions).rows() +
            SettingItem.Header(R.string.widgets_every) + corner() + room() + precision() +
            SettingItem.Header(R.string.widget_look_theme) + wearers() +
            template.whose(SurfaceId.WIDGETS) + template.look(SurfaceId.WIDGETS, borderColor, own())
    )

    // The steps widgets move and resize in (WidgetUnits), each named by the
    // step it snaps to.
    private fun precision(): SettingItem = rows.choiceText(
        R.string.widget_precision, WidgetPrecisionText.LEVELS, { it.widgets.widgetPrecision },
        label = { level -> WidgetPrecisionText.name(context, viewModel.state.value.prefs, level) }
    ) { viewModel.set(Pref.widgetPrecision, it) }.searchableBy(R.string.widget_precision_keywords)

    // Named and bounded as one widget's own corner on its page; its old
    // name still finds it (K2).
    private fun corner(): SettingItem = SettingItem.Slider(
        R.string.style_corner_radius,
        min = 0, max = Pref.WIDGET_RADIUS_MAX,
        get = { it.widgets.widgetCornerRadius },
        set = { viewModel.set(Pref.widgetCornerRadius, it) },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = { p, v -> p.withWidgets { copy(widgetCornerRadius = v) } }
    ).searchableBy(R.string.widget_corner_radius)

    // The template's fold, found by "Widget padding" too, the setting its
    // margins were.
    private fun room(): List<SettingItem> = template.room(SurfaceId.WIDGETS, own()).onEach {
        if (it.title == R.string.padding_margins) it.searchableBy(R.string.widget_padding)
    }

    // Which widgets the look below reaches.
    private fun wearers(): SettingItem = noticeRow(context.getString(R.string.widgets_look_note))

    // What is the widgets' own on the template: no corner among the look's
    // rows (every widget's is above), each margin from the Widget padding
    // setting until it is set, and no padding below zero (a view has none).
    private fun own() = SurfaceTemplate.Own(
        parts = SurfaceTemplate.Part.ALL - SurfaceTemplate.Part.CORNER,
        room = { WidgetRoom.unset(it) },
        paddingMin = 0
    )

    // What the precision does: the page's link's state on Home screen.
    fun summary(prefs: LauncherPrefs): CharSequence = WidgetPrecisionText.summary(context, prefs)
}
