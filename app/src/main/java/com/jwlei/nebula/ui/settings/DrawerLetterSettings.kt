package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.AllFolders
import com.jwlei.nebula.ui.DrawerFolderPlace
import com.jwlei.nebula.ui.DrawerLetters
import com.jwlei.nebula.ui.DrawerScrollStyle
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.DrawerTabOrder
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.LetterGroups
import com.jwlei.nebula.ui.LetterPlace

// Nebula: the App drawer page's rows about its list by letter (DrawerLetters),
// where its folders go (DrawerFolderPlace), and what its scrollbar does. Most
// are in Pref.drawerExtras, with the drawer dock and the tabs' orders, so each
// write, a reset's too, starts from the current prefs and changes its value alone.
internal class DrawerLetterSettings(
    private val prefs: () -> LauncherPrefs,
    private val write: (List<PrefWrite<*>>) -> Unit,
    private val pickChoice: (Choice) -> Unit,
    private val text: (Int) -> String,
    private val sp: (Int) -> String,
    private val besideTabs: () -> Boolean
) {

    constructor(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions) : this(
        prefs = { viewModel.state.value.prefs },
        write = { viewModel.setAll(it) },
        pickChoice = actions.pickChoice,
        text = { context.getString(it) },
        sp = { context.getString(R.string.label_size_value, it) },
        besideTabs = viewModel::allBesideTabs
    )

    // In Order, under Sort order and its button.
    fun order(): List<SettingItem> = listOf(grouped(), headingSize(), first(), line(), folders())

    private fun grouped(): SettingItem = SettingItem.Toggle(
        R.string.drawer_group_letters,
        get = { DrawerLetters.of(it).grouped },
        set = { on -> edit { copy(grouped = on) } },
        subtitle = R.string.drawer_group_letters_summary
    ).hiddenWhen(::paged).blockedWhen {
        R.string.needs_sort_not_custom.takeIf { _ -> it.drawer.drawerSort == DrawerSort.CUSTOM }
    }

    private fun headingSize(): SettingItem = SettingItem.Slider(
        R.string.letter_heading_size,
        min = DrawerLetters.HEADING_MIN, max = DrawerLetters.HEADING_MAX,
        get = { DrawerLetters.of(it).headingSp },
        set = { edit { copy(headingSp = it) } },
        display = sp,
        preview = { p, v -> DrawerLetters.with(p) { copy(headingSp = v) } }
    ).hiddenWhen(::noHeadings).nested()

    private fun first(): SettingItem = letterFirstRow(
        text,
        get = { DrawerLetters.of(it).first },
        put = { p, first -> DrawerLetters.with(p) { copy(first = first) } },
        save = { first -> edit { copy(first = first) } }
    ).hiddenWhen(::noRanks).nested()

    // Beside the bar above and not a level under it: only a switch or a row
    // can have rows under it (orphanNests).
    private fun line(): SettingItem = letterLineRow(
        get = { DrawerLetters.of(it).line },
        save = { on -> edit { copy(line = on) } }
    ).hiddenWhen {
        noRanks(it) ?: dependsOn(R.string.letter_first, DrawerLetters.of(it).first == LetterGroups.ALL)
    }.nested()

    private fun folders(): SettingItem = SettingItem.Row(
        R.string.folder_place,
        subtitle = {
            // All can have its own (AllFolders), which this then isn't for.
            val own = AllFolders.of(it, besideTabs()) != AllFolders.AS_SET
            listOfNotNull(placeLabel(DrawerFolderPlace.of(it), it), R.string.folder_place_not_all.takeIf { own })
                .joinToString(" · ", transform = text)
        },
        onClick = {
            val now = prefs()
            val places = placesOffered(now)
            pickChoice(
                Choice(
                    R.string.folder_place, places.map { text(placeLabel(it, now)) },
                    places.indexOf(DrawerFolderPlace.of(now)), onPick = { putFolders(places[it]) }
                )
            )
        }
    ).resettable(RowReset.of({ DrawerFolderPlace.of(it) }, ::putFolders)).blockedWhen {
        // Dragged, the main list has its folders where they were put. Until
        // then a Custom order is by name, folders placed as set here.
        val dragged = it.drawer.drawerSort == DrawerSort.CUSTOM && !DrawerExtras.of(it).orderOf(null).isNullOrEmpty()
        R.string.needs_sort_not_custom.takeIf { _ -> dragged }
    }

    // Under Scrollbar, whichever its style; keeping their room is for the
    // letters, the only one the list leaves any.
    fun hiding(): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.scroller_hide,
            get = { it.drawer.drawerAlphabetAutoHide },
            set = { write(listOf(PrefWrite(Pref.drawerAlphabetAutoHide, it))) },
            subtitle = R.string.scroller_hide_summary
            // What it was called before its last name.
        ).searchableBy(R.string.was_letters_hide).hiddenWhen(::noScrollbar),
        SettingItem.Toggle(
            R.string.letters_room,
            get = { DrawerLetters.of(it).keepRoom },
            set = { on -> edit { copy(keepRoom = on) } },
            subtitle = R.string.letters_room_summary
        ).hiddenWhen {
            noLetterColumn(it) ?: needsOn(R.string.scroller_hide, !it.drawer.drawerAlphabetAutoHide)
        }.nested()
    )

    // Among the letter column's own rows, which hide together.
    fun column(): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.letters_marks,
            get = { DrawerLetters.of(it).marks },
            set = { on -> edit { copy(marks = on) } },
            subtitle = R.string.letters_marks_summary
        ),
        SettingItem.Row(
            R.string.letter_place,
            subtitle = { text(EnumLabels.of(DrawerLetters.of(it).place)) },
            onClick = {
                pickChoice(
                    Choice(
                        R.string.letter_place, LetterPlace.entries.map { text(EnumLabels.of(it)) },
                        DrawerLetters.of(prefs()).place.ordinal,
                        onPick = { at -> edit { copy(place = LetterPlace.entries[at]) } }
                    )
                )
            }
        ).resettable(RowReset.of({ DrawerLetters.of(it).place }) { place -> edit { copy(place = place) } }),
        SettingItem.Toggle(
            R.string.letters_fade,
            get = { DrawerLetters.of(it).fadeOthers },
            set = { on -> edit { copy(fadeOthers = on) } },
            subtitle = R.string.letters_fade_summary
        )
    ).map { it.hiddenWhen(::noLetterColumn).nested() }

    private fun edit(change: DrawerLetters.() -> DrawerLetters) =
        write(listOf(PartWrite.extras(prefs()) { copy(letters = letters.change()) }))

    private fun putFolders(place: DrawerFolderPlace) {
        val then = DrawerFolderPlace.with(prefs(), place)
        val at = DrawerLetters.of(then)
        write(
            listOf(
                PrefWrite(Pref.drawerFoldersFirst, then.drawer.drawerFoldersFirst),
                PartWrite.extras(prefs()) {
                    copy(letters = letters.copy(foldersLead = at.foldersLead, foldersLast = at.foldersLast))
                }
            )
        )
    }

    companion object {

        // With no letters to put a folder at, every place but the top is after
        // the apps: offered once, as the one already picked, so a list that gets
        // its letters back has the folders where they were.
        fun placesOffered(prefs: LauncherPrefs): List<DrawerFolderPlace> {
            val atLetter = DrawerFolderPlace.of(prefs).takeIf { it != DrawerFolderPlace.TOP }
                ?: DrawerFolderPlace.LETTER_SORTED
            return if (DrawerLetters.lettered(prefs)) {
                DrawerFolderPlace.entries
            } else {
                listOf(DrawerFolderPlace.TOP, atLetter)
            }
        }

        @StringRes
        fun placeLabel(place: DrawerFolderPlace, prefs: LauncherPrefs): Int =
            if (place == DrawerFolderPlace.TOP || DrawerLetters.lettered(prefs)) {
                EnumLabels.of(place)
            } else {
                R.string.folder_place_after
            }
    }
}

private fun paged(prefs: LauncherPrefs) =
    dependsOn(R.string.drawer_style, prefs.drawer.drawerStyle == DrawerStyle.PAGED_GRID)

// These rows are for every list of the drawer: All's, and the other tabs' while
// they go their own way (DrawerTabOrder). What keeps such a row away is what
// keeps it from All's, and only while no other list has a use for it.
private fun everyList(
    prefs: LauncherPrefs,
    keepsAway: (LauncherPrefs) -> SettingItem.HiddenBy?
): SettingItem.HiddenBy? {
    val tabs = DrawerTabOrder.stored(prefs)
    return keepsAway(prefs)?.takeUnless { keepsAway(tabs.over(prefs)) == null }
}

// What keeps the rows about the scrollbar away, whichever its style.
internal fun noScrollbar(prefs: LauncherPrefs) = everyList(prefs, ::noBar)

// What keeps the letter column's own rows away.
internal fun noLetterColumn(prefs: LauncherPrefs) = everyList(prefs, ::noColumn)

// And the plain bar's: the letters have rows of their own for the same.
internal fun noPlainBar(prefs: LauncherPrefs) = everyList(prefs) {
    noBar(it) ?: dependsOn(R.string.scroller_style, noColumn(it) == null)
}

// One list's, prefs being the ones it goes by.
internal fun noBar(prefs: LauncherPrefs) = paged(prefs)
    ?: needsOn(R.string.drawer_scrollbar, !prefs.drawer.drawerFastScroller)

// Last, a list that is by use or date has no letters to go by until it is
// grouped by them, and the plain bar stands in (AlphabetLook.lettered).
private fun noColumn(prefs: LauncherPrefs) = noBar(prefs)
    ?: dependsOn(R.string.scroller_style, prefs.drawer.drawerScrollStyle != DrawerScrollStyle.ALPHABET)
    ?: needsOn(R.string.drawer_group_letters, !DrawerLetters.lettered(prefs))

// What keeps the rows about the headings away: what DrawerLetters.headed asks.
private fun noHeadings(prefs: LauncherPrefs) = everyList(prefs, ::notHeaded)

private fun notHeaded(prefs: LauncherPrefs) = paged(prefs)
    ?: dependsOn(R.string.drawer_sort, prefs.drawer.drawerSort == DrawerSort.CUSTOM)
    ?: needsOn(R.string.drawer_group_letters, !DrawerLetters.of(prefs).grouped)

// And the rows about what goes first in a letter: a sort by name has nothing to put there.
private fun noRanks(prefs: LauncherPrefs) = everyList(prefs) {
    notHeaded(it) ?: dependsOn(R.string.drawer_sort, !it.drawer.drawerSort.ranks)
}
