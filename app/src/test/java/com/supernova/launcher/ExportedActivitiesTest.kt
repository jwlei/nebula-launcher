package com.supernova.launcher

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

// Nebula: every activity another app can start unpacks that app's extras
// before anything else sees the intent (ui/OutsideIntent). Checked over the
// manifest and the sources, so that a new one can't leave it out.
class ExportedActivitiesTest {

    private val main = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }

    @Test
    fun `an activity other apps can start unpacks their extras first`() {
        val exported = exportedActivities()
        assertTrue("no exported activities read from the manifest", ".LauncherActivity" in exported)
        val unguarded = exported.filterNot { name ->
            val path = name.removePrefix("com.supernova.launcher").removePrefix(".").replace('.', '/')
            val code = File(main, "java/com/supernova/launcher/$path.kt").readText()
            val arrivals = ARRIVAL.findAll(code).count()
            arrivals > 0 && arrivals == GUARDED_ARRIVAL.findAll(code).count()
        }
        assertEquals("call OutsideIntent.unpack(intent) right before super", emptyList<String>(), unguarded)
    }

    private fun exportedActivities(): List<String> {
        val manifest = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(main, "AndroidManifest.xml"))
        val activities = manifest.getElementsByTagName("activity")
        return (0 until activities.length).map { activities.item(it) as Element }
            .filter { it.getAttribute("android:exported") == "true" }
            .map { it.getAttribute("android:name") }
    }

    private companion object {
        val ARRIVAL = Regex("""super\.(onCreate|onNewIntent)\(""")
        val GUARDED_ARRIVAL = Regex("""OutsideIntent\.unpack\(intent\)\s+super\.(onCreate|onNewIntent)\(""")
    }
}
