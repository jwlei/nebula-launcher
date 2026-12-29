package com.jwlei.nebula.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jwlei.nebula.feed.FeedCard
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.modes.Favorite
import com.jwlei.nebula.modes.FavoriteWidget
import com.jwlei.nebula.modes.HomeScreens
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PKG = "com.jwlei.nebula"
private const val OLD = "com.supernova.launcher"
private const val SETTINGS = "SettingsLauncherAlias"
private const val CLOCK = "widget.ClockWidgetProvider"

// What the stores and backups say of Nebula's own classes, brought to the
// names they have since the code was renamed.
class RenamedClassesTest {

    private val json = Json { ignoreUnknownKeys = true }

    // The same setup as written before (classes under OLD, the old links and
    // icon sources) and as it is to come out.
    private class Setup(classes: String, scheme: String) {
        val key = "0/$PKG/$classes.$SETTINGS"
        private val target = "$PKG/$classes.$SETTINGS@0"
        private val widget = "$PKG/$classes.$CLOCK"
        private val pack = "$scheme:app"
        private val action = "$scheme://action/JUMP_TO_PAGE?p=2"

        val model = LauncherModel(
            version = CURRENT_MODEL_VERSION,
            items = listOf(
                item("settings"),
                item("dock").copy(container = ContainerType.DOCK, swipeAction = target),
                LauncherItem(
                    id = "folder", itemType = ItemType.FOLDER, customIconPack = pack, customIconName = key,
                    swipeActionDown = action
                ),
                item("inside").copy(folderId = "folder", appEdit = AppOverride(iconPackPackage = "$scheme:blank")),
                LauncherItem(id = "action", itemType = ItemType.SHORTCUT, intentUri = action),
                LauncherItem(
                    id = "intent", itemType = ItemType.SHORTCUT,
                    intentUri = "intent:#Intent;component=$PKG/$classes.SettingsActivity;end"
                ),
                LauncherItem(
                    id = "stack", itemType = ItemType.WIDGET, appWidgetId = 7, widgetProvider = widget,
                    stacked = listOf(StackedWidget(8, "$PKG/$classes.widget.own.PhotoWidgetProvider"))
                )
            ),
            appOverrides = mapOf(key to AppOverride(customLabel = "Set")),
            feedCards = listOf(FeedCard(id = "card", appWidgetId = 9, widgetProvider = widget, featuredTarget = "9")),
            layouts = mapOf("LIST" to HomeLayout(items = listOf(item("other")))),
            screens = mapOf("cover" to ScreenLayout(home = HomeLayout(items = listOf(item("cover")))))
        )

        val prefs = HomeScreens.withList(
            LauncherPrefs(
                privacy = PrivacyPrefs(
                    hiddenApps = setOf(key)
                ),
                drawer = DrawerPrefs(
                    drawerGroups = setOf(DrawerGroup("Work", setOf(key), iconPack = pack, iconName = key).encode()),
                    drawerExtras = DrawerExtras(
                        DrawerDock(enabled = true, entries = mapOf(DrawerDock.SHARED to listOf("app:$key")))
                    ).encode()
                ),
                search = SearchPrefs(
                    searchBarWidgetId = 5,
                    searchBarWidgetProvider = widget
                )
            )
        ) { copy(favorites = listOf(Favorite(app = key), Favorite(widget = FavoriteWidget(4, widget)))) }

        private fun item(id: String) = LauncherItem(
            id = id, itemType = ItemType.APP, packageName = PKG, className = key.substringAfterLast('/')
        )
    }

    private val before = Setup(OLD, "supernova")
    private val after = Setup(PKG, "nebula")

    private fun stored(setup: Setup): MutablePreferences = mutablePreferencesOf().apply {
        LauncherPreferences.writeAll(this, setup.prefs)
        this[StoreKeys.model] = json.encodeToString(LauncherModel.serializer(), setup.model)
    }

    @Test
    fun everythingStoredNamesTodaysClasses() {
        val values = stored(before)
        RenamedClasses.inStore(values)
        assertEquals(after.model, json.decodeFromString(LauncherModel.serializer(), values[StoreKeys.model]!!))
        assertEquals(after.prefs, LauncherPreferences.decode(values))
        assertFalse(values.asMap().values.any { OLD in it.toString() || "supernova:" in it.toString() })
    }

    @Test
    fun aSecondRunChangesNothing() {
        val values = stored(before)
        RenamedClasses.inStore(values)
        val once = values.toPreferences()
        RenamedClasses.inStore(values)
        assertEquals(once, values.toPreferences())
    }

    @Test
    fun usageCountsKeepTheirAppsAndNumbers() {
        val values = mutablePreferencesOf(
            UsageKeys.launchCounts to setOf("${before.key}=12", "0/com.a/com.a.Main=3"),
            UsageKeys.recentLaunches to setOf("${before.key}=1700000000000")
        )
        RenamedClasses.inStore(values)
        assertEquals(setOf("${after.key}=12", "0/com.a/com.a.Main=3"), values[UsageKeys.launchCounts])
        assertEquals(setOf("${after.key}=1700000000000"), values[UsageKeys.recentLaunches])
    }

    // A backup from before the rename, as a restore reads it.
    @Test
    fun anOldBackupComesBackWhole() {
        fun payload(setup: Setup) =
            BackupPayload(version = 2, exportedAtEpochMs = 1L, model = setup.model, prefs = setup.prefs)
        val old = json.encodeToString(BackupPayload.serializer(), payload(before))
        val read = RenamedClasses.text(old)
        assertEquals(payload(after), json.decodeFromString(BackupPayload.serializer(), read))
        assertSame(read, RenamedClasses.text(read))
    }

    // Supernova installed beside Nebula has its own Settings icon, and its
    // name is in fields of its own and as one text.
    @Test
    fun supernovasOwnAppIsLeftAlone() {
        val theirs = LauncherItem(id = "a", itemType = ItemType.APP, packageName = OLD, className = "$OLD.$SETTINGS")
        val raw = json.encodeToString(LauncherItem.serializer(), theirs)
        assertEquals(theirs, json.decodeFromString(LauncherItem.serializer(), RenamedClasses.text(raw)))
        listOf("0/$OLD/$OLD.$SETTINGS", "$OLD/$OLD.widget.ClockWidgetProvider", "$OLD|shortcut@0").forEach {
            assertEquals(it, RenamedClasses.text(it))
        }
        assertEquals("$OLD.$SETTINGS", RenamedClasses.classOf(OLD, "$OLD.$SETTINGS"))
        assertEquals("$PKG.$SETTINGS", RenamedClasses.classOf(PKG, "$OLD.$SETTINGS"))
    }

    @Test
    fun aTestBuildsNamesAreMovedToo() {
        assertEquals("0/$PKG.debug/$PKG.$SETTINGS", RenamedClasses.text("0/$PKG.debug/$OLD.$SETTINGS"))
    }

    @Test
    fun aClassThatNeverWasStays() {
        assertEquals("0/$PKG/$OLD.Other", RenamedClasses.text("0/$PKG/$OLD.Other"))
    }

    @Test
    fun wordsThatOnlyLookLikeOneStay() {
        listOf("Supernova", "supernova: a play", "https://supernova:app/x", "supernova:apps", "{ supernova").forEach {
            assertEquals(it, RenamedClasses.text(it))
        }
    }

    @Test
    fun theOldIconSourcesAreStillRead() {
        assertTrue(AppIconSource.isAppIcon("supernova:app"))
        assertTrue(BlankIcon.isBlank("supernova:blank"))
        assertEquals("nebula:app", AppIconSource.PACK)
        assertEquals("nebula:blank", BlankIcon.PACK)
    }

    @Test
    fun anOldLinkIsWrittenAnew() {
        assertEquals(
            ActionShortcut.encode(GestureAction.JUMP_TO_PAGE, "2"),
            RenamedClasses.text("supernova://action/JUMP_TO_PAGE?p=2")
        )
    }

    // Every new name is a component Nebula has: a typing mistake in the list
    // would lose the icon or widget it stands for.
    @Test
    fun everyNewNameIsInTheManifest() {
        val main = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }
        val declared = Regex("""android:name="([\w.]+)"""").findAll(File(main, "AndroidManifest.xml").readText())
            .map { it.groupValues[1] }.map { if (it.startsWith('.')) PKG + it else it }.toSet()
        assertEquals(emptySet<String>(), RenamedClasses.names.values.toSet() - declared)
        // And nothing answers to an old name.
        val old = declared.filter { it.startsWith("$OLD.") } - "$OLD.APPLY_ICON_THEME"
        assertEquals(emptyList<String>(), old)
    }

    // The migration as a store runs it: what it returns is written in one
    // piece, its mark with it, or not at all.
    private val noted = booleanPreferencesKey("noted")
    private val target = stringPreferencesKey("target")
    private val migration = RenamedClasses.Migration { it[noted] = true }

    private fun start(stored: Preferences): Preferences = runBlocking {
        if (migration.shouldMigrate(stored)) migration.migrate(stored) else stored
    }

    @Test
    fun aStoreIsBroughtOverOnce() {
        val first = start(preferencesOf(target to before.key))
        assertEquals(preferencesOf(target to after.key, noted to true, RenamedClasses.DONE to true), first)
        // What it noted once, and has been dealt with since, is not noted again.
        val dealtWith = first.toMutablePreferences().apply { remove(noted) }.toPreferences()
        assertEquals(dealtWith, start(dealtWith))
    }

    // Killed before the write landed, the next start finds the store as it was.
    @Test
    fun aStartCutShortStartsOver() {
        val stored = preferencesOf(target to before.key)
        assertEquals(start(stored), start(stored))
        assertEquals(before.key, stored[target])
    }

    @Test
    fun aFreshStoreIsOnlyMarked() {
        assertEquals(preferencesOf(RenamedClasses.DONE to true), start(emptyPreferences()))
    }
}
