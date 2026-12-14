package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: rows that read and write one value of IndexApps, for IndexAppsRows.
internal class IndexAppItems(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val pickChoice: (Choice) -> Unit
) {

    // A slider's range and step, and the note under it.
    class Bar(val range: IntRange, val step: Int = 1, @StringRes val note: Int? = null)

    fun edit(change: IndexApps.() -> IndexApps) = save(IndexApps.with(viewModel.state.value.prefs, change))

    fun save(prefs: LauncherPrefs) = viewModel.setAll(
        listOf(PrefWrite(Pref.styleConfig, prefs.styleConfig), PrefWrite(Pref.labelConfig, prefs.labelConfig))
    )

    fun <T> choice(
        @StringRes title: Int,
        values: List<T>,
        get: (IndexApps) -> T,
        label: (T) -> Int,
        put: IndexApps.(T) -> IndexApps
    ): SettingItem {
        fun current(prefs: LauncherPrefs) = get(IndexApps.stored(prefs))
        fun pick(value: T) = edit { put(value) }
        return SettingItem.Row(
            title,
            subtitle = { context.getString(label(current(it))) },
            onClick = {
                val names = values.map { context.getString(label(it)) }
                val now = values.indexOf(current(viewModel.state.value.prefs))
                pickChoice(Choice(title, names, now, { pick(values[it]) }))
            }
        ).apply { resettable(RowReset({ a, b -> current(a) != current(b) }) { pick(current(it)) }) }
    }

    fun count(
        @StringRes title: Int,
        most: Int,
        get: (IndexApps) -> Int,
        @StringRes note: Int? = null,
        put: IndexApps.(Int) -> IndexApps
    ): SettingItem = slider(
        title, Bar(0..most, note = note), get,
        { if (it == 0) context.getString(R.string.folder_columns_auto) else it.toString() }, put
    )

    fun padding(@StringRes title: Int, get: (IndexApps) -> Int, put: IndexApps.(Int) -> IndexApps): SettingItem =
        slider(
            title, Bar(0..IndexApps.PADDING_MAX, PADDING_STEP), get,
            { context.getString(R.string.padding_dp_value, it) }, put
        )

    fun slider(
        @StringRes title: Int,
        bar: Bar,
        get: (IndexApps) -> Int,
        display: (Int) -> String,
        put: IndexApps.(Int) -> IndexApps
    ): SettingItem = SettingItem.Slider(
        title, min = bar.range.first, max = bar.range.last, step = bar.step,
        get = { get(IndexApps.stored(it)) },
        set = { value -> edit { put(value) } },
        display = display,
        preview = { prefs, value -> IndexApps.with(prefs) { put(value) } },
        note = { bar.note?.let(context::getString) }
    )

    private companion object {
        const val PADDING_STEP = 2
    }
}
