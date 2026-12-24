package com.supernova.launcher.data.imports

// Nebula: the apps another launcher kept out of its app drawer, as hidden
// apps here. Three places are known: a group of the drawer's own, under a
// number no tab or folder has; a set kept with the launcher's settings; and a
// mark on the app's own row, where every app is a row sorted into a category.
internal object ImportedHiddenApps {

    private const val MEMBERS = "appgroups"

    // The group of the hidden; the groups table has no row for it.
    private const val HIDDEN_GROUP = -1L

    // The set's name in a typed preferences store, and where an entry of the
    // store keeps its name, its value, a value its set and a set its texts.
    private const val SET = "hidden_apps"
    private const val ENTRIES = 1
    private const val NAME = 1
    private const val VALUE = 2
    private const val STRING_SET = 6
    private const val STRINGS = 1

    // The drawer's apps, a row each, and what marks one hidden or gone.
    private const val APPS = "draweritem"
    private const val HIDDEN = "hidden"
    private const val ACTIVE = "active"

    // An app one of the drawer's tabs or folders holds is left out: it
    // showed there, and hidden here it would show nowhere. Not so for one
    // marked on its own row: every app has a category, a hidden one too, which
    // says where it goes back to and not that it showed.
    fun read(contents: BackupContents, groups: List<ForeignGroup>?): Set<ForeignApp> {
        val shown = groups.orEmpty().flatMapTo(HashSet()) { it.apps }
        return (grouped(contents.tables) + listed(contents.settings)).filterNotTo(LinkedHashSet()) { it in shown } +
            marked(contents.tables[APPS].orEmpty())
    }

    // An app's shortcut and a folder can carry the mark too, and are no app.
    // An app that was gone from the phone keeps its row; it is passed over, as
    // its package may be back under another activity that is not hidden. So is
    // one that another row shows.
    private fun marked(rows: List<Row>): Set<ForeignApp> {
        val apps = rows.filter { it.text("deepShortcutId").isNullOrEmpty() && it.long(ACTIVE) != 0L }
        val (hidden, shown) = apps.partition { (it.long(HIDDEN) ?: 0L) != 0L }
        return hidden.mapNotNull(::app).toSet() - shown.mapNotNull(::app).toSet()
    }

    private fun app(row: Row): ForeignApp? = row.text("packageName")?.takeIf(String::isNotEmpty)?.let { pkg ->
        val activity = row.text("activityName")?.takeIf(String::isNotEmpty)
        ForeignApp(pkg, activity, BackupLayouts.userSerial(row.long("userId")))
    }

    // The keys of those on this phone, as the hidden apps are kept.
    fun keyed(hidden: Set<ForeignApp>, phone: LayoutConverter.Phone): Set<String> =
        hidden.mapNotNullTo(LinkedHashSet()) { DrawerGroupConverter.key(it, phone) }

    // A drawer folder kept out of the main list sits in the group too, and
    // is no app.
    private fun grouped(tables: Map<String, List<Row>>): List<ForeignApp> =
        tables[MEMBERS].orEmpty()
            .filter { it.long("groupId") == HIDDEN_GROUP }
            .mapNotNull { it.text("component") }
            .filter { DrawerGroupTables.heldFolder(it) == null }
            .mapNotNull(DrawerGroupTables::app)

    private fun listed(settings: ByteArray?): List<ForeignApp> =
        settings?.let(ProtoFields::parse)?.messages(ENTRIES).orEmpty()
            .filter { it.text(NAME) == SET }
            .flatMap { it.message(VALUE)?.message(STRING_SET)?.texts(STRINGS).orEmpty() }
            .mapNotNull(DrawerGroupTables::app)
}
