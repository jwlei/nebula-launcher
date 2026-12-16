package com.supernova.launcher.ui

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.WidgetStacks
import com.supernova.launcher.ui.theme.AccentTheme
import com.supernova.launcher.ui.theme.PaletteFactory
import com.supernova.launcher.widget.BlurPanels
import com.supernova.launcher.widget.ClockWidgetProvider

// Nebula: a part of a widget's Style screen: its rows, under its title, and
// what Save, Default and Back do to what it changed. Each previews its
// changes on the widget itself as they are made.
interface StyleSection {
    val title: CharSequence
    fun addRows(rows: DialogRows)
    fun save() = Unit
    fun reset()
    fun cancel()
}

// Nebula: every widget's settings, in one screen (WidgetOptionsScreen): the
// widget's own section (a Clock's style, a stack's, a Blur panel's look),
// then the look any widget can have, then its margin and scale.
class WidgetStyleScreen(
    private val activity: AppCompatActivity,
    private val viewModel: LauncherViewModel,
    private val widgets: WidgetController
) {
    // widgetView: the item's view on the page (a stack's, for a stack).
    // layout: with the margin and scale (the home screen unlocked).
    fun show(item: LauncherItem, widgetView: View, layout: Boolean) {
        val shown = WidgetStacks.only(item, widgets.shownIn(item))
        val widgetId = shown.appWidgetId
        val panel = BlurPanels.isPanel(shown.widgetProvider)
        val prefs = viewModel.state.value.prefs
        val clock = widgetId != null && shown.widgetProvider == ClockWidgetProvider.component(activity)
        val sections = buildList {
            if (widgetId != null && clock) {
                add(ClockSection(activity, widgetId))
            }
            widgetId?.let { OwnWidgetSections.of(activity, shown.widgetProvider, it) }?.let(::add)
            (widgetView as? WidgetStackView)?.takeIf { WidgetStacks.isStack(item) }?.let {
                add(StackSection(activity, viewModel, widgets, item, it))
            }
        }.toMutableList<StyleSection>()
        val screen = WidgetOptionsScreen(
            activity, shown.label.ifBlank { activity.getString(com.supernova.launcher.R.string.widget) },
            widgetView, widgets.cellOf(widgetView)
        )
        if (widgetId != null) {
            val palette = PaletteFactory.resolve(
                activity, prefs.paletteSource, prefs.paletteSeed, AccentTheme.color(activity, prefs)
            )
            val widget = LookWidget(widgetId, panel, clock, prefs.widgetCornerRadius)
            sections += LookSection(activity, widget, palette, screen::saveAndClose)
        }
        if (layout) sections += widgets.layoutSection(item, widgetView)
        sections.forEach { section ->
            screen.rows.addSection(section.title)
            section.addRows(screen.rows)
        }
        screen.show(
            onSave = { sections.forEach(StyleSection::save) },
            onDefault = { sections.forEach(StyleSection::reset) },
            onCancel = { sections.forEach(StyleSection::cancel) }
        )
    }
}
