package com.supernova.launcher.ui.settings

// Nebula: a settings search typed as a sentence ("change font", "make icons
// bigger", "turn off feed"), where one word no setting has emptied the
// results. Read only once the query finds nothing, as typed and with its
// typos put right (SettingsSearchIndex.find), so these words still count
// wherever they lead somewhere: "turn off animations" is a row. As in
// SearchSynonyms, every language's words are in the one list, lowercase and
// without accents.
internal object SearchPhrase {

    // Words that say something is to be changed, or only hold the sentence together.
    private val FILLERS = setOf(
        "a", "an", "the", "my", "to", "in", "on", "of", "for", "from", "with", "and", "is", "are", "it", "its",
        "i", "me", "how", "do", "does", "can", "want", "where", "what", "when", "please", "all", "every",
        "change", "set", "make", "turn", "get", "use", "put", "add", "give", "choose", "pick", "edit", "adjust",
        // Norwegian.
        "en", "ei", "et", "min", "mitt", "mine", "til", "på", "av", "og", "med", "jeg", "meg", "hvordan", "kan",
        "vil", "hvor", "alle", "endre", "bytt", "bytte", "sett", "sette", "gjør", "gjøre", "få", "bruk", "bruke",
        "velg", "velge", "legg", "legge"
    )

    // Words for a thing on or off. They go last: which way to turn it is
    // said, but the row is named by the thing.
    private val SWITCHES = setOf(
        "show", "hide", "remove", "delete", "enable", "disable", "stop", "off", "no", "without",
        "vis", "vise", "skjul", "skjule", "fjern", "fjerne", "slett", "slå", "skru", "deaktiver", "stopp", "uten",
        "ingen"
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
