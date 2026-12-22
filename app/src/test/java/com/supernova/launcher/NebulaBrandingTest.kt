package com.supernova.launcher

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula's identity on top of upstream, Super Launcher, called Supernova before
// 0.3.6 (docs/MAINTAINING.md). An upstream merge can bring either name back in
// new or changed text, or a static shortcut pointing at the official app: this
// fails until nebula/rebrand-strings.ps1 has been run or the shortcut fixed.
class NebulaBrandingTest {

    private val src = listOf(File("src"), File("app/src")).first { it.isDirectory }

    // Either name on its own. Latin letters make a longer name of it; another
    // script's can stand right against it, as in Japanese.
    private val name = """(?:Supernova|Super Launcher)(?![A-Za-z0-9_])"""

    // Upstream's short form, "Super Settings", in the strings that have it.
    private val short = """<string name="(?:settings_launcher_label|badge_test_text|badge_test_summary)"[^<]*""" +
        """(?<![A-Za-z])Super(?![A-Za-z])"""

    @Test
    fun `no text shows upstream's name`() {
        val word = Regex("""(?:(?<=\\n)|(?<![/A-Za-z0-9_]))$name|$short""")
        val left = listOf("main", "debug")
            .flatMap { File(src, "$it/res").listFiles { f -> f.name.startsWith("values") }.orEmpty().toList() }
            .map { File(it, "strings.xml") }
            .filter { it.isFile }
            .flatMap { file ->
                file.readLines().withIndex()
                    .filter { (_, line) -> word.containsMatchIn(line) }
                    .map { (i, _) -> file.relativeTo(src).path + ":" + (i + 1) }
            }
        assertTrue("Run nebula/rebrand-strings.ps1: $left", left.isEmpty())
    }

    // File names and headers written in code, which the script doesn't reach.
    @Test
    fun `no file it hands out has upstream's name`() {
        // Log tags ("Super Launcher") and a thread's name (RootLock) may keep it;
        // AppNames lists upstream's old labels to replace them.
        val named = Regex(""""(?:Supernova[ _$]|supernova-|Super ?Launcher[ _$]|super-launcher(?:"|-[^"]*\.))""")
        val code = File(src, "main/java").walkTopDown().filter { it.extension == "kt" && it.name != "AppNames.kt" }
        val left = code.flatMap { file ->
            file.readLines().withIndex()
                .filter { (_, line) -> !line.trimStart().startsWith("//") && named.containsMatchIn(line) }
                .map { (i, _) -> "${file.name}:${i + 1}" }
        }.toList()
        assertTrue("Name these Nebula (ui/ExportNames): $left", left.isEmpty())
    }

    // What F-Droid shows: its own name, and short descriptions as it asks for.
    @Test
    fun `the store listing is Nebula's`() {
        val word = Regex("""(?<![A-Za-z0-9_])$name(?! by tanujnotes)""")
        val languages = File(src, "../../fastlane/metadata/android").listFiles { f -> f.isDirectory }.orEmpty()
        assertTrue("No listing found", languages.isNotEmpty())
        val left = languages
            .flatMap { dir -> listOf("title", "short_description", "full_description").map { File(dir, "$it.txt") } }
            .filter { it.isFile && word.containsMatchIn(it.readText()) }
        assertTrue("Run nebula/rebrand-strings.ps1: $left", left.isEmpty())
        languages.map { File(it, "short_description.txt") }.filter { it.isFile }.forEach { file ->
            val text = file.readText().trim()
            assertTrue("$file: up to 80 characters, no full stop", text.length <= 80 && text.last() !in ".\u3002")
        }
    }

    @Test
    fun `static shortcuts open Nebula, not Supernova`() {
        assertEquals(listOf("com.jwlei.nebula"), targetPackages("main"))
        assertEquals(listOf("com.jwlei.nebula.debug"), targetPackages("debug"))
    }

    @Test
    fun `the app and its settings entry wear Nebula's icon`() {
        val manifest = File(src, "main/AndroidManifest.xml").readText()
        val upstream = Regex("""@mipmap/ic_launcher\w*""").findAll(manifest).map { it.value }.toList()
        assertTrue("Point these at @mipmap/ic_nebula*: $upstream", upstream.isEmpty())
        val welcome = File(src, "main/res/layout/onboarding_page_welcome.xml").readText()
        assertTrue("Welcome page shows Supernova's logo", "@drawable/ic_nebula_onboarding_logo" in welcome)
    }

    @Test
    fun `the code draws Nebula's icon, not Supernova's`() {
        val upstream = Regex("""R\.mipmap\.ic_launcher\w*""")
        val left = File(src, "main/java").walkTopDown().filter { it.extension == "kt" }
            .flatMap { file -> upstream.findAll(file.readText()).map { file.name + ": " + it.value } }
            .toList()
        assertTrue("Use R.mipmap.ic_nebula*: $left", left.isEmpty())
    }

    @Test
    fun `action tiles and the placeholder icon wear Nebula's colours`() {
        val supernova = listOf("#3F72AF", "#D4574B", "#F4F0E9", "@color/launcherIcon", "@drawable/ic_launcher_gear")
        val drawables = File(src, "main/res/drawable")
        val tiles = drawables.listFiles { f -> f.name.startsWith("ic_action_") }.orEmpty().toList()
        val left = (tiles + File(drawables, "ic_supernova.xml"))
            .filter { file -> supernova.any { it in file.readText() } }
            .map { it.name }
        assertTrue("Run nebula/recolor-icons.ps1: $left", left.isEmpty())
    }

    private fun targetPackages(sourceSet: String): List<String> =
        Regex("""android:targetPackage="([^"]+)"""")
            .findAll(File(src, "$sourceSet/res/xml/shortcuts.xml").readText())
            .map { it.groupValues[1] }
            .distinct()
            .toList()
}
