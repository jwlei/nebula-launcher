package com.supernova.launcher.ui.settings

import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerSearchRow
import com.supernova.launcher.ui.DrawerSortSide
import com.supernova.launcher.ui.IndexButtonPlace
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula (H3): Search by index's one "Button placement", and the Sort
// button's: beside the tab bar or beside the drawer's search bar, left or
// right, or inside that. The search bar's are greyed, with the reason, while the drawer has no search
// bar; one picked before keeps its side by the tab bar till it is back.
internal object IndexPlaceRow {

    fun row(context: Context, viewModel: LauncherViewModel, pickChoice: (Choice) -> Unit): SettingItem =
        placed(context, viewModel, pickChoice, IndexButtonPlace::of) { place ->
            viewModel.set(
                com.supernova.launcher.data.Pref.searchBarConfig,
                IndexButtonPlace.with(viewModel.state.value.prefs, place).searchBarConfig
            )
        }.searchableBy(R.string.index_place_keywords).waitsOnIndex().nested()

    fun sort(context: Context, viewModel: LauncherViewModel, pickChoice: (Choice) -> Unit): SettingItem =
        placed(context, viewModel, pickChoice, { DrawerExtras.of(it).sortSide.place }) { place ->
            viewModel.editDrawerExtras { copy(sortSide = DrawerSortSide.at(place)) }
        }.searchableBy(R.string.drawer_sort_button).searchableBy(R.string.sort_place_keywords)
            .waitsOn(R.string.drawer_sort_button) { !it.drawerSortButtons }.nested()

    private fun placed(
        context: Context,
        viewModel: LauncherViewModel,
        pickChoice: (Choice) -> Unit,
        of: (LauncherPrefs) -> IndexButtonPlace,
        set: (IndexButtonPlace) -> Unit
    ): SettingItem = SettingItem.Row(
        R.string.index_button_side,
        subtitle = { context.getString(label(of(it))) },
        onClick = {
            val prefs = viewModel.state.value.prefs
            pickChoice(choice(context, barOpen(prefs), of(prefs)) { place ->
                if (place.bar && !barOpen(viewModel.state.value.prefs)) {
                    Toast.makeText(context, R.string.index_place_needs_bar, Toast.LENGTH_SHORT).show()
                } else {
                    set(place)
                }
            })
        }
    ).resettable(RowReset({ a, b -> of(a) != of(b) }) { then -> set(of(then)) })

    @androidx.annotation.StringRes
    fun label(place: IndexButtonPlace): Int = when (place) {
        IndexButtonPlace.TABS_START -> R.string.index_place_tabs_start
        IndexButtonPlace.TABS_END -> R.string.index_place_tabs_end
        IndexButtonPlace.BAR_START -> R.string.index_place_bar_start
        IndexButtonPlace.BAR_BESIDE_END -> R.string.index_place_bar_beside_end
        IndexButtonPlace.BAR_END -> R.string.index_place_bar_end
    }

    // Whether the search bar's places can be picked: the drawer has a bar.
    fun barOpen(prefs: LauncherPrefs): Boolean = DrawerSearchRow.hasField(prefs)

    // open: the search bar's places can be picked.
    private fun choice(
        context: Context,
        open: Boolean,
        now: IndexButtonPlace,
        onPick: (IndexButtonPlace) -> Unit
    ): Choice {
        val places = IndexButtonPlace.entries
        val labels = places.map { place ->
            if (open || !place.bar) context.getString(label(place)) else greyed(context, label(place))
        }
        return Choice(
            R.string.index_button_side, labels, places.indexOf(now), onPick = { index -> onPick(places[index]) }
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
