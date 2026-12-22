package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.RowSwipe

// Nebula: what a swipe right and a swipe left on an app in the List do. The
// list takes sideways swipes on an app as soon as one of the two is set
// (ListTouches.claims), so a row left on Nothing says whether the home
// screen's own gesture runs there.
internal class ListSwipeRows(
    private val prefs: () -> LauncherPrefs,
    private val pickChoice: (Choice) -> Unit,
    private val text: (Int) -> String,
    private val edit: (HomeList.() -> HomeList) -> Unit
) {

    fun rows(): List<SettingItem> = listOf(
        row(R.string.list_swipe_right, { it.swipeRight }, { it.swipeLeft }) { edit { copy(swipeRight = it) } },
        row(R.string.list_swipe_left, { it.swipeLeft }, { it.swipeRight }) { edit { copy(swipeLeft = it) } }
    )

    private fun row(
        @StringRes title: Int,
        own: (HomeList) -> RowSwipe,
        other: (HomeList) -> RowSwipe,
        save: (RowSwipe) -> Unit
    ): SettingItem = SettingItem.Row(
        title,
        subtitle = { now -> HomeScreens.list(now).let { text(valueLabel(own(it), other(it))) } },
        onClick = {
            val now = own(HomeScreens.list(prefs()))
            pickChoice(
                Choice(title, RowSwipe.entries.map { text(it.label) }, now.ordinal, { save(RowSwipe.entries[it]) })
            )
        }
    ).resettable(RowReset.of({ own(HomeScreens.list(it)) }, save))

    companion object {
        @StringRes
        fun valueLabel(own: RowSwipe, other: RowSwipe): Int = when {
            own != RowSwipe.NONE -> own.label
            other != RowSwipe.NONE -> R.string.list_swipe_none_held
            else -> R.string.list_swipe_none_free
        }
    }
}
