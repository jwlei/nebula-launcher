package com.supernova.launcher.data.imports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

// The apps another launcher hid from its drawer, read from each place a
// backup is known to keep them, and the names it gave apps in its drawer.
class ImportedHiddenAppsTest {

    private val phone = LayoutConverter.Phone(
        installed = { pkg, _ -> pkg != "com.gone" },
        appName = { pkg, _, _ -> "Own".takeIf { pkg == "com.same" } }
    )

    private fun row(vararg values: Pair<String, Any?>) = Row(mapOf(*values))

    private fun member(group: Long, component: String) = row("groupId" to group, "component" to component)

    private fun app(pkg: String, user: Long = 0) = ForeignApp(pkg, "$pkg.Main", user)

    // --- A group of the drawer's

    private val grouped = mapOf(
        "favorites" to emptyList(),
        "drawer_groups" to listOf(
            row("_id" to 2L, "title" to "Games", "groupType" to "FOLDER_APP_GROUP", "hideApps" to 1L)
        ),
        "appgroups" to listOf(
            member(-1, "com.bloat/.Main#-1"),
            member(-1, "com.work/com.work.Main#10"),
            // A drawer folder kept out of the main list: no app.
            member(-1, "com.launcher/FOLDER:-202#-1"),
            // In a folder as well, where it showed.
            member(-1, "com.game/.Main#-1"),
            member(2, "com.game/.Main#-1"),
            // The apps some folder holds, listed once more: not hidden.
            member(-100, "com.game/.Main#-1"),
            member(-100, "com.other/.Main#-1")
        )
    )

    @Test
    fun `the hidden group's apps are read, but a folder and an app a folder shows`() {
        val layout = BackupLayouts.layout(BackupContents(tables = grouped))!!
        assertEquals(setOf(app("com.bloat"), app("com.work", 10)), layout.hidden)
    }

    @Test
    fun `no hidden group reads as none`() {
        val tables = grouped + ("appgroups" to listOf(member(2, "com.game/.Main#-1")))
        assertTrue(BackupLayouts.layout(BackupContents(tables = tables))!!.hidden.isEmpty())
    }

    // --- A set kept with the settings

    private fun varint(value: Long): ByteArray {
        val out = ByteArrayOutputStream()
        var rest = value
        while (rest >= 0x80) {
            out.write(((rest and 0x7f) or 0x80).toInt())
            rest = rest ushr 7
        }
        out.write(rest.toInt())
        return out.toByteArray()
    }

    private fun bytes(field: Int, value: ByteArray) =
        varint(((field shl 3) or 2).toLong()) + varint(value.size.toLong()) + value

    private fun text(field: Int, value: String) = bytes(field, value.toByteArray())

    private fun set(name: String, vararg entries: String) =
        bytes(1, text(1, name) + bytes(2, bytes(6, entries.fold(ByteArray(0)) { all, entry -> all + text(1, entry) })))

    @Test
    fun `the settings' set of hidden apps is read, and no other set`() {
        val settings = set("hidden_apps", "com.bloat/com.bloat.Main#0", "com.work/com.work.Main#10", "not an app") +
            set("other_apps", "com.other/com.other.Main#0") +
            bytes(1, text(1, "drawer_columns") + bytes(2, varint((3 shl 3).toLong()) + varint(6)))
        val contents = BackupContents(tables = mapOf("favorites" to emptyList()), settings = settings)
        assertEquals(setOf(app("com.bloat"), app("com.work", 10)), BackupLayouts.layout(contents)!!.hidden)
    }

    // --- A mark on the app's own row

    private fun drawerRow(pkg: String?, hidden: Long, vararg more: Pair<String, Any?>) = Row(
        mapOf(
            "packageName" to pkg, "activityName" to pkg?.let { "$it.Main" }, "categoryId" to "media",
            "userId" to 0L, "active" to 1L, "hidden" to hidden, "position" to 0L
        ) + more
    )

    @Test
    fun `an app marked hidden is read, and keeps its category`() {
        val tables = mapOf(
            "homeitem" to emptyList(),
            "action" to emptyList(),
            "category" to listOf(row("id" to "media", "enabled" to 1L, "position" to 0L)),
            "draweritem" to listOf(
                drawerRow("com.shown", 0),
                drawerRow("com.bloat", 1),
                drawerRow("com.work", 1, "userId" to 10L),
                // A shortcut, a folder, and an app that was gone.
                drawerRow("com.shown", 1, "deepShortcutId" to "new"),
                drawerRow(null, 1, "id" to 5L, "label" to "Folder"),
                drawerRow("com.old", 1, "active" to 0L),
                // Hidden in one row and shown in another.
                drawerRow("com.twice", 1),
                drawerRow("com.twice", 0)
            )
        )
        val layout = BackupLayouts.layout(BackupContents(tables = tables))!!
        assertEquals(setOf(app("com.bloat"), app("com.work", 10)), layout.hidden)
        assertTrue(app("com.bloat") in layout.groups!!.single { !it.folder }.apps)
    }

    @Test
    fun `rows without the mark hide nothing`() {
        val rows = listOf(row("packageName" to "com.shown", "activityName" to "com.shown.Main"))
        assertTrue(ImportedHiddenApps.read(BackupContents(tables = mapOf("draweritem" to rows)), null).isEmpty())
    }

    // --- Here

    @Test
    fun `only the hidden apps on this phone are offered, by their keys`() {
        val hidden = setOf(app("com.bloat"), app("com.gone"), ForeignApp("com.plain", null))
        assertEquals(setOf("0/com.bloat/com.bloat.Main"), ImportedHiddenApps.keyed(hidden, phone))
        val offer = ImportOffer.of(ForeignLayout(emptyList(), ForeignGrid(), hidden = hidden), phone)
        assertEquals(1, offer.hidden)
        assertTrue(!offer.isEmpty)
    }

    // --- Names

    @Test
    fun `a name given in the drawer is read from the row of a changed app`() {
        val changed = listOf(
            row("componentName" to "com.ps2/.Main", "profileId" to -1L, "title" to "PS2"),
            row("componentName" to "com.work/com.work.Main#10", "title" to "Office"),
            row("componentName" to "com.mail/.Main", "profileId" to 10L, "title" to " Post "),
            // Only its icon was changed, and one whose name is the app's own.
            row("componentName" to "com.icon/.Main", "title" to null),
            row("componentName" to "com.same/.Main", "title" to "Own"),
            row("componentName" to "com.gone/.Main", "title" to "Gone")
        )
        val contents = BackupContents(tables = mapOf("favorites" to emptyList(), "allapps" to changed))
        val names = ImportedAppNames.keyed(BackupLayouts.layout(contents)!!.names, phone)
        assertEquals(
            mapOf(
                "0/com.ps2/com.ps2.Main" to "PS2",
                "10/com.work/com.work.Main" to "Office",
                "10/com.mail/com.mail.Main" to "Post"
            ),
            names
        )
    }
}
