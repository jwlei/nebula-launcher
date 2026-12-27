package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Nebula: a settings search typed as a sentence. The small words are never
// searched for, and a query that finds rows by their descriptions alone goes
// on to its shorter forms (SearchPhrase, SettingsSearchIndex.find).
class SearchPhraseTest {

    @Test
    fun theSmallWordsAreLeftOutOfAQuery() {
        assertEquals(listOf("hide", "dock"), SearchPhrase.typed("hide the dock"))
        assertEquals(listOf("back", "up", "layout"), SearchPhrase.typed("  Back up my layout "))
        assertEquals(listOf("more", "apps", "dock"), SearchPhrase.typed("more apps in the dock"))
        assertEquals(listOf("sort", "most", "used"), SearchPhrase.typed("sort by most used"))
        assertEquals(listOf("etiketter", "startskjermen"), SearchPhrase.typed("etiketter på startskjermen"))
        assertEquals(listOf("round", "square", "icons"), SearchPhrase.typed("round or square icons"))
        // "how" is in every Show, and "do" in Dock.
        assertEquals(listOf("change", "font"), SearchPhrase.typed("How do I change the font"))
    }

    // "a" and "in" are also how a word being typed begins.
    @Test
    fun aQueryOfSmallWordsAloneStaysAsTyped() {
        assertEquals(listOf("in"), SearchPhrase.typed("in"))
        assertEquals(listOf("a"), SearchPhrase.typed("a"))
        assertEquals(listOf("the", "a"), SearchPhrase.typed("the a"))
        assertEquals(emptyList(), SearchPhrase.typed("  "))
    }

    // The words that say which way a switch goes are no small words: the
    // Norwegian "av" is the off of "slå av".
    @Test
    fun theWordsForOnAndOffStay() {
        assertEquals(listOf("turn", "off", "labels"), SearchPhrase.typed("turn off the labels"))
        assertEquals(listOf("slå", "av", "animasjoner"), SearchPhrase.typed("slå av animasjoner"))
        assertEquals(listOf("hide", "all", "apps"), SearchPhrase.typed("hide all my apps"))
    }

    @Test
    fun aSmallWordIsNotLookedForOrMarked() {
        assertEquals(SearchMatch.words("hide dock"), SearchMatch.words("hide the dock"))
        assertTrue(SearchMatch.finds("the changed settings", "Changed settings"))
        assertEquals(listOf(9..12), SearchMatch.marks("Show the feed", SearchMatch.words("the feed")))
    }

    @Test
    fun aSentenceGetsShorterByItsFillersThenItsSwitches() {
        assertEquals(listOf("off labels", "labels"), SearchPhrase.shorter(listOf("turn", "off", "labels")) { true })
        assertEquals(
            listOf("remove dock", "dock"),
            SearchPhrase.shorter(listOf("remove", "zebra", "dock")) { it != "zebra" }
        )
        // In Norwegian too: "slå" is the turn and "av" the off.
        assertEquals(
            listOf("av etiketter", "etiketter"), SearchPhrase.shorter(listOf("slå", "av", "etiketter")) { true }
        )
        // The small words go with the fillers, where one is all there is to leave out.
        assertEquals(listOf("font"), SearchPhrase.shorter(listOf("the", "font")) { true })
        // Nothing left that names a thing.
        assertEquals(emptyList(), SearchPhrase.shorter(listOf("turn", "off", "zebra")) { it != "zebra" })
        assertEquals(emptyList(), SearchPhrase.shorter(listOf("zebra")) { false })
    }

    private fun on(page: String, label: String, keywords: String = "", description: String = "") =
        SettingsSearchIndex.Entry(
            sectionTitleRes = page.hashCode(),
            row = SettingItem.Toggle(2, get = { false }, set = {}),
            sectionLabel = page, itemLabel = label,
            haystack = "${label.lowercase()} ${page.lowercase()} $keywords", description = description
        )

    private val index = SettingsSearchIndex(
        listOf(
            on("Drawer dock", "Show drawer dock", keywords = "show the drawer dock"),
            on("Dock", "Show dock"),
            on("Edit mode", "Button labels", description = "Turn the names under the buttons off"),
            on("Home screen", "Home screen labels"),
            on("Home screen", "Darken edges", description = "A soft shade behind the status bar")
        )
    )

    private fun found(query: String) = index.find(query, LauncherPrefs()).let { found ->
        found.corrected to found.hits.map { "${it.entry.itemLabel}${if (it.byDescription) " (described)" else ""}" }
    }

    // It found the drawer dock's switch alone, whose old name holds a "the".
    @Test
    fun aSmallWordDoesNotChooseTheRows() {
        assertEquals(null to listOf("Show dock", "Show drawer dock"), found("hide the dock"))
        assertEquals(found("hide dock"), found("hide the dock"))
    }

    // "off" and "labels" are in a description: no row is named by them, so
    // the sentence gets shorter until one is. The described row stays a hit.
    @Test
    fun aQueryFoundOnlyInDescriptionsGoesOnToItsShorterForms() {
        assertEquals(listOf("Button labels (described)"), index.search("turn off labels", LauncherPrefs()).map {
            "${it.entry.itemLabel}${if (it.byDescription) " (described)" else ""}"
        })
        assertEquals("labels" to listOf("Button labels", "Home screen labels"), found("turn off labels"))
        assertEquals("labels" to listOf("Button labels", "Home screen labels"), found("turn off the labels"))
    }

    // No shorter form names a row: what the descriptions gave is the result.
    @Test
    fun aQueryFoundOnlyInDescriptionsStaysWhereNothingIsNamedByIt() {
        assertEquals(null to listOf("Darken edges (described)"), found("shade"))
        assertEquals(null to listOf("Darken edges (described)"), found("soft shade"))
        // Nothing as typed: the shorter form's described row is all there is.
        assertEquals("status bar" to listOf("Darken edges (described)"), found("hide status bar"))
    }

    @Test
    fun aQueryThatNamesARowIsNotShortened() {
        assertNull(index.find("show dock", LauncherPrefs()).corrected)
        assertNull(index.find("home screen labels", LauncherPrefs()).corrected)
    }
}
