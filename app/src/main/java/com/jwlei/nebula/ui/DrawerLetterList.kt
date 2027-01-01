package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LabelOrder
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs

// Nebula: a letter over what is under it in the drawer's list. sp: its text's
// size, kept with it so that another size is a change to the row.
// mark: what it stands over in place of a letter's items; letter is then its name.
internal data class LetterHeading(val letter: String, val sp: Int, val mark: SectionMark? = null) {
    val key: String get() = "letter/$letter"
}

// Nebula: the drawer's list set out by its letters (DrawerLetters,
// DrawerFolderPlace): the headings, the folders, and each letter's items in
// the drawer's sort. AppDrawerAdapter lists what this gives it.
// ranking: every app the drawer has, in its sort: read only to place the
// folders in a sort by use or date.
internal class DrawerLetterList(
    prefs: LauncherPrefs,
    private val now: Long = System.currentTimeMillis(),
    ranking: () -> List<LaunchableApp> = { emptyList() }
) {

    private val letters = DrawerLetters.of(prefs)
    private val place = DrawerFolderPlace.of(prefs)
    private val sort = prefs.drawer.drawerSort
    private val ranks: Map<LaunchableApp, Int> by lazy {
        ranking().withIndex().associate { (index, app) -> app to index }
    }

    val headed: Boolean = DrawerLetters.headed(prefs)

    // The folders are after every app, under no letter.
    val foldersLast: Boolean = place == DrawerFolderPlace.BOTTOM

    // What is read off an item of the list. apps: the app itself, or a folder's own.
    class Reads<T>(
        val name: (T) -> String,
        val letter: (T) -> String,
        val apps: (T) -> List<LaunchableApp>
    )

    // restStarts: the item that begins the rest of its letter, after the rows
    // that go first: a line goes over each (RestLine).
    class Rows(val items: List<Any>, val restStarts: Set<Any>)

    // The list's rows, or null where its letters change nothing and it is
    // laid out as Supernova has it. apps: in the drawer's sort. columns: the
    // list's own, which say how many apps the rows that go first hold.
    fun <T : Any> rows(apps: List<T>, folders: List<T>, reads: Reads<T>, columns: Int): Rows? {
        val leading = place == DrawerFolderPlace.LETTER_FIRST && !sort.ranks && folders.isNotEmpty()
        if (!headed && !leading) return Rows(apps + folders, emptySet()).takeIf { foldersLast && folders.isNotEmpty() }
        val above = folders.takeIf { place == DrawerFolderPlace.TOP }.orEmpty()
        val below = folders.takeIf { foldersLast }.orEmpty()
        val among = folders - above.toSet() - below.toSet()
        val (new, lettered) = apps.partition { headed && isNew(reads.apps(it)) }
        val groups = underLetters(lettered, among, reads, columns)
        return Rows(
            above + under(SectionMark.NEW, new) + groups.flatMap { (letter, group) ->
                if (headed) listOf(LetterHeading(letter, letters.headingSp)) + group.items else group.items
            } + under(SectionMark.FOLDERS, below),
            groups.mapNotNull { (_, group) -> group.restAt?.takeIf { letters.line }?.let(group.items::get) }.toSet()
        )
    }

    // Newest installed puts this week's installs over every letter, as the
    // search window's New / Updated has them first: under its letter each, the
    // newest were all over the list.
    private fun isNew(apps: List<LaunchableApp>): Boolean =
        sort == DrawerSort.INSTALL_DATE && apps.any { now - it.installTime in 0..SearchAppTabs.NEW_WINDOW_MS }

    // Items under a heading that is no letter.
    private fun under(mark: SectionMark, items: List<Any>): List<Any> {
        if (items.isEmpty()) return items
        return listOf(LetterHeading(mark.name, letters.headingSp, mark)) + items
    }

    private fun <T : Any> underLetters(
        apps: List<T>,
        folders: List<T>,
        reads: Reads<T>,
        columns: Int
    ): List<Pair<String, LetterGroups.Arranged<T>>> {
        val byName = AppDrawerAdapter.mergeByLabel(
            if (sort.ranks) LabelOrder.sorted(apps, label = reads.name) else apps,
            folders,
            descending = sort == DrawerSort.ALPHA_REVERSE,
            reads.name
        )
        val leading = if (place == DrawerFolderPlace.LETTER_FIRST) folders.toSet() else emptySet()
        return LetterGroups.of(
            byName,
            sorted = if (sort.ranks) ranked(apps, folders, reads) else byName,
            first = LetterGroups.First(if (sort.ranks) letters.first else LetterGroups.ALL, columns),
            leads = { it in leading },
            letterOf = reads.letter
        )
    }

    // The folders among apps sorted by use or date: each where the best
    // placed of its own apps is, just before that one if it is listed too. A
    // folder with none (it holds only folders) goes last.
    private fun <T> ranked(apps: List<T>, folders: List<T>, reads: Reads<T>): List<T> {
        if (folders.isEmpty()) return apps
        return (folders + apps)
            .map { item -> item to (reads.apps(item).mapNotNull(ranks::get).minOrNull() ?: Int.MAX_VALUE) }
            .sortedBy { (_, rank) -> rank }
            .map { (item, _) -> item }
    }

    // The letter column's sections, with those that have an icon: the folders
    // above or below every letter, the new apps, and the private space at the end.
    // firstFolder, privateSpace and new: where in the list they start, -1 for
    // nowhere.
    fun marked(
        sections: List<FastScrollMath.Section>,
        firstFolder: Int,
        privateSpace: Int,
        new: Int = -1
    ): List<FastScrollMath.Section> {
        if (!letters.marks) return sections
        // An order dragged by hand can have apps above the folders.
        val firstLetter = sections.firstOrNull()?.position ?: Int.MAX_VALUE
        val atEnd = foldersLast && firstFolder > (sections.lastOrNull()?.position ?: -1)
        val onTop = place == DrawerFolderPlace.TOP && firstFolder in 0 until firstLetter
        return buildList {
            if (onTop) add(FastScrollMath.Section(SectionMark.FOLDERS, firstFolder))
            if (new >= 0) add(FastScrollMath.Section(SectionMark.NEW, new))
            addAll(sections)
            // From their heading, where there is one.
            if (atEnd) add(FastScrollMath.Section(SectionMark.FOLDERS, if (headed) firstFolder - 1 else firstFolder))
            if (privateSpace >= 0) add(FastScrollMath.Section(SectionMark.PRIVATE, privateSpace))
        }
    }
}
