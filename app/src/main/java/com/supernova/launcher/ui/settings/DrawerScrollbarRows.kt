package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DrawerScrollSide
import com.supernova.launcher.ui.DrawerScrollStyle
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the scrollbar of the drawer's list, in Order on the App drawer page,
// under the sort it goes by and where the other tabs' is (DrawerTabOrderRows).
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
            get = { it.drawerFastScroller },
            set = { viewModel.set(Pref.drawerFastScroller, it) }
        ).hiddenWhen { dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.PAGED_GRID) },
        rows.color(
            R.string.scroller_color, { it.drawerScrubberColor },
            // As the scroller's own switch, none in the paged style.
        ) { viewModel.set(Pref.drawerScrubberColor, it) }.hiddenWhen {
            dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.PAGED_GRID)
                ?: needsOn(R.string.drawer_scrollbar, !it.drawerFastScroller)
                // Nebula: the letters' is Selected letter color, below.
                ?: dependsOn(R.string.scroller_style, noLetterColumn(it) == null)
        }.resetsWhile { noLetterColumn(it) != null }.searchableBy(R.string.drawer_scrollbar).nested(),
        // Nebula: the scrollbar or the letter column, and its side.
        rows.choice(
            R.string.scroller_style, DrawerScrollStyle.entries,
            { it.drawerScrollStyle }, { EnumLabels.of(it) },
            subtitle = { context.getString(DrawerRowValues.scrollStyle(it)) }
        ) { viewModel.set(Pref.drawerScrollStyle, it) }.hiddenWhen(::noScrollbar)
            .searchableBy(R.string.drawer_scrollbar).nested()
    )

    private fun lettersLook(): List<SettingItem> = listOf(
        rows.color(
            R.string.drawer_alphabet_color, { it.drawerAlphabetColor },
        ) { viewModel.set(Pref.drawerAlphabetColor, it) }.hiddenWhen(::noLetterColumn)
            .searchableBy(R.string.drawer_scrollbar).nested(2),
        // Nebula: the same colour as the scrollbar's, which on the
        // letters is the picked one's and its circle's.
        rows.color(
            R.string.list_mark_color, { it.drawerScrubberColor }
        ) { viewModel.set(Pref.drawerScrubberColor, it) }.hiddenWhen(::noLetterColumn)
            .resetsWhile { noLetterColumn(it) == null }
            .searchableBy(R.string.drawer_scrollbar).searchableBy(R.string.scroller_color).nested(2),
        SettingItem.Slider(
            R.string.scroller_height,
            min = Pref.ALPHABET_HEIGHT_MIN, max = Pref.ALPHABET_HEIGHT_MAX,
            get = { it.drawerAlphabetHeight },
            set = { viewModel.set(Pref.drawerAlphabetHeight, it) },
            display = { context.getString(R.string.opacity_percent, it) },
            preview = { p, v -> p.copy(drawerAlphabetHeight = v) }
        ).hiddenWhen(::noLetterColumn).searchableBy(R.string.drawer_scrollbar).nested(2),
        SettingItem.Slider(
            R.string.scroller_width,
            min = Pref.ALPHABET_WIDTH_MIN, max = Pref.ALPHABET_WIDTH_MAX,
            get = { it.drawerAlphabetWidth },
            set = { viewModel.set(Pref.drawerAlphabetWidth, it) },
            display = { context.getString(R.string.padding_dp_value, it) },
            preview = { p, v -> p.copy(drawerAlphabetWidth = v) },
            note = { context.getString(R.string.scroller_width_note) }
        ).hiddenWhen(::noLetterColumn).searchableBy(R.string.scroller_width_keywords).nested(2)
    )

    private fun touch(): List<SettingItem> = listOf(
        // J1: the same order as the A-Z list's letters: the letter by
        // the finger, vibrate, then the side. Hiding is the plain
        // scrollbar's too, so it is out of the letters' own rows.
        SettingItem.Toggle(
            R.string.letters_bubble,
            get = { it.drawerAlphabetBubble },
            set = { viewModel.set(Pref.drawerAlphabetBubble, it) }
        ).hiddenWhen(::noLetterColumn).searchableBy(R.string.drawer_scrollbar).nested(2),
        SettingItem.Toggle(
            R.string.letters_vibrate,
            get = { it.drawerAlphabetHaptic },
            set = { viewModel.set(Pref.drawerAlphabetHaptic, it) }
            // Nebula: the scrollbar's thumb ticks at each letter
            // too, so the switch shows for either style.
        ).hiddenWhen(::noScrollbar).searchableBy(R.string.drawer_scrollbar).nested(2)
    )

    private fun side(): SettingItem = rows.choice(
        R.string.letters_side, DrawerScrollSide.entries,
        { it.drawerScrollSide }, { EnumLabels.of(it) }
    ) { viewModel.set(Pref.drawerScrollSide, it) }.hiddenWhen(::noScrollbar)
        .searchableBy(R.string.drawer_scrollbar).nested()
}
