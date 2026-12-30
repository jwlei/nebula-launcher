package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.FolderBehindParts
import com.jwlei.nebula.ui.HomeBehind
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: the rows of what is done to the home screen behind something
// (ui/HomeBehind), as Folders' Behind folders is made (FolderBehindRows) and
// with its choice's names: the choice, and the two bars it goes by, always
// there under it: one at 0 is what turns its part off, and it must not go
// from under the finger.
internal class HomeBehindRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows,
    private val behind: HomeBehind
) {
    // title: the choice's, and the bars' names where it isn't read with them.
    // placed: each row at its level on the page, 0 the choice and 1 a bar,
    // and what it waits on.
    fun rows(
        title: Int,
        dimName: Int,
        blurName: Int,
        placed: (SettingItem, Int) -> SettingItem
    ): List<SettingItem> {
        val dim = bar(R.string.dock_behind_dim, behind::dim) { prefs, percent ->
            behind.with(prefs, dim = percent, blur = behind.blur(prefs))
        }
        val blur = bar(R.string.dock_behind_blur, behind::blur) { prefs, percent ->
            behind.with(prefs, dim = behind.dim(prefs), blur = percent)
        }
        fun under(bar: SettingItem, name: Int) = placed(bar.nested(partOf = title), 1).apply {
            fullName = name
            goesOn = true
            movedBy = { now, fresh -> behind.picked(fresh, behind.parts(now)) }
        }
        return listOf(
            placed(choice(title), 0),
            under(dim, dimName),
            under(blur, blurName).blockedWhen { cantBlur() }
        )
    }

    private fun store(change: (LauncherPrefs) -> LauncherPrefs) =
        viewModel.setAll(behind.writes(change(viewModel.state.value.prefs)))

    private fun cantBlur(): Int? = R.string.dock_behind_blur_unsupported.takeUnless { HomeBehind.canBlur }

    private fun choice(title: Int): SettingItem = rows.choice(
        title, FolderBehindParts.entries, behind::parts, { EnumLabels.of(it) },
        subtitle = { prefs ->
            val now = behind.parts(prefs)
            listOfNotNull(EnumLabels.of(now), cantBlur().takeIf { now.blurs })
                .joinToString(context.getString(R.string.separator)) { context.getString(it) }
        }
    ) { parts -> store { behind.picked(it, parts) } }
        // As its bars go back, amounts and all.
        .resettable(
            RowReset({ a, b -> behind.parts(a) != behind.parts(b) }) { from -> store { behind.setFrom(it, from) } }
        ).searchableBy(R.string.dock_behind_keywords)

    private fun bar(
        title: Int,
        get: (LauncherPrefs) -> Int,
        set: (LauncherPrefs, Int) -> LauncherPrefs
    ): SettingItem = SettingItem.Slider(
        title,
        min = 0, max = HomeBehind.MAX,
        get = get,
        set = { percent -> store { set(it, percent) } },
        display = { offOrPercent(context, it) },
        preview = set
    ).resettable(
        RowReset({ a, b -> get(a) != get(b) }, behind::defaults) { from -> store { set(it, get(from)) } }
    ).searchableBy(R.string.dock_behind_keywords)
}
