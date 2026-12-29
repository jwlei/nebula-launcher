package com.supernova.launcher.ui.settings

// Nebula: a settings search typed as a sentence ("change font", "make icons
// bigger", "turn off the feed"), where one word no setting has emptied the
// results. The small words are never searched for (typed). The rest is
// read only once the query finds no row by its name or its words, as typed
// and with its typos put right (SettingsSearchIndex.find), so those words
// still count wherever they lead somewhere: "turn off animations" is a row.
// As in SearchSynonyms, every language's words are in the one list, lowercase
// and without accents.
internal object SearchPhrase {

    // Words that only hold a sentence together. As plain letters they are in
    // half the rows ("the" in Theme, "in" in Icons, "how" in Show), so a query
    // with one found the rows that happen to hold it: "hide the dock" was the
    // drawer dock's switch alone, once named Show the drawer dock.
    private val SMALL = setOf(
        "a", "an", "the", "my", "your", "to", "in", "on", "of", "at", "by", "for", "from", "with", "and", "or", "is",
        "are", "it", "its", "this", "that", "which", "i", "me", "how", "do", "does", "can",
        // Norwegian. Not "av", which is the off of "slå av" more often than an of.
        "en", "ei", "et", "den", "det", "min", "mitt", "mine", "til", "på", "og", "eller", "med", "fra", "er", "som",
        "jeg", "meg", "hvordan", "kan"
    )

    // The one a Japanese keyboard types.
    private const val WIDE_SPACE = '\u3000'

    // Words that say something is to be changed.
    private val FILLERS = SMALL + setOf(
        "want", "where", "what", "when", "please", "all", "every",
        "change", "set", "make", "turn", "get", "use", "put", "add", "give", "choose", "pick", "edit", "adjust",
        // Norwegian. "slå" and "skru" are the turn of "slå av", as "turn" above.
        "vil", "hvor", "alle", "endre", "bytt", "bytte", "sett", "sette", "gjør", "gjøre", "få", "bruk", "bruke",
        "velg", "velge", "legg", "legge", "slå", "skru"
    )

    // The words a query is searched by, folded: all but the small ones, so
    // "hide the dock" is looked for as "hide dock". A query of nothing else
    // stays as typed, since "a" and "in" are also how a word being typed begins.
    fun typed(query: String): List<String> {
        val words = SettingsSearchIndex.fold(query.trim()).split(' ', WIDE_SPACE).filter { it.isNotEmpty() }
        return words.filter { it !in SMALL }.ifEmpty { words }
    }

    // Words for a thing on or off. They go last: which way to turn it is
    // said, but the row is named by the thing.
    private val SWITCHES = setOf(
        "show", "hide", "remove", "delete", "enable", "disable", "stop", "off", "no", "without",
        "vis", "vise", "skjul", "skjule", "fjern", "fjerne", "slett", "av", "deaktiver", "stopp", "uten", "ingen"
    )

    // Shorter and shorter forms of the query: without the words that find
    // nothing alone, then without the fillers, then without the switches.
    // One with no word left that names a thing isn't tried: "turn off zebra"
    // is no search for everything that turns off.
    fun shorter(words: List<String>, finds: (String) -> Boolean): List<String> {
        val known = words.filter(finds)
        val plain = known - FILLERS
        val bare = plain - SWITCHES
        if (bare.isEmpty()) return emptyList()
        return listOf(known, plain, bare).distinct().filter { it != words }.map { it.joinToString(" ") }
    }
}
