package com.supernova.launcher.ui.settings

import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerSearchRow
import com.supernova.launcher.ui.IndexButtonPlace
import com.supernova.launcher.ui.LauncherViewModel

// Nebula (H3): Search by index's one "Button placement": beside the
// tab bar or beside the drawer's search bar, left or right. The search
// bar's two are greyed, with the reason, while the drawer has no search
// bar; one picked before keeps its side by the tab bar till it is back.
internal object IndexPlaceRow {

    fun row(context: Context, viewModel: LauncherViewModel, pickChoice: (Choice) -> Unit): SettingItem =
        SettingItem.Row(
            R.string.index_button_side,
            subtitle = { context.getString(label(IndexButtonPlace.of(it))) },
            onClick = { pick(context, viewModel, pickChoice) }
        ).resettable(
            // Nebula: reset with the page, as every choice row is.
            RowReset({ a, b -> IndexButtonPlace.of(a) != IndexButtonPlace.of(b) }) { then ->
                viewModel.set(
                    com.supernova.launcher.data.Pref.searchBarConfig,
                    IndexButtonPlace.with(viewModel.state.value.prefs, IndexButtonPlace.of(then)).searchBarConfig
                )
            }
        ).searchableBy(R.string.index_place_keywords).waitsOnIndex().nested()

    @androidx.annotation.StringRes
    fun label(place: IndexButtonPlace): Int = when (place) {
        IndexButtonPlace.TABS_START -> R.string.index_place_tabs_start
        IndexButtonPlace.TABS_END -> R.string.index_place_tabs_end
        IndexButtonPlace.BAR_START -> R.string.index_place_bar_start
        IndexButtonPlace.BAR_END -> R.string.index_place_bar_end
    }

    // Whether the search bar's places can be picked: the drawer has a bar.
    fun barOpen(prefs: LauncherPrefs): Boolean = DrawerSearchRow.hasField(prefs)

    private fun pick(context: Context, viewModel: LauncherViewModel, pickChoice: (Choice) -> Unit) {
        val prefs = viewModel.state.value.prefs
        val open = barOpen(prefs)
        val places = IndexButtonPlace.entries
        val labels = places.map { place ->
            if (open || !place.bar) context.getString(label(place)) else greyed(context, label(place))
        }
        pickChoice(
            Choice(
                R.string.index_button_side, labels, places.indexOf(IndexButtonPlace.of(prefs)),
                onPick = { index ->
                    val place = places[index]
                    if (place.bar && !barOpen(viewModel.state.value.prefs)) {
                        Toast.makeText(context, R.string.index_place_needs_bar, Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.set(
                            com.supernova.launcher.data.Pref.searchBarConfig,
                            IndexButtonPlace.with(viewModel.state.value.prefs, place).searchBarConfig
                        )
                    }
                }
            )
        )
    }

    // The option in the secondary text, its reason under it.
    private fun greyed(context: Context, title: Int): CharSequence {
        val text = context.getString(title) + "\n" + context.getString(R.string.index_place_needs_bar)
        return SpannableString(text).apply {
            setSpan(
                ForegroundColorSpan(context.getColor(R.color.settingsTextSecondary)),
                0, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }
}
