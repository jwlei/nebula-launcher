package com.supernova.launcher.data

import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// Nebula: which category an app goes to, by Nebula's own names, what the app
// says of itself and the lists that ship with the app.
class AppCategoriesTest {

    private val asset = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }
        .resolve("assets/app_categories.txt")
    private val bundled = asset.useLines { BundledCategories.parse(it) }

    private fun category(name: String, system: Int = ApplicationInfo.CATEGORY_UNDEFINED) =
        AppCategories.categoryOf(name, system, bundled)

    @Test
    fun theKeysStoresHoldNeverChange() {
        assertEquals(
            listOf(
                "Games", "Entertainment", "Photos", "Social", "News", "Travel", "Productivity", "Finance",
                "Shopping", "Health", "Tools"
            ),
            SmartCategory.entries.map { it.key }
        )
        assertEquals("Finance", SmartCategory.entries.last { it.original }.key)
    }

    @Test
    fun theListsKnowAppsOfEveryCategory() {
        assertEquals(SmartCategory.entries.toSet(), bundled.values.toSet())
        assertTrue(bundled.size > LEAST_KNOWN)
    }

    @Test
    fun wellKnownAppsGoToTheirBroadCategory() {
        val expected = mapOf(
            SmartCategory.SHOPPING to
                listOf("com.amazon.mShop.android.shopping", "com.ebay.mobile", "com.einnovation.temu"),
            SmartCategory.HEALTH to listOf("com.strava", "com.fitbit.FitbitMobile", "com.ouraring.oura"),
            SmartCategory.TOOLS to
                listOf("net.dinglisch.android.taskerm", "com.android.settings", "org.mozilla.firefox"),
            SmartCategory.SOCIAL to listOf("com.whatsapp", "com.viber.voip"),
            SmartCategory.ENTERTAINMENT to listOf("deezer.android.app", "com.plexapp.android"),
            SmartCategory.MAPS to listOf("com.booking", "com.airbnb.android"),
            SmartCategory.PRODUCTIVITY to listOf("com.adobe.reader")
        )
        expected.forEach { (category, names) -> names.forEach { assertEquals(it, category, category(it)) } }
    }

    @Test
    fun anAppThatHadACategoryKeepsIt() {
        assertEquals(SmartCategory.TOOLS, category("net.dinglisch.android.taskerm"))
        assertEquals(
            SmartCategory.PRODUCTIVITY,
            category("net.dinglisch.android.taskerm", ApplicationInfo.CATEGORY_PRODUCTIVITY)
        )
        val lists = mapOf("com.waze" to SmartCategory.TOOLS)
        assertEquals(
            SmartCategory.MAPS, AppCategories.categoryOf("com.waze", ApplicationInfo.CATEGORY_UNDEFINED, lists)
        )
    }

    @Test
    fun nebulasOwnNamesComeBeforeTheLists() {
        val lists = mapOf("com.android.chrome" to SmartCategory.SOCIAL)
        assertEquals(
            SmartCategory.TOOLS,
            AppCategories.categoryOf("com.android.chrome", ApplicationInfo.CATEGORY_UNDEFINED, lists)
        )
    }

    @Test
    fun anAppOfNoBroadKindIsInNone() {
        listOf("org.example.unknown", "com.duolingo", "com.takeaway.android", "org.kustom.widget").forEach {
            assertNull(it, category(it))
        }
    }

    @Test
    fun theListsAreReadPastCommentsAndCategoriesThisBuildDoesNotKnow() {
        val read = BundledCategories.parse(sequenceOf("# x", "a.b", "[Later]", "c.d", "[Tools]", "e.f", ""))
        assertEquals(mapOf("e.f" to SmartCategory.TOOLS), read)
    }

    private companion object {
        const val LEAST_KNOWN = 5_000
    }
}
