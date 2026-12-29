package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.BlurSupport
import com.jwlei.nebula.ui.FolderBehindEffect
import com.jwlei.nebula.ui.FolderBehindParts
import com.jwlei.nebula.ui.FolderOver
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: Folders' Behind folders (ui/FolderBehindParts), over the four
// bars it goes by: how dark and how blurred, on the home screen and in the
// drawer (ui/FolderBehindEffect). The bars are always there: one at 0 is what
// turns it off, and it must not go from under the finger.
internal class FolderBehindRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows
) {

    fun all(): List<SettingItem> = listOf(
        head(),
        SettingsFold.label(R.string.settings_section_home),
        dim(FolderOver.HOME, R.string.folder_behind_dim_home),
        blur(FolderOver.HOME, R.string.folder_behind_blur_home),
        SettingsFold.label(R.string.settings_section_drawer),
        dim(FolderOver.DRAWER, R.string.folder_behind_dim_drawer),
        blur(FolderOver.DRAWER, R.string.folder_behind_blur_drawer)
    )

    private fun head(): SettingItem = rows.choice(
        R.string.folder_behind, FolderBehindParts.entries, FolderBehindParts::of, { EnumLabels.of(it) },
        subtitle = { prefs ->
            val now = FolderBehindParts.of(prefs)
            joined(EnumLabels.of(now), cantBlur().takeIf { now.blurs })
        }
    ) { parts -> store { parts.picked(it) } }
        // As its bars go back, amounts and all. With the same amounts stored it
        // isn't changed, though a shade never set reads by how folders open.
        .resettable(
            RowReset({ a, b -> FolderBehindParts.changed(a, b) }) { from ->
                store { FolderBehindParts.setFrom(it, from) }
            }
        ).searchableBy(R.string.folder_behind_keywords)

    private fun dim(over: FolderOver, @StringRes name: Int): SettingItem =
        bar(FolderBehindEffect.DARKEN, over, R.string.folder_behind_dim, name)

    private fun blur(over: FolderOver, @StringRes name: Int): SettingItem =
        bar(FolderBehindEffect.BLUR, over, R.string.folder_behind_blur, name) {
            BlurSupport.of(context).note?.let(context::getString)
        }.blockedWhen { cantBlur() }

    // name: with its place, for where the label over it isn't read. A reset
    // goes by what is stored: a shade never set goes back to that, rather than
    // to the number it reads as. Its default goes with the choice (FolderBehindParts
    // .defaults): only a bar moved from where that put it is a change of its own.
    private fun bar(
        effect: FolderBehindEffect,
        over: FolderOver,
        @StringRes title: Int,
        @StringRes name: Int,
        note: ((LauncherPrefs) -> CharSequence?)? = null
    ): SettingItem = SettingItem.Slider(
        title,
        min = 0, max = effect.max,
        get = { effect.shown(it, over) },
        set = { percent -> store { effect.set(it, over, percent) } },
        display = { offOrPercent(context, it) },
        preview = { prefs, percent -> effect.set(prefs, over, percent) },
        note = note
    ).resettable(
        RowReset(
            { a, b -> effect.read(a).at(over).now != effect.read(b).at(over).now }, FolderBehindParts::defaults
        ) { from ->
            store { effect.setFrom(it, over, from) }
        }
    ).searchableBy(R.string.folder_behind_keywords)
        .nested(partOf = R.string.folder_behind)
        .apply {
            fullName = name
            // From the label or the other bar of its place.
            goesOn = true
            movedBy = { now, fresh -> FolderBehindParts.of(now).picked(fresh) }
        }

    private fun store(change: (LauncherPrefs) -> LauncherPrefs) =
        viewModel.setAll(FolderBehindParts.writes(change(viewModel.state.value.prefs)))

    private fun cantBlur(): Int? =
        R.string.folder_behind_blur_unsupported.takeUnless { BlurSupport.of(context).canBlur }

    private fun joined(@StringRes value: Int, @StringRes why: Int?): String =
        listOfNotNull(value, why).joinToString(context.getString(R.string.separator)) { context.getString(it) }
}
