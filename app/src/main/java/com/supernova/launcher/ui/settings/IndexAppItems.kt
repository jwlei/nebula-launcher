package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PartWrite
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: rows that read and write one value of IndexApps, for IndexAppsRows.
internal class IndexAppItems(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows
) {

    companion object {
        // What stores the layout and labels of its own that changed has. The
        // labels stand in one text with the other places', which stay as stored.
        fun writes(changed: LauncherPrefs): List<PrefWrite<*>> {
            val labels = LabelConfig.decode(changed.labelConfig).stored(LabelContext.INDEX)
            return listOf(
                PrefWrite(Pref.styleConfig, changed.styleConfig),
                PartWrite.labels(changed) { with(LabelContext.INDEX, labels) }
            )
        }
    }

    class Bar(val range: IntRange, @StringRes val note: Int? = null)

    fun edit(change: IndexApps.() -> IndexApps) = save(IndexApps.with(viewModel.state.value.prefs, change))

    fun save(prefs: LauncherPrefs) = viewModel.setAll(writes(prefs))

    fun <T> choice(
        @StringRes title: Int,
        values: List<T>,
        current: (LauncherPrefs) -> T,
        label: (T) -> Int,
        put: IndexApps.(T) -> IndexApps
    ): SettingItem = rows.choice(title, values, current, label) { value -> edit { put(value) } }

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
            title, Bar(0..IndexApps.PADDING_MAX), get,
            { context.getString(R.string.padding_dp_value, it) }, put
        )

    fun slider(
        @StringRes title: Int,
        bar: Bar,
        get: (IndexApps) -> Int,
        display: (Int) -> String,
        put: IndexApps.(Int) -> IndexApps
    ): SettingItem = SettingItem.Slider(
        title, min = bar.range.first, max = bar.range.last,
        get = { get(IndexApps.stored(it)) },
        set = { value -> edit { put(value) } },
        display = display,
        preview = { prefs, value -> IndexApps.with(prefs) { put(value) } },
        note = { bar.note?.let(context::getString) }
    )
}
