package com.jwlei.nebula.search

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.jwlei.nebula.data.BackupPayload
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.OwnProviders
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchMarks
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomSearchChipTest {
    private val books = CustomSearchChip("Books, \"rare\"", "https://example.org/find/%s?q=%s&lang=en")
    private val maps = CustomSearchChip("Maps", "https://maps.example.org/?q=%s", enabled = false)

    private fun prefs(vararg providers: CustomSearchChip) =
        LauncherPrefs(search = SearchPrefs(searchBarConfig = SearchBarConfig(providers = providers.toList()).encode()))

    private val LauncherPrefs.providers get() = SearchBarConfig.decode(search.searchBarConfig).providers

    @Test
    fun encodedQueryCannotChangeThePathOrAddParameters() {
        val encoded = "caf%C3%A9%20%2B%2F%3F%26%23%3D%25s"
        assertEquals("https://example.org/find/$encoded?q=$encoded&lang=en", books.url("café +/?&#=%s"))
        assertNull(books.fallbackUrl("test"))
    }

    @Test
    fun onlyHttpsTemplatesWithAFixedHostAreAllowed() {
        listOf(
            "", "https://example.org/search", "http://example.org/?q=%s", "intent://example.org/%s",
            "javascript:alert('%s')", "https:///%s", "https://%s.example.org/", "https://example.org:%s/",
            "https://trusted.example@other.example/%s", "https://host:65536/%s", "https://host/%xx?q=%s",
            "https://invalid host/?q=%s", "https://host/path with spaces/%s"
        ).forEach { assertFalse(it, CustomSearchChip.isValidTemplate(it)) }
        assertTrue(CustomSearchChip.isValidTemplate("https://example.org:8443/?s=%s&tag=foo%20bar"))
    }

    @Test
    fun invalidRestoredEntriesAreSkippedIndividually() {
        val raw = """[{},{"name":"Bad","template":"http://example.org/%s"},
            {"name":" ","template":"https://example.org/%s"},
            {"name":"New","template":"https://example.org/%s","future":true}]"""
        assertEquals(listOf(CustomSearchChip("New", "https://example.org/%s")), CustomSearchChip.decode(raw))
        assertTrue(CustomSearchChip.decode("broken").isEmpty())
        assertTrue(CustomSearchChip.decode("").isEmpty())
    }

    @Test
    fun editsAndDisabledProvidersSurviveBackupAndStoreTogetherWithPresets() {
        val edited = books.copy(name = "My books", template = "https://books.example.org/#%s")
        val custom = listOf(edited, maps, books)
        val prefs = prefs(edited, maps, books).withSearch { copy(searchChips = "MAPS,GOOGLE") }
        val backup = BackupPayload(exportedAtEpochMs = 1, model = LauncherModel(), prefs = prefs)
        val restored = Json.decodeFromString<BackupPayload>(Json.encodeToString(backup))
        val store = mutablePreferencesOf()
        LauncherPreferences.writeAll(store, restored.prefs)
        val read = LauncherPreferences.decode(store)
        assertEquals(custom, read.providers)
        assertEquals(listOf(SearchChip.GOOGLE, SearchChip.MAPS, edited, books), SearchMarks.chipsFor(read))
    }

    @Test
    fun customOnlyRowAndRemovalRespectThePresetSelection() {
        fun only(vararg own: CustomSearchChip) =
            prefs(*own).withSearch { copy(searchChips = "NONE", searchWebProvider = WebProvider.BING) }
        val prefs = only(books, maps)
        assertEquals(listOf(books), SearchMarks.chipsFor(prefs))
        assertTrue(SearchMarks.hasProviders(prefs))
        assertFalse(SearchMarks.hasProviders(only(maps)))
        assertFalse(SearchMarks.hasProviders(only()))
        assertEquals(SearchChip.defaults, SearchTarget.configured(LauncherPrefs()))
    }

    // Nebula: kept with the search bars' setup, which one bad entry must not
    // take along.
    @Test
    fun aBadEntryCostsNeitherTheOthersNorTheSearchBars() {
        val raw = """{"desktop":{"placement":"TOP"},"providers":[{"name":"Bad","template":"http://example.org/%s"},
            {"name":"Host","template":"https://%s.example.org/"},{"name":"New","template":"https://example.org/%s"}]}"""
        val config = SearchBarConfig.decode(raw)
        assertEquals(listOf(CustomSearchChip("New", "https://example.org/%s")), config.providers)
        assertEquals("TOP", config.desktop.placement)
        val noList = SearchBarConfig.decode("""{"desktop":{"placement":"TOP"},"providers":"x"}""")
        assertEquals("TOP", noList.desktop.placement)
    }

    // Nebula: Supernova 0.4.0 keeps them in a setting of its own.
    @Test
    fun aSupernovaBackupsProvidersAreBroughtAlong() {
        val stored = """[{"name":"Bad","template":"http://example.org/%s"},{"name":"Host","template":"https://%s.org/"},
            {"name":"Maps","template":"https://maps.example.org/?q=%s","enabled":false}]"""
        val backup = buildJsonObject { put("customSearchChips", stored) }
        val bars = LauncherPrefs(search = SearchPrefs(searchBarConfig = """{"desktop":{"placement":"TOP"}}"""))
        val read = OwnProviders.carried(bars, backup)
        assertEquals(listOf(maps), read.providers)
        assertEquals("TOP", SearchBarConfig.decode(read.search.searchBarConfig).desktop.placement)
        // One of Nebula's own is left as it is, and so is one with none.
        assertEquals(prefs(books), OwnProviders.carried(prefs(books), backup))
        assertEquals(bars, OwnProviders.carried(bars, buildJsonObject { put("customSearchChips", "") }))
        assertEquals(bars, OwnProviders.carried(bars, null))
    }
}
