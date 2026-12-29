package com.supernova.launcher.ui.settings

// Nebula: how the settings search reads a query and orders what it finds
// (SettingsSearchIndex). Each typed word is matched on its own, as itself,
// without a plural s, or as one of its everyday synonyms (SearchSynonyms),
// so "transparent dock" and "bigger icons" find their rows (U25). The order:
// - a page of the main list whose title holds the query, then a link whose
//   title starts with it (#37: "dock" lists the Dock page first; the Drawer
//   dock link, which only holds the word, comes after the Dock page's rows);
// - by title: starts with the query's first word, starts with its letters,
//   holds every word, has the query as typed among the row's own words (an
//   older name, or those people type for it: "home button"), holds every word
//   with the help of those, holds some, the rest;
// - within those, the rows that work now before those another setting greys;
// - then found without the description before found by it;
// - then by the page's name: is one of the words, starts with the first,
//   holds one (C2: "dock" lists the dock's rows before the drawer dock's);
// - after all of those, a Japanese row found by how it is read, in kana or
//   romaji (ReadingMatch).
internal object SearchMatch {

    // The query's words, each as the forms it is looked for in.
    // Without the ones that only hold a sentence together (SearchPhrase.typed).
    fun words(query: String): List<List<String>> = SearchPhrase.typed(query).map(::forms)

    // A word, its singular, and the words listed for either. A word still
    // being typed takes the synonyms of the words it starts, once it is
    // long enough to say which.
    fun forms(word: String): List<String> {
        val singular = word.removeSuffix("s").takeIf { word.length >= MIN_PLURAL && it != word }
        val own = listOfNotNull(word, singular)
        val synonyms = SearchSynonyms.WORDS
            .filterKeys { key -> key in own || (word.length >= MIN_PREFIX && key.startsWith(word)) }
            .values.flatten()
        return (own + synonyms).distinct()
    }

    // Whether every word is somewhere in text (folded): a label of its own,
    // such as Changed settings, which is no catalogue row.
    fun finds(query: String, text: String): Boolean {
        val folded = SettingsSearchIndex.fold(text)
        val words = words(query)
        return words.isNotEmpty() && words.all { ReadingMatch.holds(folded, it) }
    }

    // What a hit is a way to, besides a row: a page of the main list, or a
    // link on another page.
    enum class Lead { NONE, LINK, PAGE }

    // How a row was found, and whether it is greyed now.
    class Found(val words: List<List<String>>, val byDescription: Boolean = false, val greyed: Boolean = false)

    // Lower comes first. title, page and own, the row's own words, are folded.
    fun rank(title: String, page: String, own: String, found: Found, lead: Lead): Int {
        val words = found.words
        val titleRank = titleRank(title, own, words)
        val leads = when (lead) {
            Lead.PAGE -> titleRank <= TITLE_HOLDS
            Lead.LINK -> titleRank == TITLE_STARTS_WORD
            Lead.NONE -> false
        }
        if (leads && !found.byDescription) return titleRank
        return LINKS + titleRank * TITLE_STEP + (if (found.greyed) GREYED else 0) +
            (if (found.byDescription) DESCRIPTION else 0) + pageRank(page, words)
    }

    private fun titleRank(title: String, own: String, words: List<List<String>>): Int {
        val inTitle = words.count { forms -> forms.any(title::contains) }
        return when {
            inTitle == words.size && words.first().any { startsAsWord(title, it) } -> TITLE_STARTS_WORD
            inTitle == words.size && words.first().any(title::startsWith) -> TITLE_STARTS
            inTitle == words.size -> TITLE_HOLDS
            words.joinToString(" ") { it.first() } in own -> TITLE_AS_SAID
            words.all { forms -> forms.any { it in title || it in own } } -> TITLE_WITH_OWN
            inTitle > 0 -> TITLE_SOME
            else -> TITLE_NONE
        }
    }

    private fun pageRank(page: String, words: List<List<String>>): Int = when {
        words.any { forms -> page in forms } -> PAGE_IS
        words.first().any(page::startsWith) -> PAGE_STARTS
        words.any { forms -> forms.any(page::contains) } -> PAGE_HOLDS
        else -> PAGE_NONE
    }

    // "automatic backups" starts with the word "automatic";
    // "automatically close" only with its letters.
    private fun startsAsWord(title: String, word: String): Boolean =
        title.startsWith(word) && (title.length == word.length || !title[word.length].isLetterOrDigit())

    // Nebula: the letters of label that the words were found by, for the
    // results to embolden: each word's first form that the label holds, a
    // synonym too ("transparent" marks Opacity), or what is read as the word.
    // None where folding changed the label's length, since the places would no
    // longer line up.
    fun marks(label: String, words: List<List<String>>): List<IntRange> {
        val folded = SettingsSearchIndex.fold(label)
        if (folded.length != label.length) return emptyList()
        return words.flatMap { forms ->
            val written = forms.firstNotNullOfOrNull { form ->
                folded.indexOf(form).takeIf { it >= 0 }?.let { it until it + form.length }
            }
            written?.let(::listOf) ?: ReadingMatch.of(folded, forms)?.ranges.orEmpty()
        }
    }

    // Nebula: whether typed is one typo off word, or off its start while it
    // is still being typed: a wrong letter, two swapped, one too many or one
    // missing. The first letter has to be right, which keeps "lock" off Dock.
    fun oneTypoOff(typed: String, word: String): Boolean =
        typed.length >= MIN_TYPO && typed[0] == word[0] && (
            oneEdit(typed, word) ||
                (typed.length - 1..typed.length + 1).any { it < word.length && oneEdit(typed, word.take(it)) }
            )

    // At most one edit apart: i is where the two first differ.
    private fun oneEdit(a: String, b: String): Boolean {
        val (short, long) = if (a.length <= b.length) a to b else b to a
        var i = 0
        while (i < short.length && short[i] == long[i]) i++
        // Whether the two are the same from these places on.
        fun same(s: Int, l: Int) =
            short.length - s == long.length - l && short.regionMatches(s, long, l, short.length - s)
        val swapped = i + 1 < short.length && short[i] == long[i + 1] && short[i + 1] == long[i]
        return when {
            long.length - short.length > 1 -> false
            short.length < long.length -> same(i, i + 1)
            i == short.length -> true
            else -> same(i + 1, i + 1) || (swapped && same(i + 2, i + 2))
        }
    }

    private const val MIN_TYPO = 4
    private const val MIN_PLURAL = 4
    private const val MIN_PREFIX = 4

    private const val TITLE_STARTS_WORD = 0
    private const val TITLE_STARTS = 1
    private const val TITLE_HOLDS = 2
    private const val TITLE_AS_SAID = 3
    private const val TITLE_WITH_OWN = 4
    private const val TITLE_SOME = 5
    private const val TITLE_NONE = 6
    private const val TITLE_STEP = 20
    private const val GREYED = 10
    private const val DESCRIPTION = 5
    private const val PAGE_IS = 0
    private const val PAGE_STARTS = 1
    private const val PAGE_HOLDS = 2
    private const val PAGE_NONE = 3
    // After the links to pages, whose ranks are their title ranks.
    internal const val LINKS = TITLE_NONE + 1

    // Past every rank there is.
    internal const val END = LINKS + (TITLE_NONE + 1) * TITLE_STEP
}
