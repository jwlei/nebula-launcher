package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// Nebula: the standard settings rows (a choice, a switch, a bar) over a
// value kept outside the prefs, one widget's (HeldWidget): each reads it as
// it is bound and writes it on a change. The store's write shows the page
// again.
internal class HeldRows(
    private val context: Context,
    private val pickChoice: (Choice) -> Unit,
    // The widget whose look the live bars show as they are dragged.
    private val held: HeldWidget? = null
) {

    // A choice of values, each named by its string, in a menu under the row.
    fun <T> choice(@StringRes title: Int, values: List<Pair<T, Int>>, get: () -> T, set: (T) -> Unit) =
        choiceText(title, values.map { it.first }, { value -> name(values, value) }, get, set)

    // The same, each value named by label.
    fun <T> choiceText(
        @StringRes title: Int,
        values: List<T>,
        label: (T) -> String,
        get: () -> T,
        set: (T) -> Unit
    ): SettingItem.Row = SettingItem.Row(
        title,
        subtitle = { label(get()) },
        onClick = {
            val now = get()
            pickChoice(
                Choice(
                    title, values.map(label), values.indexOf(now),
                    onPick = { index -> values[index].takeIf { it != now }?.let(set) }
                )
            )
        }
    )

    // subtitle: what the switch does, under its title; 0 for none.
    fun toggle(
        @StringRes title: Int,
        get: () -> Boolean,
        @StringRes subtitle: Int = 0,
        set: (Boolean) -> Unit
    ): SettingItem.Toggle =
        SettingItem.Toggle(title, get = { get() }, set = { if (it != get()) set(it) }, subtitle = subtitle)

    // How a bar's value reads, and the page's preview with a value still
    // under the finger (none for a bar the preview doesn't draw).
    // live: the value is in the widget's look (HeldWidget.edit), which each
    // step of a drag shows on the widget and in the preview before the
    // drag's end writes it.
    // note: a line under the bar, null for none.
    class Shown(
        val display: (Int) -> String,
        val live: Boolean = false,
        val note: (() -> CharSequence?)? = null,
        val preview: ((LauncherPrefs, Int) -> LauncherPrefs)? = null
    )

    // A bar over the widget's look, shown as it is dragged.
    fun lookSlider(
        @StringRes title: Int,
        range: IntProgression,
        get: () -> Int,
        display: (Int) -> String,
        set: (Int) -> Unit
    ): SettingItem.Slider = slider(title, range, get, Shown(display, live = true), set)

    // A bar over range, in its steps, showing each value as display has it.
    fun slider(
        @StringRes title: Int,
        range: IntProgression,
        get: () -> Int,
        display: (Int) -> String,
        set: (Int) -> Unit
    ): SettingItem.Slider = slider(title, range, get, Shown(display), set)

    fun slider(
        @StringRes title: Int,
        range: IntProgression,
        get: () -> Int,
        shown: Shown,
        set: (Int) -> Unit
    ): SettingItem.Slider {
        val step = range.step
        fun value(bar: Int) = range.first + bar * step
        val live = held?.takeIf { shown.live }
        return SettingItem.Slider(
            title, min = 0, max = (range.last - range.first) / step,
            get = { (get().coerceIn(range.first, range.last) - range.first) / step },
            // A value a drag already showed is the one read here: it is
            // still to be written.
            set = { bar -> value(bar).takeIf { it != get() || live?.unsaved == true }?.let(set) },
            display = { shown.display(value(it)) },
            preview = shown.preview?.let { preview -> { prefs, bar -> preview(prefs, value(bar)) } },
            note = shown.note?.let { note -> { _: LauncherPrefs -> note() } }
        ).apply { tick = live?.let { widget -> { bar -> widget.live { set(value(bar)) } } } }
    }

    fun dp(value: Int): String = context.getString(R.string.padding_dp_value, value)

    fun percent(value: Int): String = context.getString(R.string.opacity_percent, value)

    private fun <T> name(values: List<Pair<T, Int>>, value: T): String =
        values.firstOrNull { it.first == value }?.let { context.getString(it.second) }.orEmpty()
}
