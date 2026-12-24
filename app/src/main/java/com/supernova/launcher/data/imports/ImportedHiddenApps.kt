package com.supernova.launcher.data.imports

// Nebula: the apps another launcher kept out of its app drawer, as hidden
// apps here. Two places are known: a group of the drawer's own, under a
// number no tab or folder has; and a set kept with the launcher's settings.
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

    // An app one of the drawer's tabs or folders holds is left out: it
    // showed there, and hidden here it would show nowhere.
    fun read(contents: BackupContents, groups: List<ForeignGroup>?): Set<ForeignApp> {
        val shown = groups.orEmpty().flatMapTo(HashSet()) { it.apps }
        return (grouped(contents.tables) + listed(contents.settings)).filterNotTo(LinkedHashSet()) { it in shown }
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
