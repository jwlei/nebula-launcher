package com.jwlei.nebula.ui.settings

import java.net.URLDecoder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

// The link that adds Nebula's dev builds to Obtainium.
class DevBuildsTest {

    private val link = DevBuilds.obtainiumLink("https://github.com/jwlei/nebula-launcher")

    @Test
    fun theLinkHoldsTheAppAndItsSettingsAsObtainiumReadsThem() {
        assertEquals(
            "obtainium://app/" +
                """{"id":"com.jwlei.nebula","url":"https://github.com/jwlei/nebula-launcher",""" +
                """"author":"jwlei","name":"Nebula Launcher","additionalSettings":"{""" +
                """\"includePrereleases\":true,\"releaseTitleAsVersion\":true,""" +
                """\"versionExtractionRegEx\":\"[0-9]+[.][0-9]+[^ ]*\",\"matchGroupToUse\":\"0\"}"}""",
            URLDecoder.decode(link.replace("+", "PLUS"), "UTF-8")
        )
    }

    @Test
    fun theLinkIsOneEncodedPart() {
        val data = link.removePrefix("obtainium://app/")
        assertFalse(data.any { it in "/?#+{}\" " })
    }

    @Test
    fun theVersionInAReleaseTitleIsTheInstalledOne() {
        fun version(title: String) = Regex(DevBuilds.VERSION_IN_TITLE).findAll(title).last().value
        assertEquals("0.5.0-dev.10", version("Nebula Launcher 0.5.0-dev.10"))
        assertEquals("0.5.0.1", version("Nebula Launcher 0.5.0.1"))
    }
}
