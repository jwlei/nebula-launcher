package com.supernova.launcher.data.imports

import com.supernova.launcher.data.AppOverride
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

// Nebula: the names apps were given in another launcher, as Nebula's own
// custom names. Two tables are known: the drawer's apps, each flagged where
// its label is one the user typed; and a row per app changed in the drawer,
// its title filled in where that was its name. A third place is a preference,
// one text of every name by its app's key.
internal object ImportedAppNames {

    private const val APPS = "draweritem"
    private const val CHANGED = "allapps"

    private const val NAMES = "pref_appNameMap"

    // The tables a backup is read for besides its layout's.
    val TABLES = listOf(CHANGED)

    // Set in an app's flags where its label is one the user typed.
    private const val RENAMED = 1L

    fun read(contents: BackupContents): Map<ForeignApp, String> =
        flagged(contents.tables[APPS].orEmpty()) + changed(contents.tables[CHANGED].orEmpty()) +
            listed(contents.prefs[NAMES])

    private fun flagged(rows: List<Row>): Map<ForeignApp, String> =
        rows.filter { ((it.long("flags") ?: 0L) and RENAMED) != 0L && it.text("deepShortcutId").isNullOrEmpty() }
            .mapNotNull { row ->
                val pkg = row.text("packageName")?.takeIf(String::isNotEmpty)
                val label = row.text("label")?.trim()?.takeIf(String::isNotEmpty)
                val user = BackupLayouts.userSerial(row.long("userId"))
                if (pkg == null || label == null) null else ForeignApp(pkg, row.text("activityName"), user) to label
            }.toMap()

    // The profile is in the app's key, or in a column of its own.
    private fun changed(rows: List<Row>): Map<ForeignApp, String> =
        rows.mapNotNull { row ->
            val label = row.text("title")?.trim()?.takeIf(String::isNotEmpty)
            val app = DrawerGroupTables.app(row.text("componentName"))?.let { named ->
                if (named.userSerial == 0L) {
                    named.copy(userSerial = BackupLayouts.userSerial(row.long("profileId")))
                } else {
                    named
                }
            }
            if (app == null || label == null) null else app to label
        }.toMap()

    // {"package/class#user": "name"}; a blank name left the app its own.
    private fun listed(text: String?): Map<ForeignApp, String> =
        (text?.let { runCatching { Json.parseToJsonElement(it) }.getOrNull() } as? JsonObject).orEmpty()
            .mapNotNull { (key, value) ->
                val app = DrawerGroupTables.app(key)
                val name = (value as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty)
                if (app == null || name == null) null else app to name
            }.toMap()

    // The names by app key, for the apps on this phone. The name an app has
    // of its own is none the user gave it: a launcher may keep a copy of it.
    fun keyed(names: Map<ForeignApp, String>, phone: LayoutConverter.Phone): Map<String, String> =
        names.mapNotNull { (app, name) ->
            DrawerGroupConverter.key(app, phone)
                ?.takeIf { key -> ownName(app, key, phone) != name }
                ?.let { it to name }
        }.toMap()

    // A key ends in the activity it was made for.
    private fun ownName(app: ForeignApp, key: String, phone: LayoutConverter.Phone): String? =
        phone.appName(app.packageName, key.substringAfterLast('/'), phone.profileOf(app.userSerial))

    // A name given here already stays: it is the newer one.
    fun applied(overrides: Map<String, AppOverride>, names: Map<String, String>): Map<String, AppOverride> =
        overrides + names.filterKeys { overrides[it]?.customLabel == null }
            .mapValues { (key, name) -> (overrides[key] ?: AppOverride()).copy(customLabel = name) }
}
