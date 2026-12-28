package com.supernova.launcher

import java.io.File
import java.util.Properties
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.w3c.dom.Element
import org.junit.Test

class AppLanguageTest {

    private val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }

    // values-pt-rBR -> pt-BR; values-night and other qualifiers -> null.
    private fun tagOf(folder: String): String? =
        Regex("values-([a-z]{2,3})(?:-r([A-Z]{2}))?").matchEntire(folder)?.let { match ->
            val (language, region) = match.destructured
            if (region.isEmpty()) language else "$language-$region"
        }

    @Test
    fun `the picker offers every language the app ships, and only those`() {
        val base = Properties().apply { File(res, "resources.properties").inputStream().use(::load) }
            .getProperty("unqualifiedResLocale")
        val shipped = res.list().orEmpty().mapNotNull(::tagOf).filter {
            File(res, "values-${it.replace("-", "-r")}/strings.xml").exists()
        } + base
        assertEquals(shipped.sorted(), AppLanguage.LANGUAGES.map { it.tag }.sorted())
    }

    // The texts a values folder holds that are meant for translation, by name.
    private fun texts(folder: File): Set<String> = folder.listFiles { file -> file.extension == "xml" }.orEmpty()
        .flatMap { file ->
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            listOf("string", "plurals").flatMap { tag ->
                val nodes = doc.getElementsByTagName(tag)
                (0 until nodes.length).map { nodes.item(it) as Element }
            }
        }
        .filter { it.getAttribute("translatable") != "false" }
        .map { it.getAttribute("name") }
        .toSet()

    // Nebula: a language under 90% of the English texts is marked partial
    // in the picker, and only such a one.
    @Test
    fun `the languages marked partial are the ones under 90 percent translated`() {
        val english = texts(File(res, "values"))
        val partial = AppLanguage.LANGUAGES.map { it.tag }.filter { tag ->
            val folder = File(res, "values-${tag.replace("-", "-r")}")
            folder.isDirectory && (texts(folder) intersect english).size < english.size * FULL_SHARE
        }
        assertEquals(partial.toSet(), AppLanguage.PARTIAL)
    }

    // Nebula: the files tool-made from AI translations say so in their first
    // comment; a language with one is marked in the picker and in Settings.
    @Test
    fun `the languages marked AI-assisted are the ones with AI-translated files`() {
        val marked = AppLanguage.LANGUAGES.map { it.tag }.filter { tag ->
            File(res, "values-${tag.replace("-", "-r")}").listFiles().orEmpty()
                .any { it.name.startsWith("nebula_") && "translated with AI" in it.readText().take(HEADER) }
        }
        assertEquals(marked.toSet(), AppLanguage.AI_ASSISTED)
    }

    @Test
    fun `a tag finds its own language first, then one of the same language`() {
        assertEquals(0, AppLanguage.indexOf("cs-CZ"))
        assertEquals(2, AppLanguage.indexOf("en-US"))
        assertEquals(2, AppLanguage.indexOf("en-GB"))
        assertEquals(6, AppLanguage.indexOf("hu-HU"))
        assertEquals(7, AppLanguage.indexOf("nl-NL"))
        assertEquals(7, AppLanguage.indexOf("nl-BE"))
        assertEquals(8, AppLanguage.indexOf("nb-NO"))
        assertEquals(10, AppLanguage.indexOf("pt-BR"))
        assertEquals(10, AppLanguage.indexOf("pt-PT"))
        assertEquals(11, AppLanguage.indexOf("tr-TR"))
        assertEquals(12, AppLanguage.indexOf("el-GR"))
        assertEquals(14, AppLanguage.indexOf("ja-JP"))
        assertEquals(15, AppLanguage.indexOf("zh-cn"))
        assertEquals(16, AppLanguage.indexOf("zh-TW"))
        assertEquals(1, AppLanguage.indexOf("de-AT"))
    }

    @Test
    fun `no language, or one not shipped, is none of them`() {
        assertEquals(-1, AppLanguage.indexOf(null))
        assertEquals(-1, AppLanguage.indexOf(""))
        assertEquals(-1, AppLanguage.indexOf("sv"))
    }

    @Test
    fun `a shipped language is named in itself, any other by Java`() {
        assertEquals("Čeština", AppLanguage.nameOf("cs-CZ"))
        assertEquals("English", AppLanguage.nameOf("en-GB"))
        assertEquals("Magyar", AppLanguage.nameOf("hu-HU"))
        assertEquals("Русский", AppLanguage.nameOf("ru"))
        assertEquals("繁體中文", AppLanguage.nameOf("zh-Hant-TW"))
        assertEquals("繁體中文", AppLanguage.nameOf("zh-HK"))
        assertEquals("简体中文", AppLanguage.nameOf("zh-Hans-CN"))
        assertEquals("日本語", AppLanguage.nameOf("ja"))
        assertEquals("Nederlands", AppLanguage.nameOf("nl"))
        assertEquals("Svenska", AppLanguage.nameOf("sv"))
    }

    @Test
    fun `the list is in name order`() {
        val names = AppLanguage.LANGUAGES.map { it.name }
        assertEquals(names.sortedWith(java.text.Collator.getInstance(java.util.Locale.ROOT)), names)
    }

    @Test
    fun `the process default goes back to the phone's only when it differs (#485)`() {
        val phone = java.util.Locale.forLanguageTag("nl-NL")
        assertEquals(true, AppLanguage.needsReset(java.util.Locale.GERMAN, phone))
        assertEquals(false, AppLanguage.needsReset(java.util.Locale.forLanguageTag("nl-NL"), phone))
        assertEquals(false, AppLanguage.needsReset(java.util.Locale.GERMAN, null))
    }

    private companion object {
        // TRANSLATING.md: a language ships whole once about 90% is done.
        const val FULL_SHARE = 0.9

        // The start of a file, where its note on how it was made stands.
        const val HEADER = 600
    }
}
