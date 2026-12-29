package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerScrollSide
import com.jwlei.nebula.ui.DrawerScrollStyle
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: the scrollbar of the drawer's list, a group of its own on the App
// drawer page, right after Order and in its shape: All's, then the other tabs'
// (DrawerTabOrderRows). The group is about the scrollbar, so its rows are
// under no switch but hide with it; the letters' are folded under the style.
internal class DrawerScrollbarRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows,
    private val letterRows: DrawerLetterSettings
) {

    fun items(): List<SettingItem> =
        bar() + lettersLook() + letterRows.column() + touch() + letterRows.hiding() + side()

    private fun bar(): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.drawer_scrollbar,
            get = { it.drawer.drawerFastScroller },
            set = { viewModel.set(Pref.drawerFastScroller, it) }
        ).hiddenWhen { dependsOn(R.string.drawer_style, it.drawer.drawerStyle == DrawerStyle.PAGED_GRID) },
        rows.color(
            R.string.scroller_color, { it.drawer.drawerScrubberColor },
            // The letters' is Selected letter color, below.
        ) { viewModel.set(Pref.drawerScrubberColor, it) }.hiddenWhen(::noPlainBar)
            .resetsWhile { noLetterColumn(it) != null }.searchableBy(R.string.drawer_scrollbar),
        // Nebula: the scrollbar or the letter column: All's, the other tabs
        // having a row of their own for it (DrawerTabOrderRows).
        rows.choice(
            R.string.scroller_style, DrawerScrollStyle.entries,
            { it.drawer.drawerScrollStyle }, { EnumLabels.of(it) },
            subtitle = { context.getString(DrawerRowValues.scrollStyle(it)) }
        ) { viewModel.set(Pref.drawerScrollStyle, it) }.hiddenWhen(::noBar)
            .searchableBy(R.string.drawer_scrollbar)
    )

    private fun lettersLook(): List<SettingItem> = listOf(
        rows.color(
            R.string.drawer_alphabet_color, { it.drawer.drawerAlphabetColor },
        ) { viewModel.set(Pref.drawerAlphabetColor, it) }.hiddenWhen(::noLetterColumn)
            .searchableBy(R.string.drawer_scrollbar).nested(),
        // Nebula: the same colour as the scrollbar's, which on the
        // letters is the picked one's and its circle's.
        rows.color(
            R.string.list_mark_color, { it.drawer.drawerScrubberColor }
        ) { viewModel.set(Pref.drawerScrubberColor, it) }.hiddenWhen(::noLetterColumn)
            .resetsWhile { noLetterColumn(it) == null }
            .searchableBy(R.string.drawer_scrollbar).searchableBy(R.string.scroller_color).nested(),
        SettingItem.Slider(
            R.string.scroller_height,
            min = Pref.ALPHABET_HEIGHT_MIN, max = Pref.ALPHABET_HEIGHT_MAX,
            get = { it.drawer.drawerAlphabetHeight },
            set = { viewModel.set(Pref.drawerAlphabetHeight, it) },
            display = { context.getString(R.string.opacity_percent, it) },
            preview = { p, v -> p.withDrawer { copy(drawerAlphabetHeight = v) } }
        ).hiddenWhen(::noLetterColumn).searchableBy(R.string.drawer_scrollbar).nested(),
        SettingItem.Slider(
            R.string.scroller_width,
            min = Pref.ALPHABET_WIDTH_MIN, max = Pref.ALPHABET_WIDTH_MAX,
            get = { it.drawer.drawerAlphabetWidth },
            set = { viewModel.set(Pref.drawerAlphabetWidth, it) },
            display = { context.getString(R.string.padding_dp_value, it) },
            preview = { p, v -> p.withDrawer { copy(drawerAlphabetWidth = v) } },
            note = { context.getString(R.string.scroller_width_note) }
        ).hiddenWhen(::noLetterColumn).searchableBy(R.string.scroller_width_keywords).nested()
    )

    private fun touch(): List<SettingItem> = listOf(
        // J1: the same order as the A-Z list's letters: the letter by
        // the finger, vibrate, then the side. Hiding is the plain
        // scrollbar's too, so it is out of the letters' own rows.
        SettingItem.Toggle(
            R.string.letters_bubble,
            get = { it.drawer.drawerAlphabetBubble },
            set = { viewModel.set(Pref.drawerAlphabetBubble, it) }
        ).hiddenWhen(::noLetterColumn).searchableBy(R.string.drawer_scrollbar).nested(),
        SettingItem.Toggle(
            R.string.letters_vibrate,
            get = { it.drawer.drawerAlphabetHaptic },
            set = { viewModel.set(Pref.drawerAlphabetHaptic, it) }
            // Nebula: the scrollbar's thumb ticks at each letter
            // too, so the switch shows for either style.
        ).hiddenWhen(::noScrollbar).searchableBy(R.string.drawer_scrollbar).nested()
    )

    private fun side(): SettingItem = rows.choice(
        R.string.letters_side, DrawerScrollSide.entries,
        { it.drawer.drawerScrollSide }, { EnumLabels.of(it) }
    ) { viewModel.set(Pref.drawerScrollSide, it) }.hiddenWhen(::noScrollbar)
        .searchableBy(R.string.drawer_scrollbar)
}
