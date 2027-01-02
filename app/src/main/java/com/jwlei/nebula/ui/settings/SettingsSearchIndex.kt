package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LauncherViewModel
import java.text.Normalizer

// A flat, resolved-string index over every catalogue row, built once and
// searched by plain substring, word by word. Matching is title + section
// title, plus the few extra words a row is given (SettingItem.searchableBy)
// where people would look for it by another name. Rows that match only
// with the help of their description line come after those (#218).
class SettingsSearchIndex internal constructor(val entries: List<Entry>) {

    class Entry(
        @StringRes val sectionTitleRes: Int,
        // The catalogue row the entry finds, for its title and visibility.
        val row: SettingItem,
        val sectionLabel: String,
        val itemLabel: String,
        // The "item section" haystack, folded (fold) once here so
        // per-keystroke matching allocates nothing per entry.
        haystack: String,
        // The row's fixed description, as shown, or "" for none.
        val description: String = ""
    ) {
        val haystack: String = fold(haystack)

        // Nebula: the title and the page alone, folded, for the ranking.
        internal val title: String = fold(itemLabel)
        internal val page: String = fold(sectionLabel)

        // Nebula: the words given it besides, an older name among them, for
        // the ranking. Not a color sheet's: they name what many pages have.
        internal val ownWords: String =
            if (row is SettingItem.StyleTarget) "" else this.haystack.removePrefix("$title $page")

        // Nebula: a page of the main list, not a row (MainPages).
        var isPage: Boolean = false
            private set

        fun asPage(): Entry = apply { isPage = true }

        // What is set on a linked page (SettingItem.findsInside) leads there
        // only by its whole name ("new folder"): a longer one that holds the
        // words ("Hide its apps from All", for "hide apps") is found as a row is.
        private fun lead(words: List<List<String>>): SearchMatch.Lead = when {
            isPage -> SearchMatch.Lead.PAGE
            row is SettingItem.SectionLink && (!inside || SearchPhrase.typed(title) == words.map { it.first() }) ->
                SearchMatch.Lead.LINK
            else -> SearchMatch.Lead.NONE
        }

        internal fun rank(words: List<List<String>>, byDescription: Boolean, prefs: LauncherPrefs): Int =
            SearchMatch.rank(title, page, ownWords, SearchMatch.Found(words, byDescription, greyed(prefs)), lead(words))

        internal fun readingRank(words: List<List<String>>, prefs: LauncherPrefs): Int =
            ReadingMatch.rank(title, SearchMatch.Found(words, greyed = greyed(prefs)))

        private fun greyed(prefs: LauncherPrefs) = row.waitingOn(prefs) != null || row.blockedBy(prefs) != null

        @get:StringRes
        val itemTitleRes: Int get() = row.title

        // Nebula: which of its page's rows it is, and the card it stands on
        // where the page has the same title on another ("" where it hasn't),
        // so three Borders on Theme are three hits that say whose they are; or
        // the row over it that its short title leans on (SettingItem.partOf).
        var spot: RowSpot = RowSpot(row.title)
            private set
        var card: String = ""
            private set

        // Nebula: a control in the row's sheet or dialog, listed by its own
        // name (SettingItem.searchTitles): the row's name, which its line
        // says, as every part's colours have a Gradient. "" for a row itself.
        internal var holder: String = ""
        internal val inside: Boolean get() = holder.isNotEmpty()

        fun at(spot: RowSpot, card: String): Entry = apply {
            this.spot = spot
            this.card = card
        }

        // Nebula: the rows it hangs under on its page (SearchHeads.over).
        internal var under: List<SettingItem> = emptyList()
            private set

        internal fun under(rows: List<SettingItem>): Entry = apply { under = rows }

        // The description's lowercased words, matched from their start.
        internal val descriptionWords: List<String> =
            fold(description).split(WORD_BREAK).filter { it.isNotEmpty() }

        // The setting that hides the row now, if one does: the row is still
        // offered, and the hit names that setting and leads to it (#133).
        fun hiddenBy(prefs: LauncherPrefs): SettingItem.HiddenBy? = row.hiddenBy(prefs)

        internal fun describedBy(word: String): Boolean =
            word.length >= MIN_DESCRIPTION_WORD && word !in STOP_WORDS &&
                descriptionWords.any { it.startsWith(word) }
    }

    // A found entry; byDescription when its description line was needed
    // to match, so the hit can show that line.
    // Nebula: leads for a page the query names, or a link to one, which the
    // results list before any page's rows (SearchMatch.rank).
    class Hit(val entry: Entry, val byDescription: Boolean, val leads: Boolean = false)

    // Nebula: what a query found, and the query it was found by where that
    // isn't the one typed (a typo put right, words left out), else null.
    class Found(val hits: List<Hit>, val corrected: String?) {
        // Whether a row was found by its name or its words, not only by a
        // word in its description.
        internal val byName: Boolean get() = hits.any { !it.byDescription }
    }

    // Nebula: search, forgiving one typo a word, and only when the query as
    // typed finds no row by its name or its words: looser matching on every
    // query would lengthen lists that are long already. A word that finds
    // nothing on its own becomes the index's word it is one typo off
    // (SearchMatch.oneTypoOff), a whole word before one still being typed,
    // then the shorter, then the commoner one. Nothing found that way either,
    // the words that find nothing and those that only make it a sentence are
    // left out (SearchPhrase). A query that finds rows by their descriptions
    // alone goes the same way, to the first form that finds one by name
    // ("turn off labels" is two rows that say "off" in passing, "labels" the
    // rows meant), and keeps what it found where none does.
    // beside: the names of rows the results list that are on no page here
    // (Changed settings, Launcher style). One found is something found, and
    // their words are put right too, though one can still be a typo for a
    // page's row, where it finds nothing with the rest ("changed dock").
    fun find(query: String, prefs: LauncherPrefs, beside: List<String> = emptyList()): Found {
        val exact = Found(search(query, prefs), null)
        if (exact.byName || named(query, beside)) return exact
        val typed = SearchPhrase.typed(query)
        val righted = listOf(righted(typed, prefs, beside), righted(typed, prefs, emptyList()))
        val loosened = righted.map { it.joinToString(" ") } +
            (righted + listOf(typed)).flatMap { words -> SearchPhrase.shorter(words) { known(it, prefs, beside) } }
        val others = loosened.distinct().asSequence().mapNotNull { found(it, prefs, beside) }
        return others.firstOrNull { it.byName || named(it.corrected.orEmpty(), beside) }
            ?: exact.takeIf { it.hits.isNotEmpty() } ?: others.firstOrNull() ?: exact
    }

    private fun named(words: String, beside: List<String>) = beside.any { SearchMatch.finds(words, it) }

    private fun known(words: String, prefs: LauncherPrefs, beside: List<String>): Boolean =
        search(words, prefs).isNotEmpty() || named(words, beside)

    // What other words than the typed ones find, or null for nothing.
    private fun found(words: String, prefs: LauncherPrefs, beside: List<String>): Found? =
        Found(search(words, prefs), words).takeIf { it.hits.isNotEmpty() || named(words, beside) }

    // The query with each word that finds nothing put right where it can be.
    private fun righted(typed: List<String>, prefs: LauncherPrefs, beside: List<String>): List<String> {
        val others = beside.flatMap { fold(it).split(WORD_BREAK) }.filter { it.isNotEmpty() }
        return typed.map { word -> word.takeIf { known(it, prefs, beside) } ?: nearest(word, others) ?: word }
    }

    // The words the index can be searched by, each with how many rows hold it.
    private val vocabulary: Map<String, Int> by lazy {
        val counts = HashMap<String, Int>()
        for (entry in entries) {
            (entry.haystack.split(WORD_BREAK) + entry.descriptionWords).toSet()
                .filter { it.length >= MIN_DESCRIPTION_WORD && it !in STOP_WORDS }
                .forEach { counts[it] = (counts[it] ?: 0) + 1 }
        }
        // Nebula: a synonym only where a word it stands for is in the index:
        // the list has more than one language, and a typo isn't put right to
        // a word that finds nothing in this one.
        SearchSynonyms.WORDS
            .filterValues { words -> words.any { word -> entries.any { word in it.haystack } } }
            .keys.forEach { counts.putIfAbsent(it, 1) }
        counts
    }

    private fun nearest(word: String, others: List<String>): String? =
        (vocabulary.keys + others).filter { SearchMatch.oneTypoOff(word, it) }
            .minWithOrNull(
                // Longer by two letters or more is a word still being typed;
                // the shorter word finds what the longer would, and more.
                compareBy({ it.length - word.length > 1 }, { it.length }, { -(vocabulary[it] ?: 1) })
            )

    fun search(query: String, prefs: LauncherPrefs, limit: Int = Int.MAX_VALUE): List<Hit> {
        // Each word on its own, so "dock labels" finds the Dock page's
        // Icon labels: a row's title doesn't repeat its page's name.
        // Nebula: each in any of its forms, and the hits ranked (SearchMatch),
        // a row that others hang under before them (SearchHeads).
        val words = SearchMatch.words(query)
        if (words.isEmpty()) return emptyList()
        val found = ArrayList<Pair<Hit, Int>>()
        for (entry in entries) {
            // visibleIf is what no setting can change (Android version,
            // work apps): a row it rules out isn't offered (#126).
            if (!entry.row.visibleIf(prefs)) continue
            val byTitle = words.all { forms -> forms.any(entry.haystack::contains) }
            if (byTitle || words.all { forms -> forms.any { entry.haystack.contains(it) || entry.describedBy(it) } }) {
                val rank = entry.rank(words, byDescription = !byTitle, prefs)
                found += Hit(entry, byDescription = !byTitle, leads = rank < SearchMatch.LINKS) to rank
            } else if (words.all { ReadingMatch.holds(entry.haystack, it) }) {
                found += Hit(entry, byDescription = false) to entry.readingRank(words, prefs)
            }
        }
        // Nebula: a page linked from two pages is one hit, the first (U12).
        val links = HashSet<Int>()
        return SearchHeads.first(found.sortedBy { it.second }.map { it.first }, words).withoutRepeats(words)
            .filter { it.entry.row !is SettingItem.SectionLink || links.add(it.entry.row.title) }
            .take(limit)
    }

    // Nebula: a color sheet found by the name of what it sets is that one hit
    // ("Opacity"), not the row that opens it as well, by its words.
    private fun List<Hit>.withoutRepeats(words: List<List<String>>): List<Hit> {
        val inside = filter { it.entry.inside && it.entry.row is SettingItem.StyleTarget }.map { it.entry.row }.toSet()
        return filterNot { hit ->
            !hit.entry.inside && hit.entry.row in inside &&
                words.none { ReadingMatch.holds(hit.entry.title, it) }
        }
    }

    // Nebula: every row that isn't at its default (RowReset.changed), in
    // catalogue order, each once though search finds some by more names:
    // the list a search with nothing typed shows. fresh: a fresh install's.
    // Only what was set and does something: not a row another setting hides,
    // greys or holds back, whose value waits unseen, nor one that only follows
    // the choice over it (SettingItem.movedBy).
    fun changed(prefs: LauncherPrefs, fresh: LauncherPrefs): List<Hit> {
        val seen = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<SettingItem, Boolean>())
        return entries
            .filter { seen.add(it.row) && RowReset.stands(it.row, prefs, fresh) }
            .map { Hit(it, byDescription = false) }
    }

    // Nebula: every row that reads differently in two setups, each once, but for
    // one that a setting hides in both. A row that keeps its value for its
    // own page (a surface's style) is asked as it is for a reset.
    fun differing(a: LauncherPrefs, b: LauncherPrefs): List<Entry> {
        val seen = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<SettingItem, Boolean>())
        return entries.filter { entry ->
            seen.add(entry.row) && RowReset.pending(listOf(entry.row), a, b).isNotEmpty() &&
                (entry.hiddenBy(a) == null || entry.hiddenBy(b) == null)
        }
    }

    companion object {

        private val WORD_BREAK = Regex("[^\\p{L}\\p{M}\\p{N}]+")

        // Nebula: lowercased, without accents, and ß as ss, on both sides,
        // so "grosse" finds Größe and "ecran" finds Écran. Not å, a letter of
        // its own as æ and ø are: as an a, "lås" was in every "Plassering".
        // Only the accents of European letters: the marks of other scripts are
        // letters there, が from か and the vowels of Thai and Hindi.
        internal fun fold(text: String): String =
            Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
                .replace("a\u030A", "å")
                .filterNot { it in ACCENTS }
                .replace("ß", "ss")
                .let { Normalizer.normalize(it, Normalizer.Form.NFC) }

        private val ACCENTS = '\u0300'..'\u036F'

        // Short and filler words would pull in most descriptions.
        private const val MIN_DESCRIPTION_WORD = 3
        private val STOP_WORDS = setOf(
            "the", "and", "for", "you", "your", "its", "with", "from",
            "when", "while", "into", "onto", "are", "will", "than", "then"
        )

        // Nebula: the texts with more words an entry is found by: its row's
        // own and its old name, and those for the title it is listed under,
        // which for a control inside the row is the control's (SearchWords):
        // the words given the row itself are not that one's.
        internal fun wordsOf(item: SettingItem, @StringRes title: Int): List<Int> =
            item.keywords.takeIf { title == item.title }.orEmpty() +
                listOfNotNull(OldNames.of(item.title)) + SearchWords.of(title)

        // Nebula: the name an entry is listed by: a row's in full, away from
        // the label over it, or that of a control inside the row.
        @StringRes
        internal fun nameOf(item: SettingItem, @StringRes title: Int): Int =
            if (title == item.title) item.fullName else title

        // Built from the declarative catalogue with inert Actions: the index
        // needs only titles and visibility, never behavior. Every row is
        // indexed; search() drops the ones visibleIf rules out, and keeps
        // the ones a setting hides, to name that setting (#126, #133).
        fun build(context: Context, viewModel: LauncherViewModel): SettingsSearchIndex {
            val actions = SettingsCatalogue.Actions()
            val sections = SettingsCatalogue.sections(context, viewModel, actions) +
                SettingsCatalogue.styleSection(context, viewModel, actions)
            val entries = buildList {
                addAll(MainPages.entries(context::getString))
                sections.forEach { addAll(rows(it.title, it.items, context::getString)) }
                // Nebula: what is set on the home screen, on no page here: a
                // hit opens the nearest one, at its top.
                HowToRow.POINTERS.forEach {
                    val row = HowToRow.row(context, it.what)
                    add(entry(context::getString, it.page, row, it.what.title).at(RowSpot(0), ""))
                }
            }
            return SettingsSearchIndex(entries)
        }

        // Nebula: a page's rows as entries, in the texts that text gives. Apart
        // from build, which needs a phone, so that the tests make their index
        // the same way from the texts the app ships.
        internal fun rows(@StringRes page: Int, items: List<SettingItem>, text: (Int) -> String): List<Entry> {
            val cards = RowSpot.cards(items)
            val over = SearchHeads.over(items)
            return items.filter(::isListed).flatMap { item ->
                (listOf(item.title) + item.searchTitles).map { titleRes ->
                    entry(text, page, item, titleRes)
                        .at(RowSpot.of(item, items), cards[item]?.let(text).orEmpty())
                        .under(over[item].orEmpty())
                }
            }
        }

        // Preview headers carry no title and aren't rows; group labels and
        // accordion toggles aren't settings.
        private fun isListed(item: SettingItem): Boolean = item.title != 0 &&
            item !is SettingItem.Header && item !is SettingItem.Accordion &&
            !(item is SettingItem.Row && (item.look.label || item.elsewhere))

        // A row's inner controls are listed under their own names but lead to
        // the row that holds them; the row's description is the row's own,
        // not theirs.
        private fun entry(
            text: (Int) -> String, @StringRes page: Int, item: SettingItem, @StringRes titleRes: Int
        ): Entry {
            val itemLabel = text(nameOf(item, titleRes))
            val sectionLabel = text(page)
            val keywords = wordsOf(item, titleRes).joinToString(" ") { text(it).lowercase() }
            val description = item.searchDescription.takeIf { it != 0 && titleRes == item.title }
            return Entry(
                sectionTitleRes = page,
                row = item,
                sectionLabel = sectionLabel,
                itemLabel = itemLabel,
                haystack = "${itemLabel.lowercase()} ${sectionLabel.lowercase()} $keywords",
                description = description?.let(text).orEmpty()
            ).apply { if (titleRes != item.title) holder = text(nameOf(item, item.title)) }
        }
    }
}
