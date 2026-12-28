package com.supernova.launcher.data.imports

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

// A plain table of placed items, with what the launcher's settings say of it:
// the order of the pages, home, the dock's rows and pages, the names given to
// apps and whether items may overlap.
class PlainLayoutTest {

    private val phone = LayoutConverter.Phone()

    // --- A typed preferences store

    // Lengths and numbers here all fit one byte.
    private fun number(field: Int, value: Int) = byteArrayOf((field shl 3).toByte(), value.toByte())

    private fun bytes(field: Int, value: ByteArray): ByteArray = ByteArrayOutputStream().apply {
        write((field shl 3) or 2)
        write(value.size)
        write(value)
    }.toByteArray()

    private fun entry(name: String, value: ByteArray) = bytes(1, bytes(1, name.toByteArray()) + bytes(2, value))

    private fun flag(name: String, on: Boolean) = entry(name, number(1, if (on) 1 else 0))

    private fun whole(name: String, value: Int) = entry(name, number(3, value))

    // --- Rows

    private fun app(id: Long, container: Long, screen: Int, vararg more: Pair<String, Any?>) = Row(
        mapOf(
            "_id" to id, "itemType" to 0L, "container" to container, "screen" to screen.toLong(),
            "cellX" to 0L, "cellY" to 0L, "title" to "App $id", "profileId" to 0L,
            "intent" to "#Intent;action=android.intent.action.MAIN;component=app$id/.Main;end"
        ) + more
    )

    private fun layout(
        vararg rows: Row,
        prefs: Map<String, String> = emptyMap(),
        settings: ByteArray? = null
    ) = BackupLayouts.layout(BackupContents(mapOf("favorites" to rows.toList()), prefs, settings = settings))!!

    private fun convert(layout: ForeignLayout) = LayoutConverter.convert(layout, LauncherPrefs(), phone)

    private fun LayoutConverter.Result.pageOf(id: Int) = items.single { it.packageName == "app$id" }.page

    // --- Pages

    private val threePages = arrayOf(app(1, DESKTOP, 0), app(2, DESKTOP, 4), app(3, DESKTOP, 7))

    @Test
    fun homeIsThePageAtTheStoredPlaceNotTheOneWithThatId() {
        assertEquals(2, convert(layout(*threePages, settings = whole("default_home_page", 2))).defaultPage)
        assertEquals(0, convert(layout(*threePages)).defaultPage)
        // Past the last page, the launcher goes to its first.
        assertEquals(0, convert(layout(*threePages, settings = whole("default_home_page", 9))).defaultPage)
    }

    @Test
    fun pagesComeInTheStoredOrderAndAnyItLacksAfterThem() {
        val result = convert(
            layout(
                *threePages,
                prefs = mapOf("workspace_screen_order" to "7,0"),
                settings = whole("default_home_page", 1)
            )
        )
        assertEquals(listOf(1, 2, 0), listOf(1, 2, 3).map { result.pageOf(it) })
        assertEquals(1, result.defaultPage)
    }

    @Test
    fun anEmptyFirstPageCountsWhileTheLauncherKeepsIt() {
        val rows = arrayOf(app(1, DESKTOP, 1), app(2, DESKTOP, 2))
        val home = whole("default_home_page", 1)
        assertEquals(0, convert(layout(*rows, settings = home)).defaultPage)
        assertEquals(1, convert(layout(*rows, settings = home + flag("enable_smartspace", false))).defaultPage)
    }

    @Test
    fun aHomePageWithNothingOnItIsTheNextOneThatComesOver() {
        val order = mapOf("workspace_screen_order" to "0,1,2,3")
        val rows = arrayOf(app(1, DESKTOP, 0), app(2, DESKTOP, 2))
        assertEquals(1, convert(layout(*rows, prefs = order, settings = whole("default_home_page", 1))).defaultPage)
        assertEquals(1, convert(layout(*rows, prefs = order, settings = whole("default_home_page", 3))).defaultPage)
    }

    // --- The dock

    @Test
    fun aDockOfSeveralPagesIsCutWhereEachBegins() {
        val prefs = mapOf("pref_dockPages" to "2", "migration_src_hotseat_count" to "10")
        val rows = arrayOf(app(1, DOCK, 0), app(2, DOCK, 4), app(3, DOCK, 7))
        // The columns as stored, and from the count of every slot.
        listOf(prefs, prefs + ("pref_hotseatColumns" to "5")).forEach { stored ->
            val result = convert(layout(*rows, prefs = stored))
            assertEquals(listOf(5, 2), listOf(result.prefs.dockCount, result.prefs.dockPages))
            assertEquals(listOf(0, 4, 7), result.items.map { it.rank })
        }
    }

    @Test
    fun aDockOfTwoRowsBecomesPagesTheBottomRowFirst() {
        val prefs = mapOf("pref_hotseatRows" to "2", "pref_hotseatColumns" to "4")
        val both = layout(app(1, DOCK, 1), app(2, DOCK, 6), prefs = prefs)
        assertEquals(listOf(1 to 1f, 0 to 2f), both.items.map { it.page to it.x })
        // Nothing in the bottom row: no empty page in its place.
        assertEquals(0, layout(app(1, DOCK, 1), prefs = prefs).items.single().page)
    }

    @Test
    fun aDockOfOneRowStaysAsItWas() {
        val one = layout(app(1, DOCK, 3), prefs = mapOf("pref_hotseatColumns" to "5"))
        assertEquals(listOf(0 to 3f), one.items.map { it.page to it.x })
        assertEquals(5, one.grid.dockSlots)
    }

    @Test
    fun aWidgetTooTallForTheDockGoesOntoTheHomePage() {
        fun placed(tall: Long): LauncherItem {
            val widget = app(
                9, DOCK, 1, "itemType" to 4L, "spanX" to 3L, "spanY" to tall, "appWidgetProvider" to "com.w/com.w.P"
            )
            val result = convert(layout(*threePages, widget, settings = whole("default_home_page", 1)))
            assertEquals(0, result.skipped)
            return result.items.single { it.itemType == ItemType.WIDGET }
        }
        assertEquals(ContainerType.WORKSPACE to 1, placed(tall = 2).let { it.container to it.page })
        assertEquals(ContainerType.DOCK to 1, placed(tall = 1).let { it.container to it.rank })
    }

    // --- Names

    @Test
    fun namesGivenToAppsAreReadAndShownByTheirIcons() {
        val names = """{"app1\/app1.Main#0":"Post","app2/app2.Main#10":"Office","app3/app3.Main#0":"","odd":"x"}"""
        val rows = arrayOf(app(1, DESKTOP, 0), app(2, DESKTOP, 0), app(3, DESKTOP, 0))
        val layout = layout(*rows, prefs = mapOf("pref_appNameMap" to names))
        val given = mapOf(ForeignApp("app1", "app1.Main") to "Post", ForeignApp("app2", "app2.Main", 10) to "Office")
        assertEquals(given, layout.names)
        // The second is another profile's, and no name of this icon's.
        assertEquals(listOf("Post", "App 2", "App 3"), layout.items.map { it.title })
        assertTrue(layout(*rows, prefs = mapOf("pref_appNameMap" to "not json")).names.isEmpty())
    }

    // --- Overlap

    @Test
    fun itemsMayLandOnAnyOtherWhereTheyCouldThere() {
        val on = convert(layout(*threePages, settings = flag("allow_widget_overlap", true))).prefs
        assertTrue(on.overlapWhenPlacing)
        assertFalse(on.widgetOverlap)
        val off = convert(layout(*threePages, settings = flag("allow_widget_overlap", false))).prefs
        assertFalse(off.overlapWhenPlacing)
    }

    private companion object {
        const val DESKTOP = -100L
        const val DOCK = -101L
    }
}
