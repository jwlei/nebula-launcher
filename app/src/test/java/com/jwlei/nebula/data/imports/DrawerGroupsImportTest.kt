package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.TabFolders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Another launcher's app drawer tabs and folders: read from each known
// shape of backup tables, then turned into Nebula's drawer groups.
class DrawerGroupsImportTest {

    private fun row(vararg values: Pair<String, Any?>) = Row(mapOf(*values))

    private fun read(tables: Map<String, List<Row>>) = DrawerGroupTables.read(BackupContents(tables = tables))

    private fun groups(tables: Map<String, List<Row>>) = read(tables).orEmpty()

    // --- Reading

    @Test
    fun appKeyReadsComponentAndUser() {
        assertEquals(ForeignApp("com.a", "com.a.Main", 0), DrawerGroupTables.app("com.a/.Main#-1"))
        assertEquals(ForeignApp("com.a", "com.a.Main", 10), DrawerGroupTables.app("com.a/com.a.Main#10"))
        assertEquals(ForeignApp("com.a", "com.a.Main", 0), DrawerGroupTables.app("com.a/com.a.Main"))
        assertNull(DrawerGroupTables.app("no-component#0"))
        assertNull(DrawerGroupTables.app(null))
    }

    @Test
    fun drawerFolderAppsComeInTheOrderTheFolderShowsThem() {
        fun placed(cls: String, x: Float, y: Float) = row(
            "container" to -207L, "cellX" to x, "cellY" to y,
            "intent" to "#Intent;action=android.intent.action.MAIN;component=$cls;end"
        )
        val read = groups(
            mapOf(
                "drawer_groups" to listOf(row("_id" to 7L, "title" to "Social", "groupType" to "FOLDER_APP_GROUP")),
                "appgroups" to listOf("com.b/.B", "com.a/.A", "com.d/.D", "com.c/.C")
                    .map { row("groupId" to 7L, "component" to "$it#-1") },
                "favorites" to listOf(
                    placed("com.c/.C", 1f, 1f), placed("com.a/.A", 0f, 0f), placed("com.b/.B", 2f, 0f)
                )
            )
        )
        // Row by row, then any the folder doesn't place.
        assertEquals(listOf("com.a", "com.b", "com.c", "com.d"), read.single().apps.map { it.packageName })
    }

    @Test
    fun groupsTableReadsTabsAndFoldersAndSkipsBuiltInTabs() {
        val read = groups(
            mapOf(
                "drawer_groups" to listOf(
                    row("_id" to 1L, "title" to "Apps", "groupType" to "TAB_APPS", "tabOrder" to 0L),
                    row("_id" to 2L, "title" to "Social", "groupType" to "FOLDER_APP_GROUP", "tabOrder" to 1L,
                        "hideApps" to 1L, "icon" to byteArrayOf(1, 2, 3)),
                    row("_id" to 3L, "title" to "Work", "groupType" to "TAB_APP_GROUP", "tabOrder" to 2L,
                        "hideApps" to 0L),
                    row("_id" to 4L, "title" to "Office", "groupType" to "TAB_WORK_APPS", "tabOrder" to 3L)
                ),
                "appgroups" to listOf(
                    row("groupId" to 2L, "component" to "com.chat/.Main#-1"),
                    // Apps a smart folder already sorted: no group's.
                    row("groupId" to -100L, "component" to "com.chat/.Main#-1"),
                    row("groupId" to 3L, "component" to "com.mail/com.mail.Inbox#-1"),
                    row("groupId" to 3L, "component" to "com.launcher/FOLDER:2#-1")
                )
            )
        )
        assertEquals(listOf(2L, 3L), read.map { it.id })
        val folder = read[0]
        assertTrue(folder.folder)
        assertEquals("Social", folder.title)
        assertEquals(false, folder.keepInMain)
        assertEquals(listOf(ForeignApp("com.chat", "com.chat.Main", 0)), folder.apps)
        assertEquals(3, folder.icon?.size)
        val tab = read[1]
        assertFalse(tab.folder)
        assertEquals(true, tab.keepInMain)
        assertEquals(listOf(ForeignApp("com.mail", "com.mail.Inbox", 0)), tab.apps)
        assertEquals(listOf(2L), tab.folders)
    }

    @Test
    fun aDrawerFolderInAFolderIsNamedByWhereItsAppsAreKept() {
        val read = groups(
            mapOf(
                "drawer_groups" to listOf(
                    row("_id" to 2L, "title" to "Games", "groupType" to "FOLDER_APP_GROUP"),
                    row("_id" to 13L, "title" to "Racing", "groupType" to "FOLDER_APP_GROUP")
                ),
                "appgroups" to listOf(
                    row("groupId" to 2L, "component" to "com.chess/.Main#-1"),
                    row("groupId" to 2L, "component" to "com.launcher/FOLDER:-213"),
                    row("groupId" to 13L, "component" to "com.cars/.Main#-1")
                )
            )
        )
        val games = read.single { it.title == "Games" }
        assertEquals(listOf(13L), games.folders)
        assertEquals(listOf("com.chess"), games.apps.map { it.packageName })
        val made = DrawerGroupConverter.convert(read, LayoutConverter.Phone())
        val racing = made.single { it.name == "Racing" }
        assertTrue(TabFolders.keyOf(racing.id) in made.single { it.name == "Games" }.members)
    }

    @Test
    fun groupsSwitchedOffAreLeftOut() {
        val read = groups(
            mapOf(
                "drawer_groups" to listOf(
                    row("_id" to 2L, "title" to "Shown", "groupType" to "FOLDER_APP_GROUP", "flags" to 0L),
                    // Other flags (a title of its own) leave it shown.
                    row("_id" to 3L, "title" to "Renamed", "groupType" to "FOLDER_APP_GROUP", "flags" to 2L),
                    row("_id" to 4L, "title" to "Off", "groupType" to "FOLDER_APP_GROUP", "flags" to 128L),
                    row("_id" to 5L, "title" to "Off too", "groupType" to "TAB_APP_GROUP", "flags" to 384L)
                ),
                "appgroups" to listOf(
                    row("groupId" to 2L, "component" to "com.a/.Main#-1"),
                    row("groupId" to 3L, "component" to "com.b/.Main#-1"),
                    row("groupId" to 4L, "component" to "com.c/.Main#-1"),
                    row("groupId" to 5L, "component" to "com.d/.Main#-1")
                )
            )
        )
        assertEquals(listOf("Shown", "Renamed"), read.map { it.title })
    }

    @Test
    fun noGroupTablesReadAsNone() {
        assertNull(read(mapOf("favorites" to emptyList())))
        assertEquals(emptyList<ForeignGroup>(), read(mapOf("drawer_groups" to emptyList(), "appgroups" to emptyList())))
    }

    @Test
    fun drawerFoldersReadInTheirOrder() {
        val read = groups(
            mapOf(
                "folders" to listOf(
                    row("id" to 7L, "title" to "Tools", "hide" to 0L, "rank" to 1L),
                    row("id" to 8L, "title" to "Hidden", "hide" to 1L, "rank" to 0L)
                ),
                "folderitems" to listOf(
                    row("folderId" to 7L, "rank" to 1L, "item_info" to "com.b/com.b.B#0"),
                    row("folderId" to 7L, "rank" to 0L, "item_info" to "com.a/com.a.A#0")
                )
            )
        )
        val tools = read.single { it.id == 7L }
        assertTrue(tools.folder)
        assertNull(tools.keepInMain)
        assertEquals(listOf("com.a", "com.b"), tools.apps.map { it.packageName })
        assertEquals(false, read.single { it.id == 8L }.keepInMain)
    }

    @Test
    fun categoriesBecomeTabsNamedForTheirIdInTheUsersLanguage() {
        val read = groups(
            mapOf(
                "category" to listOf(
                    row("id" to "phone", "customLabel" to null, "enabled" to 1L, "position" to 0L),
                    row("id" to "utility", "customLabel" to null, "enabled" to 1L, "position" to 1L),
                    row("id" to "c42", "customLabel" to "Reading", "enabled" to 1L, "position" to 2L),
                    // One of its own with nothing in it.
                    row("id" to "media", "customLabel" to null, "enabled" to 1L, "position" to 4L),
                    row("id" to "games", "customLabel" to null, "enabled" to 0L, "position" to 3L)
                ),
                "draweritem" to listOf(
                    row("categoryId" to "phone", "packageName" to "com.dialer", "activityName" to "com.dialer.D",
                        "userId" to 0L),
                    row("categoryId" to "utility", "packageName" to "com.notes", "activityName" to "com.notes.N",
                        "userId" to 0L),
                    // An app's shortcut is no tab member.
                    row("categoryId" to "utility", "packageName" to "com.notes", "deepShortcutId" to "new",
                        "parentId" to 2L)
                )
            )
        )
        assertEquals(listOf("", "", "Reading"), read.map { it.title })
        assertEquals(listOf("phone", "utility", null), read.map { it.category })
        // One the launcher has no name for goes by its id.
        val made = DrawerGroupConverter.convert(read, phone)
        assertEquals(listOf("Contacts", "Utility", "Reading"), made.map { it.name })
        assertTrue(read.none { it.folder })
        assertTrue(read.all { it.keepInMain == true })
        assertEquals(listOf(ForeignApp("com.notes", "com.notes.N", 0)), read[1].apps)
    }

    // #537: a drawer folder is a row with no app, its apps name it as
    // their parent; it sits in the tab of its category.
    @Test
    fun aCategoryTabHoldsItsDrawerFolder() {
        val read = groups(
            mapOf(
                "category" to listOf(
                    row("id" to "social", "customLabel" to null, "enabled" to 1L, "position" to 0L),
                    row("id" to "utility", "customLabel" to null, "enabled" to 1L, "position" to 1L)
                ),
                "draweritem" to listOf(
                    row("id" to 1L, "categoryId" to "social", "packageName" to "com.chat",
                        "activityName" to "com.chat.C", "userId" to 0L, "position" to 0L),
                    row("id" to 5L, "categoryId" to "social", "label" to "Friends", "position" to 1L),
                    row("id" to 6L, "parentId" to 5L, "categoryId" to "social", "packageName" to "com.b",
                        "activityName" to "com.b.B", "userId" to 0L, "position" to 1L),
                    row("id" to 7L, "parentId" to 5L, "categoryId" to "social", "packageName" to "com.a",
                        "activityName" to "com.a.A", "userId" to 0L, "position" to 0L),
                    row("id" to 8L, "categoryId" to "utility", "packageName" to "com.notes",
                        "activityName" to "com.notes.N", "userId" to 0L, "position" to 0L)
                )
            )
        )
        val social = read.single { it.category == "social" }
        assertEquals(listOf("com.chat"), social.apps.map { it.packageName })
        val folder = read.single { it.folder }
        assertEquals("Friends", folder.title)
        assertEquals(listOf("com.a", "com.b"), folder.apps.map { it.packageName })
        assertEquals(listOf(folder.id), social.folders)
        assertTrue(read.single { it.category == "utility" }.folders.isEmpty())
        val made = DrawerGroupConverter.convert(read, phone)
        val friends = made.single { it.name == "Friends" }
        assertEquals(2, friends.members.size)
        assertTrue(made.single { it.members.any { key -> key.contains("com.chat") } }.members.size == 2)
    }

    @Test
    fun aDrawerFolderInsideAnotherIsHeldByIt() {
        fun folder(id: Long, name: String, parent: Long?) =
            row("id" to id, "parentId" to parent, "categoryId" to "social", "label" to name, "position" to id)
        val read = groups(
            mapOf(
                "category" to listOf(row("id" to "social", "enabled" to 1L, "position" to 0L)),
                "draweritem" to listOf(
                    folder(1, "Outer", null), folder(2, "Inner", 1),
                    // Inside each other, in a damaged backup: both stay in the tab.
                    folder(3, "X", 4), folder(4, "Y", 3),
                    row("id" to 9L, "parentId" to 2L, "categoryId" to "social", "packageName" to "com.a",
                        "activityName" to "com.a.A", "userId" to 0L, "position" to 0L)
                )
            )
        )
        fun named(title: String) = read.single { it.title == title }
        assertEquals(listOf(named("Inner").id), named("Outer").folders)
        assertEquals(listOf("com.a"), named("Inner").apps.map { it.packageName })
        assertEquals(listOf("Outer", "X", "Y").map { named(it).id }, read.single { !it.folder }.folders)
    }

    @Test
    fun layoutCarriesItsDrawerGroups() {
        val layout = BackupLayouts.layout(
            BackupContents(
                tables = mapOf(
                    "favorites" to emptyList(),
                    "folders" to listOf(row("id" to 1L, "title" to "F", "rank" to 0L)),
                    "folderitems" to listOf(row("folderId" to 1L, "item_info" to "com.a/com.a.A#0"))
                )
            )
        )
        assertEquals(listOf("F"), layout?.groups?.map { it.title })
    }

    // --- Converting

    private val phone = LayoutConverter.Phone(
        encodeIcon = { bytes -> "icon${bytes.size}" },
        installed = { pkg, _ -> pkg != "com.gone" },
        groupNames = GroupNames(folder = "Dossier", tab = "Onglet", categories = mapOf("phone" to "Contacts"))
    )

    private fun group(id: Long, title: String, folder: Boolean, vararg packages: String, order: Int = 0) =
        ForeignGroup(id, title, folder, order, apps = packages.map { ForeignApp(it, "$it.Main") })

    @Test
    fun groupsBecomeDrawerGroupsWithMemberKeys() {
        val made = DrawerGroupConverter.convert(
            listOf(
                group(5, "Tab B", folder = false, "com.b", order = 2),
                group(4, "Tab A", folder = false, "com.a", order = 1)
                    .let { ForeignGroup(it.id, it.title, false, it.order, false, it.apps, folders = listOf(9)) },
                ForeignGroup(9, "Chat", true, 0, apps = listOf(ForeignApp("com.c", "com.c.Main")),
                    icon = byteArrayOf(1, 2))
            ),
            phone
        )
        val folder = made.single { it.type == DrawerGroupType.FOLDER }
        assertEquals("Chat", folder.name)
        assertEquals(setOf("0/com.c/com.c.Main"), folder.members)
        assertEquals("icon2", folder.iconBase64)
        val tabs = made.filter { it.type == DrawerGroupType.TAB }
        assertEquals(listOf("Tab A", "Tab B"), tabs.map { it.name })
        assertEquals(listOf(0, 1), tabs.map { it.order })
        val chat = made.single { it.name == "Chat" }
        assertEquals(setOf("0/com.a/com.a.Main", TabFolders.keyOf(chat.id)), tabs[0].members)
        assertEquals(false, tabs[0].keepInMain)
    }

    // The other phone's work profile is number 10, this one's 12.
    @Test
    fun workAppsComeUnderThisPhonesWorkProfile() {
        val mail = ForeignApp("com.mail", null, userSerial = 10L)
        val here = LayoutConverter.Phone(
            activityFor = { pkg, _, user -> "$pkg.Main".takeIf { user == 12L } },
            installed = { _, user -> user == 12L },
            profileOf = { if (it == 10L) 12L else it }
        )
        val made = DrawerGroupConverter.convert(listOf(ForeignGroup(1, "Work", true, 0, apps = listOf(mail))), here)
        assertEquals(setOf("12/com.mail/com.mail.Main"), made.single().members)
        assertEquals(mapOf("12/com.mail/com.mail.Main" to "Post"), ImportedAppNames.keyed(mapOf(mail to "Post"), here))
    }

    @Test
    fun missingAppsAndEmptiedFoldersAreLeftOut() {
        val made = DrawerGroupConverter.convert(
            listOf(
                group(1, "Gone", folder = true, "com.gone"),
                group(2, "Tab", folder = false, "com.gone"),
                ForeignGroup(3, "Holds gone", false, 1, folders = listOf(1))
            ),
            phone
        )
        assertEquals(listOf("Tab", "Holds gone"), made.map { it.name })
        assertTrue(made.all { it.members.isEmpty() })
    }

    @Test
    fun foldersKeepTheFoldersTheyHold() {
        val made = DrawerGroupConverter.convert(
            listOf(
                group(1, "Social", folder = true, "com.a"),
                ForeignGroup(2, "Travel", true, 1, folders = listOf(1, 2)),
                ForeignGroup(3, "Holds gone", true, 2, folders = listOf(4)),
                group(4, "Gone", folder = true, "com.gone")
            ),
            phone
        )
        assertEquals(listOf("Social", "Travel"), made.map { it.name })
        val social = made.single { it.name == "Social" }
        assertEquals(setOf(TabFolders.keyOf(social.id)), made.single { it.name == "Travel" }.members)
    }

    @Test
    fun namesMayRepeatAndStayStorable() {
        val made = DrawerGroupConverter.convert(
            listOf(
                group(1, "Fun", folder = true, "com.a"),
                group(2, "fun", folder = false),
                group(3, "  ", folder = false),
                group(4, "A|B", folder = false)
            ),
            phone
        )
        assertEquals(listOf("Fun", "fun", "Onglet", "A/B"), made.map { it.name })
        assertEquals(4, made.map { it.id }.toSet().size)
        made.forEach { assertEquals(it, DrawerGroup.decode(it.encode())) }
    }

    @Test
    fun importReplacesSameNamedGroupsAndKeepsTheRest() {
        val stored = setOf(
            DrawerGroup("Work", setOf("0/old/old.Main")).encode(),
            DrawerGroup("Mine", setOf("0/x/x.Main")).encode()
        )
        val prefs = LayoutConverter.convert(
            ForeignLayout(emptyList(), ForeignGrid(), groups = listOf(group(1, "Work", folder = false, "com.w"))),
            LauncherPrefs(drawer = DrawerPrefs(drawerGroups = stored)),
            phone
        ).prefs
        val byName = prefs.drawer.drawerGroups.mapNotNull(DrawerGroup::decode).associateBy { it.name }
        assertEquals(setOf("Work", "Mine"), byName.keys)
        assertEquals(setOf("0/com.w/com.w.Main"), byName.getValue("Work").members)
    }

    private fun smart(name: String, vararg packages: String) = DrawerGroup(
        name,
        packages.map { "0/$it/$it.Main" }.toSet(),
        type = DrawerGroupType.FOLDER,
        smart = true,
        id = name.lowercase()
    )

    @Test
    fun importKeepsTheSmartFoldersItDoesNotOverlap() {
        val stored = setOf(
            smart("Photos", "p").encode(),
            smart("Games", "com.g", "com.h").encode(),
            smart("Social", "com.s").encode(),
            smart("Tools", "com.t").encode(),
            DrawerGroup("Mine", setOf("0/x/x.Main")).encode()
        )
        val groups = listOf(
            group(1, "Food", folder = true, "com.f"),
            // Takes one of the Games folder's apps, and all of the Tools one's.
            group(2, "Play", folder = true, "com.g", "com.t"),
            // A tab of a smart folder's name, in another case.
            group(3, "social", folder = false, "com.w")
        )
        val prefs = LayoutConverter.convert(
            ForeignLayout(emptyList(), ForeignGrid(), groups = groups),
            LauncherPrefs(drawer = DrawerPrefs(drawerGroups = stored)),
            phone
        ).prefs
        val byName = prefs.drawer.drawerGroups.mapNotNull(DrawerGroup::decode).groupBy { it.name }
        assertEquals(setOf("Photos", "Games", "Mine", "Food", "Play", "social"), byName.keys)
        assertTrue(smart("Photos", "p").encode() in prefs.drawer.drawerGroups)
        val games = byName.getValue("Games").single()
        assertTrue(games.smart)
        assertEquals(setOf("0/com.h/com.h.Main"), games.members)
        // The ones that went stay gone when the smart folders are made again.
        assertEquals(setOf("social", "tools"), prefs.drawer.smartFoldersDismissed)
        assertTrue(prefs.drawer.smartFolders)
    }

    @Test
    fun importOfNoGroupsKeepsEverySmartFolder() {
        val stored = setOf(
            smart("Photos", "p").encode(),
            DrawerGroup("Mine", setOf("0/x/x.Main")).encode()
        )
        // Tables with nothing to bring: that drawer had none.
        val prefs = LayoutConverter.convert(
            ForeignLayout(emptyList(), ForeignGrid(), groups = emptyList()),
            LauncherPrefs(drawer = DrawerPrefs(drawerGroups = stored)),
            phone
        ).prefs
        assertEquals(stored, prefs.drawer.drawerGroups)
        assertEquals(emptySet<String>(), prefs.drawer.smartFoldersDismissed)
        assertTrue(prefs.drawer.smartFolders)
    }

    @Test
    fun noGroupsLeavesStoredGroupsAlone() {
        val stored = setOf(
            DrawerGroup("Mine", setOf("0/x/x.Main")).encode(),
            DrawerGroup("Photos", setOf("0/p/p.Main"), type = DrawerGroupType.FOLDER, smart = true).encode()
        )
        val prefs = LayoutConverter.convert(
            ForeignLayout(emptyList(), ForeignGrid()), LauncherPrefs(drawer = DrawerPrefs(drawerGroups = stored)), phone
        ).prefs
        assertEquals(stored, prefs.drawer.drawerGroups)
        assertTrue(prefs.drawer.smartFolders)
    }
}
