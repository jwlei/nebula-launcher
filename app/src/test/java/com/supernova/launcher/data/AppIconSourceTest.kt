package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconSourceTest {

    private val chrome = LaunchableApp("com.android.chrome", "com.google.android.apps.chrome.Main", "Chrome", 10L)

    @Test
    fun nameRoundTripsTheSourceApp() {
        val name = AppIconSource.nameFor(chrome)
        assertEquals("10/com.android.chrome/com.google.android.apps.chrome.Main", name)
        val back = AppIconSource.appOf(name)!!
        assertEquals(chrome.packageName, back.packageName)
        assertEquals(chrome.className, back.className)
        assertEquals(chrome.userSerial, back.userSerial)
    }

    @Test
    fun innerClassNamesSurvive() {
        val app = LaunchableApp("com.a", "com.a.Outer\$Inner", "A")
        assertEquals("com.a.Outer\$Inner", AppIconSource.appOf(AppIconSource.nameFor(app))!!.className)
    }

    @Test
    fun malformedNamesResolveToNothing() {
        assertNull(AppIconSource.appOf("com.a/com.a.Main"))
        assertNull(AppIconSource.appOf("x/com.a/com.a.Main"))
        assertNull(AppIconSource.appOf("0//com.a.Main"))
        assertNull(AppIconSource.appOf("0/com.a/"))
    }

    // No installed package can be mistaken for the source.
    @Test
    fun packNameIsNoPackageName() {
        assertTrue(AppIconSource.isAppIcon(AppIconSource.PACK))
        assertFalse(AppIconSource.isAppIcon("com.android.chrome"))
        assertFalse(AppIconSource.isAppIcon(null))
        assertTrue(':' in AppIconSource.PACK)
    }

    @Test
    fun drawerFolderKeepsAnAppIconPick() {
        val group = DrawerGroup(
            "Web", setOf("0/com.a/com.a.Main"), 1, DrawerGroupType.FOLDER,
            iconPack = AppIconSource.PACK, iconName = AppIconSource.nameFor(chrome)
        )
        assertEquals(group, DrawerGroup.decode(group.encode()))
    }

    private val chromePick =
        AppOverride(iconPackPackage = AppIconSource.PACK, iconDrawableName = AppIconSource.nameFor(chrome))
    private val packPick = AppOverride(iconPackPackage = "com.pack", iconDrawableName = "browser")

    // The disk copy of a picked icon goes with an update of the app, or the
    // pack, it was drawn from, not of the one wearing it.
    @Test
    fun aPickedIconIsStampedByWhatItWasDrawnFrom() {
        var chromeApk = "/data/app/chrome-1"
        var packUpdated = 1L
        val stamp = { edit: AppOverride? ->
            AppIconSource.stamp(
                edit,
                app = { app -> chromeApk.takeIf { app.packageName == chrome.packageName && app.userSerial == 10L } },
                pack = { pack -> if (pack == "com.pack") packUpdated else 0L }
            )
        }
        val app = stamp(chromePick)
        val pack = stamp(packPick)
        assertEquals("", stamp(null))
        assertEquals("", stamp(AppOverride(iconVariant = "THEMED")))

        chromeApk = "/data/app/chrome-2"
        assertNotEquals(app, stamp(chromePick))
        assertEquals(pack, stamp(packPick))

        packUpdated = 2L
        assertNotEquals(pack, stamp(packPick))
    }

    // Whose date icons the wearing app then has.
    @Test
    fun onlyAnotherAppsIconHasASourceApp() {
        val source = AppIconSource.sourceOf(chromePick)!!
        assertEquals(chrome.packageName to 10L, source.packageName to source.userSerial)
        assertNull(AppIconSource.sourceOf(packPick))
        assertNull(AppIconSource.sourceOf(null))
    }

    @Test
    fun wearersAreFoundByTheirAppsAndTheirPacksPackage() {
        val edits = mapOf(
            "0/com.b/com.b.Main" to chromePick,
            "0/com.c/com.c.Main" to packPick,
            "0/com.d/com.d.Main" to AppOverride(iconVariant = "THEMED")
        )
        assertEquals(setOf("0/com.b/com.b.Main"), AppIconSource.wearers(edits, "com.android.chrome"))
        assertEquals(setOf("0/com.c/com.c.Main"), AppIconSource.wearers(edits, "com.pack"))
        assertEquals(emptySet<String>(), AppIconSource.wearers(edits, "com.b"))
    }

    // An update of such a package has everything drawn again, not the app alone.
    @Test
    fun anIconPickedForAnythingButADrawerAppIsFound() {
        fun worn(item: LauncherItem? = null, group: DrawerGroup? = null, all: AllTab = AllTab(), by: String): Boolean =
            AppIconSource.isWornIn(listOfNotNull(item), listOfNotNull(group), all, by)

        val name = AppIconSource.nameFor(chrome)
        val folder = LauncherItem("f", ItemType.FOLDER, customIconPack = "com.pack", customIconName = "ic_web")
        val copy = LauncherItem("a", ItemType.APP, packageName = "com.b", appEdit = chromePick)
        assertTrue(worn(folder, by = "com.pack"))
        assertTrue(worn(copy, by = "com.android.chrome"))
        assertFalse(worn(copy, by = "com.b"))
        val tab = DrawerGroup("Web", emptySet(), iconPack = AppIconSource.PACK, iconName = name)
        assertTrue(worn(group = tab, by = "com.android.chrome"))
        assertTrue(worn(all = AllTab(iconPack = "com.pack", iconName = "ic_all"), by = "com.pack"))
        assertFalse(worn(by = "com.pack"))
    }

    // They draw again as the launcher turns dark or light, which the applied
    // pack's do by themselves and another app's icon does not.
    @Test
    fun iconsPickedFromAPackThatIsNotAppliedAreTold() {
        val edits = mapOf(
            "0/com.b/com.b.Main" to chromePick,
            "0/com.c/com.c.Main" to packPick,
            "0/com.d/com.d.Main" to AppOverride(iconVariant = "THEMED")
        )
        assertEquals(setOf("0/com.c/com.c.Main"), AppIconSource.pickedBeside(edits, applied = ""))
        assertEquals(setOf("0/com.c/com.c.Main"), AppIconSource.pickedBeside(edits, applied = "com.other"))
        assertEquals(emptySet<String>(), AppIconSource.pickedBeside(edits, applied = "com.pack"))
    }

    @Test
    fun resetCustomIconsClearsAppIconPicks() {
        val pick = AppOverride(iconPackPackage = AppIconSource.PACK, iconDrawableName = AppIconSource.nameFor(chrome))
        val model = LauncherModel(
            version = CURRENT_MODEL_VERSION,
            items = listOf(
                LauncherItem(
                    id = "folder", itemType = ItemType.FOLDER, label = "Web",
                    customIconPack = AppIconSource.PACK, customIconName = AppIconSource.nameFor(chrome)
                )
            ),
            appOverrides = mapOf("0/com.b/com.b.Main" to pick)
        )
        assertEquals(CustomIcons.Count(apps = 1, folders = 1), CustomIcons.count(model))
        val reset = CustomIcons.reset(model)
        assertTrue(reset.appOverrides.isEmpty())
        assertNull(reset.items.single().customIconPack)
        assertNull(reset.items.single().customIconName)
    }
}
