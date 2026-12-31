package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.AppOverride
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.TabFolders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Parts of another launcher's backup brought over on their own.
class ImportPickTest {

    private val phone = LayoutConverter.Phone(installed = { pkg, _ -> pkg != "com.gone" })

    private fun key(pkg: String) = "0/$pkg/$pkg.Main"

    private fun folder(id: Long, title: String, vararg apps: String) =
        ForeignGroup(id, title, true, id.toInt(), apps = apps.map { ForeignApp(it, "$it.Main") })

    private fun stored(name: String, type: DrawerGroupType, vararg members: String) =
        DrawerGroup(name, members.toSet(), 0, type, id = "#$name")

    private fun import(here: List<DrawerGroup>, groups: List<ForeignGroup>, vararg folders: Long): List<DrawerGroup> {
        val base = LauncherPrefs(drawer = DrawerPrefs(drawerGroups = here.map { it.encode() }.toSet()))
        val pick = ImportPick(home = false, tabs = false, names = false, folders = folders.toSet())
        return DrawerImport.applied(base, groups, pick, phone).drawer.drawerGroups.mapNotNull(DrawerGroup::decode)
    }

    @Test
    fun `only the picked folders come, into the tab of the same name`() {
        val groups = listOf(
            ForeignGroup(0, "Main", false, 0, apps = listOf(ForeignApp("com.x", "com.x.Main")), folders = listOf(1, 2)),
            folder(1, "Media", "com.a", "com.gone"),
            folder(2, "Other", "com.b")
        )
        val after = import(listOf(stored("Main", DrawerGroupType.TAB, key("com.mine"))), groups, 1)
        val media = after.single { it.type == DrawerGroupType.FOLDER }
        assertEquals("Media", media.name)
        assertEquals(setOf(key("com.a")), media.members)
        // The tab keeps its own apps and gets none of the backup's.
        assertEquals(setOf(key("com.mine"), TabFolders.keyOf(media.id)), after.single { it.name == "Main" }.members)
    }

    @Test
    fun `a folder already here gets the apps it lacks`() {
        val here = listOf(stored("Emulator", DrawerGroupType.FOLDER, key("com.ps2")))
        val after = import(here, listOf(folder(1, "emulator", "com.ps2", "com.psp")), 1)
        assertEquals(setOf(key("com.ps2"), key("com.psp")), after.single().members)
        assertEquals("#Emulator", after.single().id)
    }

    @Test
    fun `a folder that only shares its name is left beside the new one`() {
        val here = listOf(stored("Home", DrawerGroupType.FOLDER, key("com.bank")))
        val after = import(here, listOf(folder(1, "Home", "com.lights")), 1)
        assertEquals(setOf(setOf(key("com.bank")), setOf(key("com.lights"))), after.map { it.members }.toSet())
    }

    @Test
    fun `a picked folder takes its apps out of the smart folders, which stay`() {
        val video = DrawerGroup(
            "Video", setOf(key("com.a"), key("com.b")), 0, DrawerGroupType.FOLDER, smart = true, id = "video"
        )
        val after = import(listOf(video), listOf(folder(1, "Media", "com.a")), 1)
        assertEquals(setOf(key("com.b")), after.single { it.smart }.members)
        assertEquals(setOf(key("com.a")), after.single { it.name == "Media" }.members)
    }

    @Test
    fun `nothing picked changes nothing`() {
        val here = listOf(stored("Home", DrawerGroupType.FOLDER, key("com.bank")))
        assertEquals(here, import(here, listOf(folder(1, "Media", "com.a"))))
    }

    @Test
    fun `renamed apps are read by their flag, and a name given here stays`() {
        fun app(pkg: String, label: String, flags: Long) = Row(
            mapOf("packageName" to pkg, "activityName" to "$pkg.Main", "label" to label, "flags" to flags)
        )
        val apps = listOf(
            app("com.ps2", "PS2", 5), app("com.plain", "Plain", 6), app("com.mail", "Mail", 7), app("com.gone", "X", 5)
        )
        val read = ImportedAppNames.read(BackupContents(tables = mapOf("draweritem" to apps)))
        val names = ImportedAppNames.keyed(read, phone)
        assertEquals(mapOf(key("com.ps2") to "PS2", key("com.mail") to "Mail"), names)
        val here = mapOf(
            key("com.ps2") to AppOverride(hideLabel = true), key("com.mail") to AppOverride(customLabel = "Post")
        )
        val after = ImportedAppNames.applied(here, names)
        assertEquals(AppOverride(customLabel = "PS2", hideLabel = true), after[key("com.ps2")])
        assertEquals("Post", after[key("com.mail")]?.customLabel)
    }

    @Test
    fun `a folder with no app on this phone is not offered`() {
        val groups = listOf(folder(1, "Gone", "com.gone"), folder(2, "Media", "com.a", "com.a", "com.gone"))
        val layout = ForeignLayout(emptyList(), ForeignGrid(), groups = groups)
        val offer = ImportOffer.of(layout, phone)
        assertEquals(listOf("Media"), offer.folders.map { it.title })
        assertEquals(1, offer.folders.single().apps)
        assertTrue(!offer.home && offer.tabs == 0)
    }

    @Test
    fun `a backup with nothing this phone can use offers nothing`() {
        fun offer(vararg groups: ForeignGroup) =
            ImportOffer.of(ForeignLayout(emptyList(), ForeignGrid(), groups = groups.toList()), phone)
        assertTrue(offer(folder(1, "Gone", "com.gone")).isEmpty)
        assertTrue(!offer(folder(2, "Media", "com.a")).isEmpty)
    }
}
