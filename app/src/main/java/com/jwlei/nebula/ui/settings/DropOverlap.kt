package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: what an item may be dropped or resized on top of, on a page, in the home
// screen's dock (DockSpans.Overlap) and in the drawer's (DrawerDockRules): one choice over two stored
// switches, over widgets (widgetOverlap) and over anything (overlapWhenPlacing),
// so an older layout or backup reads the same. Over anything wins, so both on
// reads as that, and stays stored as it is until something is picked.
internal enum class DropOverlap(
    @StringRes val label: Int,
    private val widgets: Boolean,
    private val anything: Boolean
) {
    NOT_ALLOWED(R.string.drop_overlap_none, widgets = false, anything = false),
    WIDGETS(R.string.drop_overlap_widgets, widgets = true, anything = false),
    ANYTHING(R.string.drop_overlap_anything, widgets = false, anything = true);

    fun writes(): List<PrefWrite<Boolean>> = listOf(
        PrefWrite(Pref.widgetOverlap, widgets),
        PrefWrite(Pref.overlapWhenPlacing, anything)
    )

    companion object {
        fun of(prefs: LauncherPrefs): DropOverlap = when {
            prefs.home.overlapWhenPlacing -> ANYTHING
            prefs.widgets.widgetOverlap -> WIDGETS
            else -> NOT_ALLOWED
        }

        // The row, on the Home screen page. It goes for both docks too: it
        // says so, is found by their names (SearchWords), and their pages lead to it (SeeAlso).
        fun row(context: Context, rows: SettingsCatalogue.Rows, viewModel: LauncherViewModel): SettingItem =
            rows.choice(
                R.string.drop_overlap, entries, ::of, { it.label },
                { context.getString(R.string.drop_overlap_where, context.getString(of(it).label)) }
            ) { viewModel.setAll(it.writes()) }

        // The docks' pages' link to it: the choice alone, as the link names the page itself.
        fun link(
            context: Context, rows: SettingsCatalogue.Rows, viewModel: LauncherViewModel, to: SeeAlso
        ): SettingItem =
            to.row(
                rows.choice(R.string.drop_overlap, entries, ::of, { it.label }, { context.getString(of(it).label) }) {
                    viewModel.setAll(it.writes())
                },
                R.string.settings_section_home
            )
    }
}
