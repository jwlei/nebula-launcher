package com.jwlei.nebula.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.jwlei.nebula.gesture.ActionShortcut
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Nebula: its own classes had Supernova's package until the code was renamed,
// and what is stored names them: the Nebula Settings icon wherever an app can
// be (pages, dock, folders, the drawer's tabs and dock, hidden and locked
// apps, usage counts), and the widgets by their provider. Everything stored,
// and every backup read, is brought to today's names here, along with the two
// other old forms: "supernova://action/" and the "supernova:" icon sources.
//
// Works on the text, not on what it decodes to: that way it reaches a field
// added later, and what this build can't read is kept.
object RenamedClasses {

    private const val OLD = "com.supernova.launcher."
    private const val NEW = "com.jwlei.nebula."
    private const val OLD_PACKS = "supernova:"

    // Every component Nebula has had under the old name. A list and not the
    // package alone: Supernova itself can be installed beside Nebula, and a
    // name that was never Nebula's is left as it is.
    internal val names: Map<String, String> = listOf(
        "ActionShortcutActivity", "ActionTrampolineActivity", "ApplyIconPackActivity", "LauncherActivity",
        "PinRequestActivity", "SettingsActivity", "SettingsLauncherAlias", "WallpaperCropActivity",
        "onboarding.OnboardingActivity", "onboarding.UpdateGuideActivity", "ui.ConfirmCredentialActivity",
        "widget.BlurPanelActivity", "widget.BlurPanelProvider", "widget.CalendarPermissionActivity",
        "widget.CalendarWidgetJob", "widget.CalendarWidgetProvider", "widget.CalendarWidgetService",
        "widget.ClockLineWidgetProvider", "widget.ClockWidgetProvider", "widget.FolderWidgetProvider",
        "widget.ListLauncherProvider", "widget.WidgetHostRestoredReceiver", "widget.WidgetStackProvider",
        "widget.WidgetTapActivity", "widget.own.BatteryWidgetProvider", "widget.own.GlanceWidgetProvider",
        "widget.own.MediaWidgetProvider", "widget.own.PhotoPickActivity", "widget.own.PhotoWidgetProvider",
        "widget.own.ScreenTimeWidgetProvider"
    ).associate { "$OLD$it" to "$NEW$it" } + mapOf(
        "${OLD}SupernovaAccessibilityService" to "${NEW}NebulaAccessibilityService",
        "${OLD}SupernovaDeviceAdmin" to "${NEW}NebulaDeviceAdmin",
        "${OLD}notification.SupernovaNotificationListener" to "${NEW}notification.NebulaNotificationListener"
    )

    // "package/class", as a component, an app's key and an intent have it.
    // Only of Nebula's own package, a test build's too.
    private val component = Regex("""\b(com\.jwlei\.nebula(?:\.debug)?/)(com\.supernova\.launcher\.[\w.]*\w)""")
    private val ownPackage = Regex("""com\.jwlei\.nebula(?:\.debug)?""")
    // The two icon sources, where one is a whole value and not part of one.
    private val pack = Regex("""(?<![\w:/.])$OLD_PACKS(app|blank)(?![\w:/.])""")

    // Any stored text with today's names in it. Already so, it comes back as
    // it is: every caller can run again.
    fun text(raw: String): String {
        if ("supernova" !in raw) return raw
        val named = raw
            .replace(component) { it.groupValues[1] + (names[it.groupValues[2]] ?: it.groupValues[2]) }
            .replace(ActionShortcut.OLD_PREFIX, ActionShortcut.PREFIX)
            .replace(pack) { "nebula:${it.groupValues[1]}" }
        // What is left can be a class in a field of its own, beside the
        // package (LauncherItem).
        val json = if (OLD in named && named.trimStart().take(1) in JSON_STARTS) parsed(named) else null
        return json?.let { read -> inFields(read).takeIf { it != read }?.toString() } ?: named
    }

    // For what is already decoded.
    fun classOf(packageName: String, className: String): String =
        names[className]?.takeIf { ownPackage.matches(packageName) } ?: className

    private fun parsed(raw: String): JsonElement? = runCatching { Json.parseToJsonElement(raw) }.getOrNull()

    private fun inFields(element: JsonElement): JsonElement = when (element) {
        is JsonArray -> JsonArray(element.map(::inFields))
        is JsonObject -> {
            val own = (element[PACKAGE] as? JsonPrimitive)?.content?.let(ownPackage::matches) == true
            JsonObject(
                element.mapValues { (field, value) ->
                    val renamed = if (own && field == CLASS) names[(value as? JsonPrimitive)?.content] else null
                    renamed?.let(::JsonPrimitive) ?: inFields(value)
                }
            )
        }
        // A setting kept as JSON inside the JSON.
        is JsonPrimitive -> if (element.isString) JsonPrimitive(text(element.content)) else element
    }

    private const val PACKAGE = "packageName"
    private const val CLASS = "className"
    private val JSON_STARTS = setOf("{", "[")

    // Every text a store holds.
    internal fun inStore(values: MutablePreferences) = values.asMap().toMap().forEach { (key, value) ->
        when (value) {
            is String -> values[stringPreferencesKey(key.name)] = text(value)
            is Set<*> -> values[stringSetPreferencesKey(key.name)] =
                value.filterIsInstance<String>().mapTo(LinkedHashSet(), ::text)
        }
    }

    // Set in each store as it is brought over, in the same write.
    val DONE = booleanPreferencesKey("own_classes_renamed")

    // also: what else a store notes in the same write where it held anything,
    // so where this install is from before the rename.
    class Migration(private val also: (MutablePreferences) -> Unit = {}) : DataMigration<Preferences> {
        override suspend fun shouldMigrate(currentData: Preferences): Boolean = currentData[DONE] != true

        override suspend fun migrate(currentData: Preferences): Preferences = currentData.toMutablePreferences().apply {
            inStore(this)
            if (currentData.asMap().isNotEmpty()) also(this)
            this[DONE] = true
        }

        override suspend fun cleanUp() = Unit
    }
}
