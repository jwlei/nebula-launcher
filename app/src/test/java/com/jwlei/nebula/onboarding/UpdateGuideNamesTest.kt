package com.jwlei.nebula.onboarding

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The "Finish updating" guide has two names of its own that Settings has too:
// there a soft hyphen would get in the way of the search, here a narrow screen
// needs it. Apart from that they are the same words, in every language.
class UpdateGuideNamesTest {

    private val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
    private val text = Regex("""<string name="([^"]+)"[^>]*>(.*?)</string>""")

    private fun texts(folder: File): Map<String, String> = folder.listFiles { f -> f.extension == "xml" }.orEmpty()
        .flatMap { text.findAll(it.readText()).toList() }
        .associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun `the guide names an access as Settings does`() {
        val languages = res.listFiles { f -> f.name.startsWith("values") }.orEmpty()
            .associate { it.name to texts(it) }
            .filterValues { "update_guide_notifications" in it }
        assertTrue("No translations found", languages.size > 1)
        for ((folder, texts) in languages) {
            for (name in listOf("notifications", "device_admin")) {
                val own = texts.getValue("update_guide_$name").replace("\\u00AD", "")
                assertEquals("$folder: update_guide_$name", texts["permission_$name"], own)
            }
        }
    }
}
